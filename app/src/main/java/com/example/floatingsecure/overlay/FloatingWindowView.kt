package com.example.floatingsecure.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.Build
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import com.example.floatingsecure.data.PrefsManager
import com.example.floatingsecure.model.WebServiceItem
import com.example.floatingsecure.theme.AppTheme

@SuppressLint("ViewConstructor")
class FloatingWindowView(
    context: Context,
    private val windowManager: WindowManager,
    private val prefs: PrefsManager,
    private val onMinimizeRequested: () -> Unit,
    private val onCloseRequested: () -> Unit
) : LinearLayout(context) {

    val params: WindowManager.LayoutParams
    private var isAdded = false
    private var isMaximized = false
    private var isInputFocused = false

    private var savedWidth = 0
    private var savedHeight = 0
    private var savedX = 0
    private var savedY = 0

    private val titleText: TextView
    private val focusToggleChip: TextView
    private val opacityBarContainer: LinearLayout
    val browserView: AiBrowserView
    private var currentService: WebServiceItem = WebServiceItem.fromId(prefs.lastAiServiceId)

    init {
        val colors = AppTheme.palette(context)
        orientation = VERTICAL
        background = AppTheme.roundedBox(
            context = context,
            fillColor = colors.surface,
            strokeColor = colors.border,
            radiusDp = 18f,
            strokeWidthDp = 1.2f
        )
        elevation = AppTheme.dpToPx(context, 10f)
        clipToOutline = true

        val screenW = resources.displayMetrics.widthPixels
        val screenH = resources.displayMetrics.heightPixels
        val initialW = (screenW * (prefs.windowWidthPercent / 100f)).toInt()
        val initialH = (screenH * (prefs.windowHeightPercent / 100f)).toInt()

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val secureFlag = if (prefs.isPrivacyMode) WindowManager.LayoutParams.FLAG_SECURE else 0

        params = WindowManager.LayoutParams(
            initialW,
            initialH,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
                secureFlag,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (screenW - initialW) / 2
            y = AppTheme.dp(context, 72)
            alpha = prefs.windowAlpha
        }

        val headerBar = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(colors.surfaceElevated)
            setPadding(AppTheme.dp(context, 12), AppTheme.dp(context, 8), AppTheme.dp(context, 10), AppTheme.dp(context, 8))
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }

        titleText = TextView(context).apply {
            text = currentService.title
            setTextColor(colors.textPrimary)
            setTypeface(null, Typeface.BOLD)
            textSize = 13f
            maxLines = 1
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }

        val opacityBtn = createToolbarButton("Opasitas", colors.textSecondary, colors.surface)
        val minBtn = createToolbarButton("Kecilkan", colors.textPrimary, colors.surface)
        val maxBtn = createToolbarButton("Penuh", colors.textPrimary, colors.surface)
        val closeBtn = createToolbarButton("Tutup", colors.accentText, colors.danger)

        headerBar.addView(titleText)
        headerBar.addView(opacityBtn)
        headerBar.addView(minBtn)
        headerBar.addView(maxBtn)
        headerBar.addView(closeBtn)

        opacityBarContainer = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(colors.surfaceElevated)
            setPadding(AppTheme.dp(context, 14), AppTheme.dp(context, 4), AppTheme.dp(context, 14), AppTheme.dp(context, 8))
            visibility = View.GONE
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }

        val opacityLabel = TextView(context).apply {
            text = "Transparansi"
            setTextColor(colors.textSecondary)
            textSize = 12f
        }

        val opacitySeekBar = SeekBar(context).apply {
            max = 70
            progress = ((prefs.windowAlpha - 0.30f) * 100).toInt().coerceIn(0, 70)
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = AppTheme.dp(context, 10)
            }
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val newAlpha = 0.30f + (progress / 100f)
                    params.alpha = newAlpha
                    prefs.windowAlpha = newAlpha
                    if (isAdded) windowManager.updateViewLayout(this@FloatingWindowView, params)
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        opacityBarContainer.addView(opacityLabel)
        opacityBarContainer.addView(opacitySeekBar)

        val navBar = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(colors.surface)
            setPadding(AppTheme.dp(context, 8), AppTheme.dp(context, 6), AppTheme.dp(context, 8), AppTheme.dp(context, 6))
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }

        val backBtn = createToolbarButton("Back", colors.textPrimary, colors.surfaceElevated)
        val fwdBtn = createToolbarButton("Next", colors.textPrimary, colors.surfaceElevated)
        val reloadBtn = createToolbarButton("Reload", colors.textPrimary, colors.surfaceElevated)
        val extBtn = createToolbarButton("Browser", colors.textSecondary, colors.surfaceElevated)

        focusToggleChip = createToolbarButton("Ketik: OFF", colors.textSecondary, colors.surfaceElevated)
        val googleHomeChip = createToolbarButton("Google", colors.accentText, colors.accent)
        val switchAiChip = createToolbarButton("AI", colors.textPrimary, colors.surfaceElevated)

        val spacer = View(context).apply {
            layoutParams = LayoutParams(0, 1, 1f)
        }

        navBar.addView(backBtn)
        navBar.addView(fwdBtn)
        navBar.addView(reloadBtn)
        navBar.addView(extBtn)
        navBar.addView(spacer)
        navBar.addView(focusToggleChip)
        navBar.addView(googleHomeChip)
        navBar.addView(switchAiChip)

        val contentFrame = FrameLayout(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        }

        browserView = AiBrowserView(context, prefs).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            onPageTitleChanged = { pageTitle ->
                titleText.text = "${currentService.title} • $pageTitle"
            }
        }

        val resizeHandle = TextView(context).apply {
            text = "◢"
            setTextColor(colors.accent)
            textSize = 14f
            gravity = Gravity.CENTER
            background = AppTheme.roundedBox(context, colors.surfaceElevated, colors.border, radiusDp = 8f)
            val size = AppTheme.dp(context, 28)
            layoutParams = FrameLayout.LayoutParams(size, size).apply {
                gravity = Gravity.BOTTOM or Gravity.END
                setMargins(0, 0, AppTheme.dp(context, 4), AppTheme.dp(context, 4))
            }
        }

        contentFrame.addView(browserView)
        contentFrame.addView(resizeHandle)

        addView(headerBar)
        addView(opacityBarContainer)
        addView(navBar)
        addView(contentFrame)

        setupDrag(headerBar)
        setupResize(resizeHandle)

        opacityBtn.setOnClickListener {
            opacityBarContainer.visibility =
                if (opacityBarContainer.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }

        minBtn.setOnClickListener { onMinimizeRequested() }
        maxBtn.setOnClickListener { toggleMaximize(maxBtn) }
        closeBtn.setOnClickListener { onCloseRequested() }

        backBtn.setOnClickListener { browserView.goBack() }
        fwdBtn.setOnClickListener { browserView.goForward() }
        reloadBtn.setOnClickListener { browserView.reload() }
        extBtn.setOnClickListener { browserView.openCurrentInExternalBrowser() }

        focusToggleChip.setOnClickListener { setKeyboardFocus(!isInputFocused) }
        googleHomeChip.setOnClickListener { selectService(WebServiceItem.GOOGLE_SEARCH) }
        switchAiChip.setOnClickListener { toggleAiService() }

        browserView.loadService(currentService)
    }

    override fun dispatchTouchEvent(ev: MotionEvent?): Boolean {
        if (ev?.action == MotionEvent.ACTION_OUTSIDE && isInputFocused) {
            setKeyboardFocus(false)
        }
        return super.dispatchTouchEvent(ev)
    }

    private fun createToolbarButton(label: String, textColor: Int, bgColor: Int): TextView {
        return TextView(context).apply {
            text = label
            setTextColor(textColor)
            textSize = 10.5f
            setTypeface(null, Typeface.BOLD)
            background = AppTheme.roundedBox(context, bgColor, radiusDp = 8f)
            setPadding(AppTheme.dp(context, 7), AppTheme.dp(context, 5), AppTheme.dp(context, 7), AppTheme.dp(context, 5))
            val lp = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
            lp.marginStart = AppTheme.dp(context, 3)
            layoutParams = lp
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupDrag(dragTarget: View) {
        var initX = 0
        var initY = 0
        var touchX = 0f
        var touchY = 0f

        dragTarget.setOnTouchListener { _, event ->
            if (isMaximized) return@setOnTouchListener false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initX = params.x
                    initY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val screenW = resources.displayMetrics.widthPixels
                    val screenH = resources.displayMetrics.heightPixels
                    params.x = (initX + (event.rawX - touchX).toInt()).coerceIn(0, (screenW - params.width).coerceAtLeast(0))
                    params.y = (initY + (event.rawY - touchY).toInt()).coerceIn(0, (screenH - params.height).coerceAtLeast(0))
                    if (isAdded) windowManager.updateViewLayout(this, params)
                    true
                }
                else -> false
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupResize(handle: View) {
        var initW = 0
        var initH = 0
        var touchX = 0f
        var touchY = 0f
        val minW = AppTheme.dp(context, 240)
        val minH = AppTheme.dp(context, 260)

        handle.setOnTouchListener { _, event ->
            if (isMaximized) return@setOnTouchListener false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initW = params.width
                    initH = params.height
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val maxW = resources.displayMetrics.widthPixels - params.x
                    val maxH = resources.displayMetrics.heightPixels - params.y
                    params.width = (initW + (event.rawX - touchX).toInt()).coerceIn(minW, maxW.coerceAtLeast(minW))
                    params.height = (initH + (event.rawY - touchY).toInt()).coerceIn(minH, maxH.coerceAtLeast(minH))
                    if (isAdded) windowManager.updateViewLayout(this, params)
                    true
                }
                else -> false
            }
        }
    }

    private fun toggleMaximize(maxButton: TextView) {
        val screenW = resources.displayMetrics.widthPixels
        val screenH = resources.displayMetrics.heightPixels

        if (!isMaximized) {
            savedWidth = params.width
            savedHeight = params.height
            savedX = params.x
            savedY = params.y

            params.x = 0
            params.y = 0
            params.width = screenW
            params.height = (screenH * 0.92f).toInt()
            maxButton.text = "Normal"
            isMaximized = true
        } else {
            params.x = savedX
            params.y = savedY
            params.width = savedWidth
            params.height = savedHeight
            maxButton.text = "Penuh"
            isMaximized = false
        }
        if (isAdded) windowManager.updateViewLayout(this, params)
    }

    private fun setKeyboardFocus(enable: Boolean) {
        val colors = AppTheme.palette(context)
        isInputFocused = enable
        if (isInputFocused) {
            params.flags = params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
            focusToggleChip.text = "Ketik: ON"
            focusToggleChip.setTextColor(colors.accentText)
            focusToggleChip.background = AppTheme.roundedBox(context, colors.success, radiusDp = 8f)
            browserView.webView.requestFocus()
        } else {
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            focusToggleChip.text = "Ketik: OFF"
            focusToggleChip.setTextColor(colors.textSecondary)
            focusToggleChip.background = AppTheme.roundedBox(context, colors.surfaceElevated, radiusDp = 8f)
        }
        if (isAdded) {
            try {
                windowManager.updateViewLayout(this, params)
            } catch (_: Exception) {
            }
        }
    }

    fun selectService(service: WebServiceItem) {
        currentService = service
        prefs.lastAiServiceId = service.id
        titleText.text = service.title
        browserView.loadService(service)
    }

    private fun toggleAiService() {
        val next = if (currentService == WebServiceItem.GEMINI) {
            WebServiceItem.CHATGPT
        } else {
            WebServiceItem.GEMINI
        }
        selectService(next)
    }

    fun applyConfigFromPrefs() {
        val screenW = resources.displayMetrics.widthPixels
        val screenH = resources.displayMetrics.heightPixels
        if (!isMaximized) {
            params.width = (screenW * (prefs.windowWidthPercent / 100f)).toInt()
            params.height = (screenH * (prefs.windowHeightPercent / 100f)).toInt()
        }
        params.alpha = prefs.windowAlpha
        params.flags = if (prefs.isPrivacyMode) {
            params.flags or WindowManager.LayoutParams.FLAG_SECURE
        } else {
            params.flags and WindowManager.LayoutParams.FLAG_SECURE.inv()
        }
        if (isAdded) windowManager.updateViewLayout(this, params)
    }

    fun show() {
        if (!isAdded) {
            windowManager.addView(this, params)
            isAdded = true
        }
        browserView.resumeBrowser()
        visibility = View.VISIBLE
        alpha = 0f
        scaleX = 0.94f
        scaleY = 0.94f
        animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(180).start()
    }

    fun hide() {
        setKeyboardFocus(false)
        browserView.pauseBrowser()
        visibility = View.GONE
    }

    fun removeFromWindow() {
        setKeyboardFocus(false)
        browserView.destroyBrowser(prefs.clearSessionOnExit)
        if (isAdded) {
            try {
                windowManager.removeView(this)
            } catch (_: Exception) {
            }
            isAdded = false
        }
    }
}
