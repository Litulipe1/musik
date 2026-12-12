package com.example.floatingsecure.ui

import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import com.example.floatingsecure.data.PrefsManager
import com.example.floatingsecure.service.FloatingOverlayService
import com.example.floatingsecure.theme.AppTheme

class SettingsFragment : Fragment() {

    private lateinit var prefs: PrefsManager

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

        val title = TextView(ctx).apply {
            text = "Pengaturan"
            setTextColor(colors.textPrimary)
            textSize = 24f
            setTypeface(null, Typeface.BOLD)
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.bottomMargin = AppTheme.dp(ctx, 18)
            layoutParams = lp
        }
        root.addView(title)

        root.addView(buildCard("Tampilan & Tema") { card ->
            val radioGroup = RadioGroup(ctx).apply {
                orientation = RadioGroup.VERTICAL
            }

            val options = listOf(
                Triple(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, "System Default", 1),
                Triple(AppCompatDelegate.MODE_NIGHT_NO, "Light Mode", 2),
                Triple(AppCompatDelegate.MODE_NIGHT_YES, "Dark Mode", 3)
            )

            options.forEach { (mode, label, id) ->
                val rb = RadioButton(ctx).apply {
                    this.id = id
                    text = label
                    setTextColor(colors.textPrimary)
                    textSize = 14f
                    isChecked = prefs.themeMode == mode
                    setPadding(AppTheme.dp(ctx, 6), AppTheme.dp(ctx, 8), 0, AppTheme.dp(ctx, 8))
                }
                radioGroup.addView(rb)
            }

            radioGroup.setOnCheckedChangeListener { _, checkedId ->
                val selectedMode = options.first { it.third == checkedId }.first
                if (prefs.themeMode != selectedMode) {
                    prefs.themeMode = selectedMode
                    AppTheme.applyThemeMode(selectedMode)
                }
            }

            card.addView(radioGroup)
        })

        root.addView(buildCard("Dimensi & Transparansi Jendela") { card ->
            card.addView(
                createSliderRow(
                    label = "Transparansi Jendela",
                    initialValue = (prefs.windowAlpha * 100).toInt(),
                    min = 30,
                    max = 100,
                    suffix = "%"
                ) { value ->
                    prefs.windowAlpha = value / 100f
                    notifyServiceConfigChanged()
                }
            )

            card.addView(
                createSliderRow(
                    label = "Lebar Jendela",
                    initialValue = prefs.windowWidthPercent,
                    min = 60,
                    max = 100,
                    suffix = "%"
                ) { value ->
                    prefs.windowWidthPercent = value
                    notifyServiceConfigChanged()
                }
            )

            card.addView(
                createSliderRow(
                    label = "Tinggi Jendela",
                    initialValue = prefs.windowHeightPercent,
                    min = 35,
                    max = 85,
                    suffix = "%"
                ) { value ->
                    prefs.windowHeightPercent = value
                    notifyServiceConfigChanged()
                }
            )
        })

        root.addView(buildCard("Perilaku Floating Bubble") { card ->
            card.addView(
                createSliderRow(
                    label = "Ukuran Floating Bubble",
                    initialValue = prefs.bubbleSizeDp,
                    min = 40,
                    max = 68,
                    suffix = " dp"
                ) { value ->
                    prefs.bubbleSizeDp = value
                    notifyServiceConfigChanged()
                }
            )

            card.addView(
                createSwitchRow(
                    title = "Sembunyikan Bubble saat Diperkecil",
                    subtitle = "Saat jendela di-minimize, bubble ikut hilang agar layar bersih. Munculkan lagi via notifikasi.",
                    checked = prefs.hideBubbleOnMinimize
                ) { isChecked ->
                    prefs.hideBubbleOnMinimize = isChecked
                }
            )
        })

        root.addView(buildCard("Privasi & Keamanan Browser") { card ->
            card.addView(
                createSwitchRow(
                    title = "Mode Privasi Layar (FLAG_SECURE)",
                    subtitle = "Mencegah konten jendela melayang terekam saat screenshot atau screen recording.",
                    checked = prefs.isPrivacyMode
                ) { isChecked ->
                    prefs.isPrivacyMode = isChecked
                    notifyServiceConfigChanged()
                }
            )

            card.addView(
                createSwitchRow(
                    title = "Batasi ke Domain Google & AI Resmi",
                    subtitle = "Hanya mengizinkan navigasi HTTPS pada domain resmi Google, Gemini, dan ChatGPT.",
                    checked = prefs.strictDomainGuard
                ) { isChecked ->
                    prefs.strictDomainGuard = isChecked
                }
            )

            card.addView(
                createSwitchRow(
                    title = "Hapus Sesi saat Service Ditutup",
                    subtitle = "Membersihkan cookie, cache, dan penyimpanan web otomatis ketika layanan dimatikan.",
                    checked = prefs.clearSessionOnExit
                ) { isChecked ->
                    prefs.clearSessionOnExit = isChecked
                }
            )

            val clearNowBtn = TextView(ctx).apply {
                text = "Hapus Cache & Cookie Browser Sekarang"
                setTextColor(colors.danger)
                textSize = 13.5f
                setTypeface(null, Typeface.BOLD)
                setPadding(0, AppTheme.dp(ctx, 10), 0, AppTheme.dp(ctx, 4))
                setOnClickListener {
                    WebStorage.getInstance().deleteAllData()
                    CookieManager.getInstance().removeAllCookies(null)
                    CookieManager.getInstance().flush()
                    if (FloatingOverlayService.isRunning.value) {
                        val intent = Intent(ctx, FloatingOverlayService::class.java).apply {
                            action = FloatingOverlayService.ACTION_CLEAR_BROWSER_DATA
                        }
                        ctx.startService(intent)
                    }
                    Toast.makeText(ctx, "Data sesi browser dibersihkan", Toast.LENGTH_SHORT).show()
                }
            }
            card.addView(clearNowBtn)
        })

        root.addView(buildCard("Transparansi Izin & Sistem") { card ->
            val notifBtn = TextView(ctx).apply {
                text = "Kelola Notifikasi Layanan di Pengaturan Android"
                setTextColor(colors.accent)
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setPadding(0, AppTheme.dp(ctx, 4), 0, AppTheme.dp(ctx, 12))
                setOnClickListener {
                    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                    }
                    startActivity(intent)
                }
            }

            val privacyDisclosure = TextView(ctx).apply {
                text = "Penggunaan Izin & Kebijakan Data:\n" +
                    "• Tampil di Atas Aplikasi Lain: Hanya untuk menggambar bubble & jendela melayang.\n" +
                    "• Internet: Memuat antarmuka web resmi Google, Gemini & ChatGPT.\n" +
                    "• Tidak ada pelacakan latar belakang, analitik pihak ketiga, atau pengumpulan riwayat ketikan."
                setTextColor(colors.textSecondary)
                textSize = 12.5f
                val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                lp.bottomMargin = AppTheme.dp(ctx, 12)
                layoutParams = lp
            }

            val infoText = TextView(ctx).apply {
                text = "Aplikasi: MUSIK • Versi: 2.0.0"
                setTextColor(colors.textPrimary)
                textSize = 13f
                setTypeface(null, Typeface.BOLD)
            }

            card.addView(notifBtn)
            card.addView(privacyDisclosure)
            card.addView(infoText)
        })

        scrollView.addView(root)
        return scrollView
    }

    private fun buildCard(header: String, contentBuilder: (LinearLayout) -> Unit): View {
        val ctx = requireContext()
        val colors = AppTheme.palette(ctx)

        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = AppTheme.roundedBox(ctx, colors.surface, colors.border, radiusDp = 18f)
            setPadding(AppTheme.dp(ctx, 18), AppTheme.dp(ctx, 16), AppTheme.dp(ctx, 18), AppTheme.dp(ctx, 16))
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.bottomMargin = AppTheme.dp(ctx, 14)
            layoutParams = lp
        }

        val headerView = TextView(ctx).apply {
            text = header
            setTextColor(colors.textPrimary)
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.bottomMargin = AppTheme.dp(ctx, 12)
            layoutParams = lp
        }

        card.addView(headerView)
        contentBuilder(card)
        return card
    }

    private fun createSliderRow(
        label: String,
        initialValue: Int,
        min: Int,
        max: Int,
        suffix: String,
        onChanged: (Int) -> Unit
    ): View {
        val ctx = requireContext()
        val colors = AppTheme.palette(ctx)

        val wrapper = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.bottomMargin = AppTheme.dp(ctx, 12)
            layoutParams = lp
        }

        val topRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val labelTv = TextView(ctx).apply {
            text = label
            setTextColor(colors.textPrimary)
            textSize = 13.5f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val valueTv = TextView(ctx).apply {
            text = "$initialValue$suffix"
            setTextColor(colors.accent)
            textSize = 13.5f
            setTypeface(null, Typeface.BOLD)
        }

        topRow.addView(labelTv)
        topRow.addView(valueTv)

        val seekBar = SeekBar(ctx).apply {
            this.max = max - min
            progress = (initialValue - min).coerceIn(0, max - min)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    val actual = min + p
                    valueTv.text = "$actual$suffix"
                    if (fromUser) onChanged(actual)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }

        wrapper.addView(topRow)
        wrapper.addView(seekBar)
        return wrapper
    }

    private fun createSwitchRow(
        title: String,
        subtitle: String,
        checked: Boolean,
        onToggle: (Boolean) -> Unit
    ): View {
        val ctx = requireContext()
        val colors = AppTheme.palette(ctx)

        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.topMargin = AppTheme.dp(ctx, 8)
            lp.bottomMargin = AppTheme.dp(ctx, 8)
            layoutParams = lp
        }

        val textCol = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = AppTheme.dp(ctx, 12)
            }
        }

        val titleTv = TextView(ctx).apply {
            text = title
            setTextColor(colors.textPrimary)
            textSize = 13.5f
            setTypeface(null, Typeface.BOLD)
        }

        val subTv = TextView(ctx).apply {
            text = subtitle
            setTextColor(colors.textSecondary)
            textSize = 12f
        }

        textCol.addView(titleTv)
        textCol.addView(subTv)

        val toggle = Switch(ctx).apply {
            isChecked = checked
            setOnCheckedChangeListener { _, isChecked -> onToggle(isChecked) }
        }

        row.addView(textCol)
        row.addView(toggle)
        return row
    }

    private fun notifyServiceConfigChanged() {
        if (FloatingOverlayService.isRunning.value) {
            val intent = Intent(requireContext(), FloatingOverlayService::class.java).apply {
                action = FloatingOverlayService.ACTION_REFRESH_CONFIG
            }
            requireContext().startService(intent)
        }
    }
}
