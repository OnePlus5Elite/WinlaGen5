package com.winlator.cmod.ui.theme

import androidx.annotation.StringRes
import com.winlator.cmod.R

enum class ThemeMode(
    val id: String,
    @StringRes val labelRes: Int,
    @StringRes val descriptionRes: Int
) {
    LIGHT("light", R.string.ui_theme_light, R.string.ui_theme_light_desc),
    DARK("dark", R.string.ui_theme_dark, R.string.ui_theme_dark_desc),
    AMOLED("amoled", R.string.ui_theme_amoled, R.string.ui_theme_amoled_desc);

    companion object {
        fun fromId(id: String?): ThemeMode = entries.firstOrNull { it.id == id } ?: AMOLED
    }
}

enum class AccentPreset(
    val id: String,
    val seedArgb: Int,
    @StringRes val labelRes: Int,
    @StringRes val descriptionRes: Int
) {
    BLUE("blue", 0xFF4C8DFF.toInt(), R.string.ui_accent_blue, R.string.ui_accent_blue_desc),
    RED("red", 0xFFE5484D.toInt(), R.string.ui_accent_red, R.string.ui_accent_red_desc),
    PURPLE("purple", 0xFF9B6DFF.toInt(), R.string.ui_accent_purple, R.string.ui_accent_purple_desc),
    GREEN("green", 0xFF3EB66B.toInt(), R.string.ui_accent_green, R.string.ui_accent_green_desc),
    ORANGE("orange", 0xFFFF8A3D.toInt(), R.string.ui_accent_orange, R.string.ui_accent_orange_desc),
    YELLOW("yellow", 0xFFF2C94C.toInt(), R.string.ui_accent_yellow, R.string.ui_accent_yellow_desc),
    TEAL("teal", 0xFF2FB6AA.toInt(), R.string.ui_accent_teal, R.string.ui_accent_teal_desc),
    PINK("pink", 0xFFF062A5.toInt(), R.string.ui_accent_pink, R.string.ui_accent_pink_desc),
    BROWN("brown", 0xFF9C6B4A.toInt(), R.string.ui_accent_brown, R.string.ui_accent_brown_desc),
    INDIGO("indigo", 0xFF5C6BFF.toInt(), R.string.ui_accent_indigo, R.string.ui_accent_indigo_desc),
    LIME("lime", 0xFF9CCC3C.toInt(), R.string.ui_accent_lime, R.string.ui_accent_lime_desc),
    SKY("sky", 0xFF4CB8F5.toInt(), R.string.ui_accent_sky, R.string.ui_accent_sky_desc),
    MINT("mint", 0xFF55C9A6.toInt(), R.string.ui_accent_mint, R.string.ui_accent_mint_desc),
    PEACH("peach", 0xFFFFA07A.toInt(), R.string.ui_accent_peach, R.string.ui_accent_peach_desc),
    BLUE_GREY("blue_grey", 0xFF78909C.toInt(), R.string.ui_accent_blue_grey, R.string.ui_accent_blue_grey_desc);

    companion object {
        fun fromId(id: String?): AccentPreset? = entries.firstOrNull { it.id == id }
    }
}

data class AppTheme(
    val mode: ThemeMode = ThemeMode.AMOLED,
    val accent: AccentPreset? = AccentPreset.BLUE,
    val customArgb: Int? = null
) {
    val isCustom: Boolean get() = accent == null
    val accentId: String get() = accent?.id ?: CUSTOM_ACCENT_ID
    val seedArgb: Int get() = if (isCustom) customArgb ?: AccentPreset.BLUE.seedArgb else accent!!.seedArgb

    companion object {
        internal const val CUSTOM_ACCENT_ID = "custom"
        val Default = AppTheme(ThemeMode.AMOLED, AccentPreset.BLUE, null)
    }
}

internal fun migratedTheme(legacyId: String?): AppTheme = when (legacyId) {
    "white" -> AppTheme(ThemeMode.LIGHT, AccentPreset.BLUE_GREY, null)
    "ocean" -> AppTheme(ThemeMode.DARK, AccentPreset.BLUE, null)
    "forest" -> AppTheme(ThemeMode.DARK, AccentPreset.GREEN, null)
    "sunset" -> AppTheme(ThemeMode.DARK, AccentPreset.ORANGE, null)
    "violet" -> AppTheme(ThemeMode.DARK, AccentPreset.PURPLE, null)
    "crimson" -> AppTheme(ThemeMode.DARK, AccentPreset.RED, null)
    "rainbow" -> AppTheme.Default
    else -> AppTheme.Default
}

internal fun legacyThemeId(theme: AppTheme): String = when (theme.mode) {
    ThemeMode.LIGHT -> "white"
    ThemeMode.DARK, ThemeMode.AMOLED -> "amoled"
}
