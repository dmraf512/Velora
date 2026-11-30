package com.example.ui.theme

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import com.example.data.model.AppTheme

/**
 * Synchronous SharedPreferences mirror of VELORA's saved [AppTheme] used on cold launch before
 * asynchronous DataStore emits, paired with Android 12+ (`API 31+`) per-app night-mode persistence.
 *
 * Unavoidable Android OS cold-launch starting-window limitations:
 * - On Android 7-11 (`API 24-30`), the OS `system_server` renders the pre-process starting window
 *   from XML `values/` or `values-night/` qualifiers using the system night mode before application
 *   code starts (`AppCompat` is not used here and `MainActivity` extends `FragmentActivity`).
 * - Even on Android 12+ (`API 31+`), on the very first launch after fresh install or upgrade before
 *   [applyFrameworkNightMode] has persisted the per-app night mode to `UiModeManager`, the pre-process
 *   starting window follows the device's system night mode.
 * - Once [MainActivity.onCreate] begins, reading [getSavedTheme] synchronously aligns
 *   `window.setBackgroundDrawable`, `SplashScreen`, `SystemBarStyle`, and frame 0 of [VeloraTheme]
 *   with the saved VELORA theme so no secondary white/black flash occurs.
 */
object ThemeStartupMirror {
    private const val PREFS_NAME = "velora_startup_theme_mirror"
    private const val KEY_SAVED_THEME = "saved_app_theme"

    const val DARK_BG_COLOR_INT: Int = 0xFF080A0F.toInt()
    const val LIGHT_BG_COLOR_INT: Int = 0xFFF9F8F5.toInt()

    fun getSavedTheme(context: Context): AppTheme {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_SAVED_THEME, AppTheme.DARK.name)
        return runCatching {
            AppTheme.valueOf(raw ?: AppTheme.DARK.name)
        }.getOrDefault(AppTheme.DARK)
    }

    fun saveTheme(context: Context, theme: AppTheme) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SAVED_THEME, theme.name)
            .apply()
    }

    fun applyFrameworkNightMode(context: Context, theme: AppTheme) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val uiModeManager = context.applicationContext.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
                uiModeManager?.setApplicationNightMode(
                    if (theme == AppTheme.DARK) {
                        UiModeManager.MODE_NIGHT_YES
                    } else {
                        UiModeManager.MODE_NIGHT_NO
                    }
                )
            }
        }
    }

    fun backgroundColorInt(theme: AppTheme): Int {
        return if (theme == AppTheme.DARK) DARK_BG_COLOR_INT else LIGHT_BG_COLOR_INT
    }
}
