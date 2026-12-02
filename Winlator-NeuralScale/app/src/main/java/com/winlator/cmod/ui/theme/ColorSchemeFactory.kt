package com.winlator.cmod.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

private val colorSchemeCache = ConcurrentHashMap<AppTheme, ColorScheme>()

internal fun winlatorColorScheme(theme: AppTheme): ColorScheme =
    colorSchemeCache.getOrPut(theme) { buildColorScheme(theme) }

private fun buildColorScheme(theme: AppTheme): ColorScheme {
    val hsl = colorToHsl(Color(theme.seedArgb))
    val hue = hsl[0]
    val saturation = hsl[1].coerceAtLeast(0.35f)
    return when (theme.mode) {
        ThemeMode.LIGHT -> lightScheme(hue, saturation)
        ThemeMode.DARK -> darkScheme(hue, saturation, amoled = false)
        ThemeMode.AMOLED -> darkScheme(hue, saturation, amoled = true)
    }
}

private fun lightScheme(hue: Float, saturation: Float): ColorScheme {
    val primaryLightness = if (hue in 35f..75f) 0.34f else 0.42f
    val primary = hsl(hue, max(saturation, 0.55f), primaryLightness)
    val primaryContainer = hsl(hue, saturation * 0.72f, 0.88f)
    val secondary = hsl(hue + 18f, saturation * 0.62f, 0.40f)
    val secondaryContainer = hsl(hue + 18f, saturation * 0.48f, 0.91f)
    val tertiary = hsl(hue + 62f, saturation * 0.52f, 0.38f)
    val tertiaryContainer = hsl(hue + 62f, saturation * 0.42f, 0.91f)
    val background = hsl(hue, 0.035f, 0.985f)
    val surface = hsl(hue, 0.030f, 0.995f)
    val surfaceVariant = hsl(hue, 0.045f, 0.93f)
    val outline = hsl(hue, 0.045f, 0.64f)

    return lightColorScheme(
        primary = primary, onPrimary = onColor(primary),
        primaryContainer = primaryContainer, onPrimaryContainer = onColor(primaryContainer),
        inversePrimary = hsl(hue, saturation, 0.76f),
        secondary = secondary, onSecondary = onColor(secondary),
        secondaryContainer = secondaryContainer, onSecondaryContainer = onColor(secondaryContainer),
        tertiary = tertiary, onTertiary = onColor(tertiary),
        tertiaryContainer = tertiaryContainer, onTertiaryContainer = onColor(tertiaryContainer),
        background = background, onBackground = Color(0xFF111111),
        surface = surface, onSurface = Color(0xFF111111),
        surfaceVariant = surfaceVariant, onSurfaceVariant = Color(0xFF4A4A4A),
        surfaceTint = primary,
        inverseSurface = Color(0xFF303030), inverseOnSurface = Color(0xFFF7F7F7),
        error = Color(0xFFBA1A1A), onError = Color.White,
        errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF410002),
        outline = outline, outlineVariant = hsl(hue, 0.035f, 0.82f),
        scrim = Color.Black,
        surfaceBright = Color.White,
        surfaceDim = hsl(hue, 0.035f, 0.90f),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = hsl(hue, 0.035f, 0.965f),
        surfaceContainer = hsl(hue, 0.040f, 0.945f),
        surfaceContainerHigh = hsl(hue, 0.040f, 0.925f),
        surfaceContainerHighest = hsl(hue, 0.040f, 0.905f)
    )
}

private fun darkScheme(hue: Float, saturation: Float, amoled: Boolean): ColorScheme {
    val primaryLightness = if (hue in 35f..75f) 0.82f else 0.76f
    val primary = hsl(hue, max(saturation, 0.55f), primaryLightness)
    val primaryContainer = hsl(hue, saturation * 0.48f, if (amoled) 0.20f else 0.28f)
    val secondary = hsl(hue + 18f, saturation * 0.48f, 0.74f)
    val secondaryContainer = hsl(hue + 18f, saturation * 0.38f, if (amoled) 0.18f else 0.26f)
    val tertiary = hsl(hue + 62f, saturation * 0.42f, 0.75f)
    val tertiaryContainer = hsl(hue + 62f, saturation * 0.34f, if (amoled) 0.19f else 0.27f)
    val background = if (amoled) Color.Black else hsl(hue, 0.10f, 0.055f)
    val surface = if (amoled) hsl(hue, 0.14f, 0.012f) else hsl(hue, 0.10f, 0.075f)
    val surfaceVariant = hsl(hue, 0.11f, if (amoled) 0.07f else 0.15f)
    val outline = hsl(hue, 0.08f, if (amoled) 0.36f else 0.48f)

    return darkColorScheme(
        primary = primary, onPrimary = onColor(primary),
        primaryContainer = primaryContainer, onPrimaryContainer = onColor(primaryContainer),
        inversePrimary = hsl(hue, saturation, 0.42f),
        secondary = secondary, onSecondary = onColor(secondary),
        secondaryContainer = secondaryContainer, onSecondaryContainer = onColor(secondaryContainer),
        tertiary = tertiary, onTertiary = onColor(tertiary),
        tertiaryContainer = tertiaryContainer, onTertiaryContainer = onColor(tertiaryContainer),
        background = background, onBackground = Color(0xFFF1F1F1),
        surface = surface, onSurface = Color(0xFFF5F5F5),
        surfaceVariant = surfaceVariant, onSurfaceVariant = Color(0xFFC2C2C2),
        surfaceTint = primary,
        inverseSurface = Color(0xFFE6E6E6), inverseOnSurface = Color(0xFF1A1A1A),
        error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6),
        outline = outline, outlineVariant = hsl(hue, 0.09f, if (amoled) 0.18f else 0.26f),
        scrim = Color.Black,
        surfaceBright = hsl(hue, 0.10f, if (amoled) 0.10f else 0.18f),
        surfaceDim = hsl(hue, 0.08f, if (amoled) 0f else 0.05f),
        surfaceContainerLowest = if (amoled) Color.Black else hsl(hue, 0.10f, 0.03f),
        surfaceContainerLow = hsl(hue, 0.10f, if (amoled) 0.02f else 0.06f),
        surfaceContainer = hsl(hue, 0.10f, if (amoled) 0.04f else 0.10f),
        surfaceContainerHigh = hsl(hue, 0.10f, if (amoled) 0.06f else 0.13f),
        surfaceContainerHighest = hsl(hue, 0.10f, if (amoled) 0.08f else 0.16f)
    )
}

private fun hsl(hue: Float, saturation: Float, lightness: Float): Color {
    val h = normalizeHue(hue)
    val s = saturation.coerceIn(0f, 1f)
    val l = lightness.coerceIn(0f, 1f)
    val chroma = (1f - abs(2f * l - 1f)) * s
    val section = h / 60f
    val x = chroma * (1f - abs(section % 2f - 1f))
    val (r, g, b) = when {
        section < 1f -> Triple(chroma, x, 0f)
        section < 2f -> Triple(x, chroma, 0f)
        section < 3f -> Triple(0f, chroma, x)
        section < 4f -> Triple(0f, x, chroma)
        section < 5f -> Triple(x, 0f, chroma)
        else -> Triple(chroma, 0f, x)
    }
    val m = l - chroma / 2f
    return Color(r + m, g + m, b + m, 1f)
}

private fun colorToHsl(color: Color): FloatArray {
    val r = color.red
    val g = color.green
    val b = color.blue
    val maxChannel = max(r, max(g, b))
    val minChannel = min(r, min(g, b))
    val lightness = (maxChannel + minChannel) / 2f
    val delta = maxChannel - minChannel
    val saturation = if (delta == 0f) 0f else delta / (1f - abs(2f * lightness - 1f))
    val hue = when {
        delta == 0f -> 0f
        maxChannel == r -> 60f * (((g - b) / delta) % 6f)
        maxChannel == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }
    return floatArrayOf(normalizeHue(hue), saturation, lightness)
}

private fun normalizeHue(hue: Float): Float = ((hue % 360f) + 360f) % 360f

private fun onColor(background: Color): Color {
    val dark = Color(0xFF111111)
    val light = Color.White
    return if (contrast(dark, background) >= contrast(light, background)) dark else light
}

private fun contrast(a: Color, b: Color): Float {
    val first = luminance(a)
    val second = luminance(b)
    return (max(first, second) + 0.05f) / (min(first, second) + 0.05f)
}

private fun luminance(color: Color): Float {
    fun channel(value: Float): Float =
        if (value <= 0.03928f) value / 12.92f else ((value + 0.055f) / 1.055f).pow(2.4f)
    return 0.2126f * channel(color.red) +
        0.7152f * channel(color.green) +
        0.0722f * channel(color.blue)
}
