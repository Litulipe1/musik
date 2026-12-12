package com.example.floatingsecure.ui

import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.floatingsecure.data.PrefsManager
import com.example.floatingsecure.model.ServiceCategory
import com.example.floatingsecure.model.WebServiceItem
import com.example.floatingsecure.service.FloatingOverlayService
import com.example.floatingsecure.theme.AppTheme
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class DashboardFragment : Fragment() {

    private lateinit var prefs: PrefsManager
    private lateinit var statusBadge: TextView
    private lateinit var statusSubtext: TextView
    private lateinit var primaryActionBtn: TextView
    private lateinit var restoreBubbleBtn: TextView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val ctx = requireContext()
        prefs = PrefsManager(ctx)
        val colors = AppTheme.palette(ctx)

        val scrollView = ScrollView(ctx).apply {
            setBackgroundColor(colors.background)
            isFillViewport = true
        }

        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AppTheme.dp(ctx, 20), AppTheme.dp(ctx, 24), AppTheme.dp(ctx, 20), AppTheme.dp(ctx, 24))
        }

        val appTitle = TextView(ctx).apply {
            text = "MUSIK"
            setTextColor(colors.textPrimary)
            textSize = 26f
            setTypeface(null, Typeface.BOLD)
        }

        val appSubtitle = TextView(ctx).apply {
            text = "Akses cepat layanan Google & AI dalam jendela melayang di smartphone."
            setTextColor(colors.textSecondary)
            textSize = 13.5f
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.topMargin = AppTheme.dp(ctx, 4)
            lp.bottomMargin = AppTheme.dp(ctx, 18)
            layoutParams = lp
        }

        val statusCard = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = AppTheme.roundedBox(ctx, colors.surface, colors.border, radiusDp = 18f)
            setPadding(AppTheme.dp(ctx, 18), AppTheme.dp(ctx, 18), AppTheme.dp(ctx, 18), AppTheme.dp(ctx, 18))
        }

        val statusHeaderRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val statusTitle = TextView(ctx).apply {
            text = "Status Floating Service"
            setTextColor(colors.textPrimary)
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        statusBadge = TextView(ctx).apply {
            text = "NONAKTIF"
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setPadding(AppTheme.dp(ctx, 10), AppTheme.dp(ctx, 4), AppTheme.dp(ctx, 10), AppTheme.dp(ctx, 4))
        }

        statusHeaderRow.addView(statusTitle)
        statusHeaderRow.addView(statusBadge)

        statusSubtext = TextView(ctx).apply {
            text = "Aktifkan layanan untuk menampilkan bubble & jendela melayang di atas aplikasi lain."
            setTextColor(colors.textSecondary)
            textSize = 13f
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.topMargin = AppTheme.dp(ctx, 8)
            lp.bottomMargin = AppTheme.dp(ctx, 16)
            layoutParams = lp
        }

        primaryActionBtn = TextView(ctx).apply {
            text = "Aktifkan Floating Service"
            setTextColor(colors.accentText)
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            background = AppTheme.roundedBox(ctx, colors.accent, radiusDp = 12f)
            setPadding(0, AppTheme.dp(ctx, 13), 0, AppTheme.dp(ctx, 13))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }

        restoreBubbleBtn = TextView(ctx).apply {
            text = "Munculkan Kembali Bubble Tersembunyi"
            setTextColor(colors.accent)
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            visibility = View.GONE
            background = AppTheme.roundedBox(ctx, colors.surfaceElevated, colors.border, radiusDp = 12f)
            setPadding(0, AppTheme.dp(ctx, 11), 0, AppTheme.dp(ctx, 11))
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.topMargin = AppTheme.dp(ctx, 10)
            layoutParams = lp
        }

        statusCard.addView(statusHeaderRow)
        statusCard.addView(statusSubtext)
        statusCard.addView(primaryActionBtn)
        statusCard.addView(restoreBubbleBtn)

        val quickGoogleBtn = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = AppTheme.roundedBox(ctx, colors.surface, colors.accent, radiusDp = 16f, strokeWidthDp = 1.5f)
            setPadding(AppTheme.dp(ctx, 16), AppTheme.dp(ctx, 14), AppTheme.dp(ctx, 16), AppTheme.dp(ctx, 14))
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.topMargin = AppTheme.dp(ctx, 16)
            layoutParams = lp
            setOnClickListener { startOverlayService(WebServiceItem.GOOGLE_SEARCH.id) }
        }

        val googleBadge = TextView(ctx).apply {
            text = "G"
            setTextColor(colors.accentText)
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            background = AppTheme.circleBox(ctx, colors.accent)
            val size = AppTheme.dp(ctx, 36)
            layoutParams = LinearLayout.LayoutParams(size, size).apply {
                marginEnd = AppTheme.dp(ctx, 12)
            }
        }

        val googleTextCol = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val googleBtnTitle = TextView(ctx).apply {
            text = "Buka Google Search"
            setTextColor(colors.textPrimary)
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
        }

        val googleBtnSub = TextView(ctx).apply {
            text = "Cari informasi langsung di floating window"
            setTextColor(colors.textSecondary)
            textSize = 12f
        }

        googleTextCol.addView(googleBtnTitle)
        googleTextCol.addView(googleBtnSub)

        val googleLaunchTag = TextView(ctx).apply {
            text = "Floating"
            setTextColor(colors.accent)
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
        }

        quickGoogleBtn.addView(googleBadge)
        quickGoogleBtn.addView(googleTextCol)
        quickGoogleBtn.addView(googleLaunchTag)

        root.addView(appTitle)
        root.addView(appSubtitle)
        root.addView(statusCard)
        root.addView(quickGoogleBtn)

        root.addView(createSectionHeader("Google Services"))
        WebServiceItem.byCategory(ServiceCategory.GOOGLE).forEach { service ->
            root.addView(createServiceCard(service, showExternalOption = true))
        }

        root.addView(createSectionHeader("AI Mini Browser"))
        WebServiceItem.byCategory(ServiceCategory.AI).forEach { service ->
            root.addView(createServiceCard(service, showExternalOption = false))
        }

        scrollView.addView(root)
        return scrollView
    }

    private fun createSectionHeader(text: String): TextView {
        val ctx = requireContext()
        val colors = AppTheme.palette(ctx)
        return TextView(ctx).apply {
            this.text = text
            setTextColor(colors.textPrimary)
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.topMargin = AppTheme.dp(ctx, 22)
            lp.bottomMargin = AppTheme.dp(ctx, 10)
            layoutParams = lp
        }
    }

    private fun createServiceCard(service: WebServiceItem, showExternalOption: Boolean): View {
        val ctx = requireContext()
        val colors = AppTheme.palette(ctx)

        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = AppTheme.roundedBox(ctx, colors.surface, colors.border, radiusDp = 16f)
            setPadding(AppTheme.dp(ctx, 15), AppTheme.dp(ctx, 14), AppTheme.dp(ctx, 15), AppTheme.dp(ctx, 14))
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.bottomMargin = AppTheme.dp(ctx, 10)
            layoutParams = lp
        }

        val infoCol = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = AppTheme.dp(ctx, 8)
            }
        }

        val title = TextView(ctx).apply {
            text = service.title
            setTextColor(colors.textPrimary)
            textSize = 14.5f
            setTypeface(null, Typeface.BOLD)
        }

        val sub = TextView(ctx).apply {
            text = service.subtitle
            setTextColor(colors.textSecondary)
            textSize = 12f
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.topMargin = AppTheme.dp(ctx, 2)
            layoutParams = lp
        }

        infoCol.addView(title)
        infoCol.addView(sub)

        card.addView(infoCol)

        if (showExternalOption) {
            val extPill = TextView(ctx).apply {
                text = "Web"
                setTextColor(colors.textPrimary)
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                background = AppTheme.roundedBox(ctx, colors.surfaceElevated, colors.border, radiusDp = 10f)
                setPadding(AppTheme.dp(ctx, 11), AppTheme.dp(ctx, 8), AppTheme.dp(ctx, 11), AppTheme.dp(ctx, 8))
                val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                lp.marginEnd = AppTheme.dp(ctx, 6)
                layoutParams = lp
                setOnClickListener { openExternalUrl(service.url) }
            }
            card.addView(extPill)
        }

        val openPill = TextView(ctx).apply {
            text = "Floating"
            setTextColor(colors.accentText)
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            background = AppTheme.roundedBox(ctx, colors.accent, radiusDp = 10f)
            setPadding(AppTheme.dp(ctx, 12), AppTheme.dp(ctx, 8), AppTheme.dp(ctx, 12), AppTheme.dp(ctx, 8))
            setOnClickListener { startOverlayService(service.id) }
        }

        card.addView(openPill)
        card.setOnClickListener { startOverlayService(service.id) }

        return card
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        primaryActionBtn.setOnClickListener {
            if (FloatingOverlayService.isRunning.value) {
                requireContext().stopService(Intent(requireContext(), FloatingOverlayService::class.java))
            } else {
                startOverlayService(null)
            }
        }

        restoreBubbleBtn.setOnClickListener {
            val intent = Intent(requireContext(), FloatingOverlayService::class.java).apply {
                action = FloatingOverlayService.ACTION_RESTORE_OVERLAY
            }
            requireContext().startService(intent)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            FloatingOverlayService.isRunning.collectLatest { running ->
                updateServiceUi(running, FloatingOverlayService.isMinimizedState.value)
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            FloatingOverlayService.isMinimizedState.collectLatest { minimized ->
                updateServiceUi(FloatingOverlayService.isRunning.value, minimized)
            }
        }
    }

    private fun updateServiceUi(running: Boolean, minimized: Boolean) {
        val ctx = context ?: return
        val colors = AppTheme.palette(ctx)

        if (running) {
            statusBadge.text = if (minimized) "DISEMBUNYIKAN" else "AKTIF"
            statusBadge.setTextColor(colors.accentText)
            statusBadge.background = AppTheme.roundedBox(ctx, colors.success, radiusDp = 8f)
            statusSubtext.text = if (minimized) {
                "Jendela dan bubble sedang disembunyikan. Ketuk tombol di bawah atau notifikasi untuk memunculkan."
            } else {
                "Layanan berjalan stabil. Pilih layanan Google atau AI di bawah untuk membuka."
            }
            primaryActionBtn.text = "Matikan Floating Service"
            primaryActionBtn.background = AppTheme.roundedBox(ctx, colors.danger, radiusDp = 12f)
            restoreBubbleBtn.visibility = if (minimized) View.VISIBLE else View.GONE
        } else {
            statusBadge.text = "NONAKTIF"
            statusBadge.setTextColor(colors.textSecondary)
            statusBadge.background = AppTheme.roundedBox(ctx, colors.surfaceElevated, radiusDp = 8f)
            statusSubtext.text = "Layanan belum berjalan. Aktifkan untuk menggunakan jendela melayang di aplikasi lain."
            primaryActionBtn.text = "Aktifkan Floating Service"
            primaryActionBtn.background = AppTheme.roundedBox(ctx, colors.accent, radiusDp = 12f)
            restoreBubbleBtn.visibility = View.GONE
        }
    }

    private fun openExternalUrl(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(requireContext(), "Browser tidak ditemukan", Toast.LENGTH_SHORT).show()
        }
    }

    private fun startOverlayService(serviceId: String?) {
        val ctx = requireContext()
        if (!Settings.canDrawOverlays(ctx)) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${ctx.packageName}")
            )
            startActivity(permIntent)
            return
        }

        val intent = Intent(ctx, FloatingOverlayService::class.java).apply {
            if (serviceId != null) {
                action = FloatingOverlayService.ACTION_OPEN_SERVICE
                putExtra(FloatingOverlayService.EXTRA_SERVICE_ID, serviceId)
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ctx.startForegroundService(intent)
        } else {
            ctx.startService(intent)
        }
    }
}
