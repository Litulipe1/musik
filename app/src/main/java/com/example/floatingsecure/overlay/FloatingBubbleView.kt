package com.example.floatingsecure.overlay

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.Build
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.TextView
import com.example.floatingsecure.data.PrefsManager
import com.example.floatingsecure.theme.AppTheme
import kotlin.math.abs

@SuppressLint("ViewConstructor")
class FloatingBubbleView(
    context: Context,
    private val windowManager: WindowManager,
    private val prefs: PrefsManager,
    private val onBubbleClicked: () -> Unit
) : FrameLayout(context) {

    val params: WindowManager.LayoutParams
    private var isAdded = false
    private val labelView: TextView

    init {
        val colors = AppTheme.palette(context)
        val sizePx = AppTheme.dp(context, prefs.bubbleSizeDp)

        background = AppTheme.circleBox(
            context = context,
            fillColor = colors.accent,
            strokeColor = colors.surface,
            strokeWidthDp = 2f
        )
        elevation = AppTheme.dpToPx(context, 6f)

        labelView = TextView(context).apply {
            text = "M"
            setTextColor(colors.accentText)
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        }
        addView(labelView)

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        params = WindowManager.LayoutParams(
            sizePx,
            sizePx,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = prefs.bubbleX
            y = prefs.bubbleY
        }

        setupTouchGestures()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupTouchGestures() {
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var isDragging = false
        val touchSlop = AppTheme.dpToPx(context, 8f)

        setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    isDragging = false
                    animate().scaleX(0.92f).scaleY(0.92f).setDuration(100).start()
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - initialTouchX
                    val dy = event.rawY - initialTouchY
                    if (abs(dx) > touchSlop || abs(dy) > touchSlop) {
                        isDragging = true
                    }
                    if (isDragging) {
                        val screenW = resources.displayMetrics.widthPixels
                        val screenH = resources.displayMetrics.heightPixels
                        params.x = (initialX + dx.toInt()).coerceIn(0, screenW - params.width)
                        params.y = (initialY + dy.toInt()).coerceIn(0, screenH - params.height)
                        if (isAdded) windowManager.updateViewLayout(this, params)
                    }
                    true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    animate().scaleX(1f).scaleY(1f).setDuration(120).start()
                    if (!isDragging) {
                        onBubbleClicked()
                    } else {
                        snapToNearestEdge()
                    }
                    true
                }

                else -> false
            }
        }
    }

    private fun snapToNearestEdge() {
        val screenW = resources.displayMetrics.widthPixels
        val margin = AppTheme.dp(context, 10)
        val targetX = if (params.x + params.width / 2 < screenW / 2) {
            margin
        } else {
            screenW - params.width - margin
        }

        ValueAnimator.ofInt(params.x, targetX).apply {
            duration = 220
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                params.x = anim.animatedValue as Int
                if (isAdded) {
                    try {
                        windowManager.updateViewLayout(this@FloatingBubbleView, params)
                    } catch (_: Exception) {
                    }
                }
            }
            start()
        }
        prefs.bubbleX = targetX
        prefs.bubbleY = params.y
    }

    fun show() {
        if (!isAdded) {
            windowManager.addView(this, params)
            isAdded = true
        }
        visibility = View.VISIBLE
        alpha = 0f
        scaleX = 0.8f
        scaleY = 0.8f
        animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(180).start()
    }

    fun hide() {
        visibility = View.GONE
    }

    fun updateSize() {
        val sizePx = AppTheme.dp(context, prefs.bubbleSizeDp)
        params.width = sizePx
        params.height = sizePx
        if (isAdded) {
            windowManager.updateViewLayout(this, params)
        }
    }

    fun removeFromWindow() {
        if (isAdded) {
            try {
                windowManager.removeView(this)
            } catch (_: Exception) {
            }
            isAdded = false
        }
    }
}
