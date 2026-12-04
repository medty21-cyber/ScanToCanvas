package com.scantocanvas.app.data.local

import android.content.Context
import android.content.SharedPreferences
import com.scantocanvas.app.domain.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class UserPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    private val theme = MutableStateFlow(readTheme())
    val themeMode: StateFlow<ThemeMode> = theme.asStateFlow()

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == KEY_THEME) theme.value = readTheme()
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun setTheme(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
    }

    fun hasAskedForCamera(): Boolean = prefs.getBoolean(KEY_CAMERA_ASKED, false)

    fun setCameraAsked() {
        prefs.edit().putBoolean(KEY_CAMERA_ASKED, true).apply()
    }

    private fun readTheme(): ThemeMode {
        val raw = prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name)
        return runCatching { ThemeMode.valueOf(raw ?: ThemeMode.SYSTEM.name) }.getOrDefault(ThemeMode.SYSTEM)
    }

    private companion object {
        const val FILE = "user_prefs"
        const val KEY_THEME = "theme_mode"
        const val KEY_CAMERA_ASKED = "camera_asked"
    }
}
