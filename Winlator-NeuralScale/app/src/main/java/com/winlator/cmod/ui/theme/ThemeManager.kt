package com.winlator.cmod.ui.theme

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import androidx.preference.PreferenceManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object WinlatorThemeManager {
    private const val PREF_KEY = "winlator_ui_theme"
    private const val PREF_MODE = "winlator_theme_mode"
    private const val PREF_ACCENT = "winlator_theme_accent"
    private const val PREF_CUSTOM = "winlator_theme_custom_color"

    private val currentState = MutableStateFlow(AppTheme.Default)
    val state: StateFlow<AppTheme> = currentState.asStateFlow()

    @Volatile
    private var initialized = false

    @Synchronized
    private fun ensureInitialized(context: Context) {
        if (initialized) return
        val prefs = PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
        val hasNewValues = prefs.contains(PREF_MODE) || prefs.contains(PREF_ACCENT)
        val theme = if (hasNewValues) {
            val mode = ThemeMode.fromId(prefs.getString(PREF_MODE, null))
            val accentId = prefs.getString(PREF_ACCENT, null)
            val storedCustom = prefs.getInt(PREF_CUSTOM, AccentPreset.BLUE.seedArgb)
            val accent = if (accentId == AppTheme.CUSTOM_ACCENT_ID) null else AccentPreset.fromId(accentId)
            AppTheme(
                mode = mode,
                accent = accent ?: if (accentId == AppTheme.CUSTOM_ACCENT_ID) null else AccentPreset.BLUE,
                customArgb = if (accentId == AppTheme.CUSTOM_ACCENT_ID) storedCustom else null
            )
        } else {
            migratedTheme(prefs.getString(PREF_KEY, null))
        }
        currentState.value = theme
        persist(context, theme)
        initialized = true
    }

    private fun persist(context: Context, theme: AppTheme) {
        val custom = theme.customArgb ?: theme.accent?.seedArgb ?: AccentPreset.BLUE.seedArgb
        PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
            .edit()
            .putString(PREF_MODE, theme.mode.id)
            .putString(PREF_ACCENT, theme.accentId)
            .putInt(PREF_CUSTOM, custom)
            .putString(PREF_KEY, legacyThemeId(theme))
            .apply()
    }

    @Composable
    fun currentTheme(): AppTheme {
        ensureInitialized(LocalContext.current)
        return state.collectAsState().value
    }

    fun currentTheme(context: Context): AppTheme {
        ensureInitialized(context)
        return currentState.value
    }

    fun setTheme(context: Context, theme: AppTheme) {
        ensureInitialized(context)
        if (currentState.value == theme) return
        currentState.value = theme
        persist(context, theme)
    }

    fun setMode(context: Context, mode: ThemeMode) {
        ensureInitialized(context)
        setTheme(context, currentState.value.copy(mode = mode))
    }

    fun setAccent(context: Context, accent: AccentPreset) {
        ensureInitialized(context)
        setTheme(context, currentState.value.copy(accent = accent, customArgb = null))
    }

    fun setCustomColor(context: Context, argb: Int) {
        ensureInitialized(context)
        setTheme(context, currentState.value.copy(accent = null, customArgb = argb))
    }

    fun reset(context: Context) {
        ensureInitialized(context)
        setTheme(context, AppTheme.Default)
    }
}
