package com.flxrs.dankchat.ui.theme

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import androidx.core.content.getSystemService
import com.flxrs.dankchat.preferences.appearance.ThemePreference

// Applies to everything Android draws from resources, like the splash screen and the window background
fun Context.applyNightMode(theme: ThemePreference) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        return
    }

    val nightMode = when (theme) {
        ThemePreference.System -> UiModeManager.MODE_NIGHT_AUTO
        ThemePreference.Dark -> UiModeManager.MODE_NIGHT_YES
        ThemePreference.Light -> UiModeManager.MODE_NIGHT_NO
    }
    getSystemService<UiModeManager>()?.setApplicationNightMode(nightMode)
}
