package com.winlator.cmod.ui.theme

import com.winlator.cmod.ui.uiOptionLabel
import com.winlator.cmod.ui.uiStr
import android.R as AndroidR
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.ColorStateList
import android.view.View
import androidx.appcompat.widget.Toolbar
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.AbstractComposeView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.preference.PreferenceManager
import com.google.android.material.navigation.NavigationView
import com.winlator.cmod.R
import com.winlator.cmod.ui.WinZBottomNavigationView

enum class WinlatorThemeType(
    val id: String,
    private val nameKey: String,
    private val descriptionId: Int
) {
    AMOLED("amoled", "AMOLED", R.string.ui_pure_black_background_for_oled_displays),
    WHITE("white", "White", R.string.ui_theme_white_desc),
    OCEAN("ocean", "Ocean", R.string.ui_theme_ocean_desc),
    FOREST("forest", "Forest", R.string.ui_theme_forest_desc),
    SUNSET("sunset", "Sunset", R.string.ui_theme_sunset_desc),
    VIOLET("violet", "Violet", R.string.ui_theme_violet_desc),
    CRIMSON("crimson", "Crimson", R.string.ui_theme_crimson_desc);

    val displayName: String get() = uiOptionLabel(nameKey)
    val description: String get() = uiStr(descriptionId)

    companion object {
        fun fromId(id: String?): WinlatorThemeType = values().firstOrNull { it.id == id } ?: AMOLED
    }
}

object WinlatorThemeManager {
    private const val PREF_KEY = "winlator_ui_theme"
    private val currentState = mutableStateOf(WinlatorThemeType.AMOLED)
    private var initialized = false

    private fun ensureInitialized(context: Context) {
        if (initialized) return
        val prefs = PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
        val stored = prefs.getString(PREF_KEY, WinlatorThemeType.AMOLED.id)
        val theme = WinlatorThemeType.fromId(stored)
        if (stored != theme.id) prefs.edit().putString(PREF_KEY, theme.id).apply()
        currentState.value = theme
        initialized = true
    }

    @Composable
    fun currentTheme(): WinlatorThemeType {
        val context = LocalContext.current
        ensureInitialized(context)
        return currentState.value
    }

    fun currentTheme(context: Context): WinlatorThemeType {
        ensureInitialized(context)
        return currentState.value
    }

    fun setTheme(context: Context, theme: WinlatorThemeType) {
        ensureInitialized(context)
        if (currentState.value == theme) return
        PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
            .edit()
            .putString(PREF_KEY, theme.id)
            .apply()
        currentState.value = theme
    }
}

private val AmoledColors = darkColorScheme(
    primary = Color.White, onPrimary = Color.Black,
    primaryContainer = Color(0xFF191919), onPrimaryContainer = Color.White,
    secondary = Color(0xFFD0D0D0), onSecondary = Color.Black,
    secondaryContainer = Color(0xFF101010), onSecondaryContainer = Color(0xFFECECEC),
    background = Color.Black, onBackground = Color(0xFFF7F7F7),
    surface = Color(0xFF050505), onSurface = Color(0xFFF7F7F7),
    surfaceVariant = Color(0xFF0D0D0D), onSurfaceVariant = Color(0xFFAAAAAA),
    outline = Color(0xFF383838), outlineVariant = Color(0xFF202020),
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005)
)

private val WhiteColors = lightColorScheme(
    primary = Color(0xFF1F1F1F), onPrimary = Color.White,
    primaryContainer = Color(0xFFE2E2E2), onPrimaryContainer = Color(0xFF101010),
    secondary = Color(0xFF4A4A4A), onSecondary = Color.White,
    secondaryContainer = Color(0xFFEAEAEA), onSecondaryContainer = Color(0xFF1A1A1A),
    tertiary = Color(0xFF6B6B6B), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF0F0F0), onTertiaryContainer = Color(0xFF1F1F1F),
    background = Color.White, onBackground = Color(0xFF111111),
    surface = Color(0xFFFAFAFA), onSurface = Color(0xFF111111),
    surfaceVariant = Color(0xFFF0F0F0), onSurfaceVariant = Color(0xFF555555),
    outline = Color(0xFFBDBDBD), outlineVariant = Color(0xFFE0E0E0),
    error = Color(0xFFBA1A1A), onError = Color.White
)

private val OceanColors = darkColorScheme(
    primary = Color(0xFF4FC3F7), onPrimary = Color(0xFF00131F),
    primaryContainer = Color(0xFF0A3A57), onPrimaryContainer = Color(0xFFB3E5FC),
    secondary = Color(0xFF4DD0E1), onSecondary = Color(0xFF00151A),
    secondaryContainer = Color(0xFF0B3B47), onSecondaryContainer = Color(0xFFB2EBF2),
    tertiary = Color(0xFF82B1FF), onTertiary = Color(0xFF001A3D),
    tertiaryContainer = Color(0xFF16345C), onTertiaryContainer = Color(0xFFD6E4FF),
    background = Color(0xFF04121F), onBackground = Color(0xFFE6F4FF),
    surface = Color(0xFF071A2C), onSurface = Color(0xFFEAF6FF),
    surfaceVariant = Color(0xFF0D2740), onSurfaceVariant = Color(0xFFA9C7DB),
    outline = Color(0xFF3D6B8A), outlineVariant = Color(0xFF1C3D55),
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005)
)

private val ForestColors = darkColorScheme(
    primary = Color(0xFF66E39A), onPrimary = Color(0xFF00190B),
    primaryContainer = Color(0xFF0F4428), onPrimaryContainer = Color(0xFFB9F6D0),
    secondary = Color(0xFFA5D66F), onSecondary = Color(0xFF101F00),
    secondaryContainer = Color(0xFF2A3D12), onSecondaryContainer = Color(0xFFDDF7B8),
    tertiary = Color(0xFF5BD6C0), onTertiary = Color(0xFF002019),
    tertiaryContainer = Color(0xFF0D4038), onTertiaryContainer = Color(0xFFB8F4E8),
    background = Color(0xFF05140C), onBackground = Color(0xFFE8F7ED),
    surface = Color(0xFF081F13), onSurface = Color(0xFFEDFBF1),
    surfaceVariant = Color(0xFF0E2E1D), onSurfaceVariant = Color(0xFFAECBB9),
    outline = Color(0xFF3F7457), outlineVariant = Color(0xFF1C4430),
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005)
)

private val SunsetColors = darkColorScheme(
    primary = Color(0xFFFFB067), onPrimary = Color(0xFF2A1200),
    primaryContainer = Color(0xFF5A2E10), onPrimaryContainer = Color(0xFFFFDCC2),
    secondary = Color(0xFFFF8A65), onSecondary = Color(0xFF2A0A00),
    secondaryContainer = Color(0xFF5C2415), onSecondaryContainer = Color(0xFFFFD9CE),
    tertiary = Color(0xFFFFD54F), onTertiary = Color(0xFF261A00),
    tertiaryContainer = Color(0xFF4D3B00), onTertiaryContainer = Color(0xFFFFE9A8),
    background = Color(0xFF1A0B05), onBackground = Color(0xFFFFF1E6),
    surface = Color(0xFF241008), onSurface = Color(0xFFFFF3EA),
    surfaceVariant = Color(0xFF33180D), onSurfaceVariant = Color(0xFFD9B49C),
    outline = Color(0xFF8C5636), outlineVariant = Color(0xFF4A2917),
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005)
)

private val VioletColors = darkColorScheme(
    primary = Color(0xFFC9A7FF), onPrimary = Color(0xFF1A0038),
    primaryContainer = Color(0xFF3D1F66), onPrimaryContainer = Color(0xFFEBD9FF),
    secondary = Color(0xFFFF9BD6), onSecondary = Color(0xFF330A26),
    secondaryContainer = Color(0xFF4F1D3E), onSecondaryContainer = Color(0xFFFFD7EF),
    tertiary = Color(0xFF9FC6FF), onTertiary = Color(0xFF001A3D),
    tertiaryContainer = Color(0xFF1E3A66), onTertiaryContainer = Color(0xFFD7E6FF),
    background = Color(0xFF0E061A), onBackground = Color(0xFFF3EAFF),
    surface = Color(0xFF160B26), onSurface = Color(0xFFF6EEFF),
    surfaceVariant = Color(0xFF241538), onSurfaceVariant = Color(0xFFCDBBE3),
    outline = Color(0xFF6D5690), outlineVariant = Color(0xFF3A2954),
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005)
)

private val CrimsonColors = darkColorScheme(
    primary = Color(0xFFFF8A9E), onPrimary = Color(0xFF33000D),
    primaryContainer = Color(0xFF5C1424), onPrimaryContainer = Color(0xFFFFD9DF),
    secondary = Color(0xFFFFB07A), onSecondary = Color(0xFF2B1200),
    secondaryContainer = Color(0xFF4D2410), onSecondaryContainer = Color(0xFFFFDEC8),
    tertiary = Color(0xFFE7C66B), onTertiary = Color(0xFF261C00),
    tertiaryContainer = Color(0xFF463700), onTertiaryContainer = Color(0xFFFFE9A8),
    background = Color(0xFF17060A), onBackground = Color(0xFFFFECEF),
    surface = Color(0xFF220A10), onSurface = Color(0xFFFFF0F3),
    surfaceVariant = Color(0xFF31121A), onSurfaceVariant = Color(0xFFDCB4BE),
    outline = Color(0xFF8A4C5C), outlineVariant = Color(0xFF4A2530),
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005)
)

internal fun winlatorColorScheme(theme: WinlatorThemeType): ColorScheme = when (theme) {
    WinlatorThemeType.AMOLED -> AmoledColors
    WinlatorThemeType.WHITE -> WhiteColors
    WinlatorThemeType.OCEAN -> OceanColors
    WinlatorThemeType.FOREST -> ForestColors
    WinlatorThemeType.SUNSET -> SunsetColors
    WinlatorThemeType.VIOLET -> VioletColors
    WinlatorThemeType.CRIMSON -> CrimsonColors
}

internal val WinlatorTypography = Typography(
    displaySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 38.sp, lineHeight = 44.sp, letterSpacing = (-0.6).sp),
    headlineLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 34.sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 34.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 23.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 20.sp)
)

internal val WinlatorShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp), small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp), large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun WinlatorTheme(content: @Composable () -> Unit) {
    com.winlator.cmod.ui.UiStrings.install(LocalContext.current)
    val theme = WinlatorThemeManager.currentTheme()
    val colors = winlatorColorScheme(theme)
    val chromeColors = remember(theme) { winlatorColorScheme(theme) }
    ConfigureComposeHostFocus()
    HideSystemBars(theme, chromeColors)
    ApplyLegacyChrome(chromeColors)
    MaterialTheme(colorScheme = colors, typography = WinlatorTypography, shapes = WinlatorShapes) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground
        ) {
            key(LocalConfiguration.current.locales.toLanguageTags()) { content() }
        }
    }
}

@Composable
fun WinZTheme(content: @Composable () -> Unit) = WinlatorTheme(content)

@Composable
private fun ConfigureComposeHostFocus() {
    val owner = LocalView.current
    DisposableEffect(owner) {
        val previousHighlight = owner.defaultFocusHighlightEnabled
        owner.defaultFocusHighlightEnabled = false
        val host = owner.parent as? AbstractComposeView
        val previousHostFocusable = host?.focusable
        val previousHostTouchFocus = host?.isFocusableInTouchMode
        val previousHostHighlight = host?.defaultFocusHighlightEnabled
        val previousDescendantFocus = host?.descendantFocusability
        val previousAccessibility = host?.importantForAccessibility
        host?.apply {
            isFocusableInTouchMode = false
            isFocusable = false
            descendantFocusability = android.view.ViewGroup.FOCUS_AFTER_DESCENDANTS
            defaultFocusHighlightEnabled = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        onDispose {
            owner.defaultFocusHighlightEnabled = previousHighlight
            host?.apply {
                isFocusableInTouchMode = previousHostTouchFocus!!
                focusable = previousHostFocusable!!
                descendantFocusability = previousDescendantFocus!!
                defaultFocusHighlightEnabled = previousHostHighlight!!
                importantForAccessibility = previousAccessibility!!
            }
        }
    }
}

@Composable
private fun HideSystemBars(theme: WinlatorThemeType, colors: ColorScheme) {
    val activity = LocalContext.current.findActivity()
    DisposableEffect(activity, theme, colors) {
        val window = activity?.window
        if (window != null) {
            WindowCompat.setDecorFitsSystemWindows(window, false)
            window.statusBarColor = colors.background.toArgb()
            window.navigationBarColor = colors.background.toArgb()
            val controller = WindowInsetsControllerCompat(window, window.decorView)
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            val lightBars = theme == WinlatorThemeType.WHITE
            controller.isAppearanceLightStatusBars = lightBars
            controller.isAppearanceLightNavigationBars = lightBars
        }
        onDispose { }
    }
}

@Composable
private fun ApplyLegacyChrome(colors: ColorScheme) {
    val activity = LocalContext.current.findActivity()
    DisposableEffect(activity, colors) {
        activity?.let { host ->
            val background = colors.background.toArgb()
            val surface = colors.surface.toArgb()
            val onSurface = colors.onSurface.toArgb()

            host.window.decorView.setBackgroundColor(background)
            host.findViewById<DrawerLayout>(R.id.DrawerLayout)?.let { drawerLayout ->
                drawerLayout.setBackgroundColor(background)
                if (drawerLayout.childCount > 0) {
                    drawerLayout.getChildAt(0)?.setBackgroundColor(background)
                }
            }
            host.findViewById<View>(R.id.FLFragmentContainer)?.setBackgroundColor(background)

            val toolbar = host.findViewById<Toolbar>(R.id.Toolbar)
            toolbar?.setBackgroundColor(surface)
            toolbar?.setTitleTextColor(onSurface)
            toolbar?.navigationIcon = toolbar?.navigationIcon?.mutate()?.apply { setTint(onSurface) }
            toolbar?.menu?.let { menu ->
                for (i in 0 until menu.size()) {
                    menu.getItem(i).icon?.mutate()?.setTint(onSurface)
                }
            }

            val selectedStates = arrayOf(
                intArrayOf(AndroidR.attr.state_checked),
                intArrayOf()
            )
            val navColors = intArrayOf(colors.primary.toArgb(), colors.onSurfaceVariant.toArgb())
            val tint = ColorStateList(selectedStates, navColors)
            val bottomNavTint = ColorStateList(
                selectedStates,
                intArrayOf(colors.onSurface.toArgb(), colors.onSurfaceVariant.toArgb())
            )

            host.findViewById<WinZBottomNavigationView>(R.id.BottomNavigation)?.let { bottom ->
                bottom.setNavigationBackgroundTint(ColorStateList.valueOf(surface))
                bottom.setItemIconTintList(bottomNavTint)
                bottom.setItemTextColor(bottomNavTint)
                bottom.setItemRippleColor(ColorStateList.valueOf(colors.onSurface.copy(alpha = 0.14f).toArgb()))
            }

            host.findViewById<NavigationView>(R.id.NavigationView)?.let { drawer ->
                drawer.setBackgroundColor(surface)
                drawer.itemIconTintList = tint
                drawer.itemTextColor = ColorStateList.valueOf(onSurface)
            }
        }
        onDispose { }
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
