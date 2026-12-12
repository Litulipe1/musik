package com.example.floatingsecure.data

import android.content.Context
import android.content.SharedPreferences
import androidx.appcompat.app.AppCompatDelegate

class PrefsManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("musik_floating_prefs", Context.MODE_PRIVATE)

    var themeMode: Int
        get() = prefs.getInt(KEY_THEME_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        set(value) = prefs.edit().putInt(KEY_THEME_MODE, value).apply()

    var windowAlpha: Float
        get() = prefs.getFloat(KEY_WINDOW_ALPHA, 0.96f)
        set(value) = prefs.edit().putFloat(KEY_WINDOW_ALPHA, value.coerceIn(0.30f, 1.0f)).apply()

    var windowWidthPercent: Int
        get() = prefs.getInt(KEY_WINDOW_WIDTH_PCT, 88)
        set(value) = prefs.edit().putInt(KEY_WINDOW_WIDTH_PCT, value.coerceIn(60, 100)).apply()

    var windowHeightPercent: Int
        get() = prefs.getInt(KEY_WINDOW_HEIGHT_PCT, 55)
        set(value) = prefs.edit().putInt(KEY_WINDOW_HEIGHT_PCT, value.coerceIn(35, 85)).apply()

    var bubbleSizeDp: Int
        get() = prefs.getInt(KEY_BUBBLE_SIZE, 52)
        set(value) = prefs.edit().putInt(KEY_BUBBLE_SIZE, value.coerceIn(40, 68)).apply()

    var hideBubbleOnMinimize: Boolean
        get() = prefs.getBoolean(KEY_HIDE_BUBBLE_MIN, true)
        set(value) = prefs.edit().putBoolean(KEY_HIDE_BUBBLE_MIN, value).apply()

    var lastAiServiceId: String
        get() = prefs.getString(KEY_LAST_AI, "gemini") ?: "gemini"
        set(value) = prefs.edit().putString(KEY_LAST_AI, value).apply()

    var isPrivacyMode: Boolean
        get() = prefs.getBoolean(KEY_PRIVACY_MODE, true)
        set(value) = prefs.edit().putBoolean(KEY_PRIVACY_MODE, value).apply()

    var clearSessionOnExit: Boolean
        get() = prefs.getBoolean(KEY_CLEAR_SESSION_EXIT, false)
        set(value) = prefs.edit().putBoolean(KEY_CLEAR_SESSION_EXIT, value).apply()

    var strictDomainGuard: Boolean
        get() = prefs.getBoolean(KEY_STRICT_DOMAIN, true)
        set(value) = prefs.edit().putBoolean(KEY_STRICT_DOMAIN, value).apply()

    var bubbleX: Int
        get() = prefs.getInt(KEY_BUBBLE_X, 24)
        set(value) = prefs.edit().putInt(KEY_BUBBLE_X, value).apply()

    var bubbleY: Int
        get() = prefs.getInt(KEY_BUBBLE_Y, 280)
        set(value) = prefs.edit().putInt(KEY_BUBBLE_Y, value).apply()

    companion object {
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_WINDOW_ALPHA = "window_alpha"
        private const val KEY_WINDOW_WIDTH_PCT = "window_width_pct"
        private const val KEY_WINDOW_HEIGHT_PCT = "window_height_pct"
        private const val KEY_BUBBLE_SIZE = "bubble_size"
        private const val KEY_HIDE_BUBBLE_MIN = "hide_bubble_min"
        private const val KEY_LAST_AI = "last_ai"
        private const val KEY_PRIVACY_MODE = "privacy_mode"
        private const val KEY_CLEAR_SESSION_EXIT = "clear_session_exit"
        private const val KEY_STRICT_DOMAIN = "strict_domain"
        private const val KEY_BUBBLE_X = "bubble_x"
        private const val KEY_BUBBLE_Y = "bubble_y"
    }
}
