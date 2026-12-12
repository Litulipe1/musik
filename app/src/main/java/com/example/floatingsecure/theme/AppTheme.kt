package com.example.floatingsecure.theme

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import androidx.appcompat.app.AppCompatDelegate

object AppTheme {

    data class Palette(
        val background: Int,
        val surface: Int,
        val surfaceElevated: Int,
        val border: Int,
        val textPrimary: Int,
        val textSecondary: Int,
        val accent: Int,
        val accentText: Int,
        val danger: Int,
        val success: Int
    )

    private val LightPalette = Palette(
        background = Color.parseColor("#F6F7F9"),
        surface = Color.parseColor("#FFFFFF"),
        surfaceElevated = Color.parseColor("#EEF1F5"),
        border = Color.parseColor("#DCE1E8"),
        textPrimary = Color.parseColor("#111418"),
        textSecondary = Color.parseColor("#5A6472"),
        accent = Color.parseColor("#185ABC"),
        accentText = Color.parseColor("#FFFFFF"),
        danger = Color.parseColor("#C62828"),
        success = Color.parseColor("#1B7A43")
    )

    private val DarkPalette = Palette(
        background = Color.parseColor("#0D1015"),
        surface = Color.parseColor("#161B22"),
        surfaceElevated = Color.parseColor("#212731"),
        border = Color.parseColor("#2D3542"),
        textPrimary = Color.parseColor("#F0F4F8"),
        textSecondary = Color.parseColor("#9BA5B4"),
        accent = Color.parseColor("#4C8DF6"),
        accentText = Color.parseColor("#0A101A"),
        danger = Color.parseColor("#EF5350"),
        success = Color.parseColor("#4CAF50")
    )

    fun applyThemeMode(mode: Int) {
        AppCompatDelegate.setDefaultNightMode(mode)
    }

    fun isDark(context: Context): Boolean {
        val nightModeFlags = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return nightModeFlags == Configuration.UI_MODE_NIGHT_YES
    }

    fun palette(context: Context): Palette {
        return if (isDark(context)) DarkPalette else LightPalette
    }

    fun roundedBox(
        context: Context,
        fillColor: Int,
        strokeColor: Int = Color.TRANSPARENT,
        radiusDp: Float = 16f,
        strokeWidthDp: Float = 1f
    ): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(fillColor)
            cornerRadius = dpToPx(context, radiusDp)
            if (strokeColor != Color.TRANSPARENT) {
                setStroke(dpToPx(context, strokeWidthDp).toInt(), strokeColor)
            }
        }
    }

    fun circleBox(
        context: Context,
        fillColor: Int,
        strokeColor: Int = Color.TRANSPARENT,
        strokeWidthDp: Float = 1.5f
    ): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(fillColor)
            if (strokeColor != Color.TRANSPARENT) {
                setStroke(dpToPx(context, strokeWidthDp).toInt(), strokeColor)
            }
        }
    }

    fun dpToPx(context: Context, dp: Float): Float {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp,
            context.resources.displayMetrics
        )
    }

    fun dp(context: Context, dp: Int): Int {
        return dpToPx(context, dp.toFloat()).toInt()
    }
}
