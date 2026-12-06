package com.ultimate.designsystem

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.ultimate.model.AppearancePreferences
import com.ultimate.model.ThemePreset
import kotlin.math.abs

private val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

private val ExpressiveTypography = Typography(
    displayLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 57.sp, lineHeight = 60.sp, letterSpacing = (-1.6).sp),
    displayMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 45.sp, lineHeight = 50.sp, letterSpacing = (-1.2).sp),
    displaySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold, fontSize = 36.sp, lineHeight = 42.sp, letterSpacing = (-0.8).sp),
    headlineLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold, fontSize = 32.sp, lineHeight = 38.sp, letterSpacing = (-0.6).sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.4).sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-0.3).sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = 0.sp),
    titleSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.2.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 10.sp, lineHeight = 14.sp, letterSpacing = 0.4.sp)
)

@Immutable
data class UltimateAccents(
    val glow: Color,
    val success: Color,
    val warning: Color,
    val danger: Color
)

val LocalUltimateAccents: ProvidableCompositionLocal<UltimateAccents> =
    staticCompositionLocalOf {
        UltimateAccents(
            glow = Color(0xFF7C6BFF),
            success = Color(0xFF2E7D5B),
            warning = Color(0xFF9A6B00),
            danger = Color(0xFFB3261E)
        )
    }

@Composable
fun UltimateTheme(
    preferences: AppearancePreferences = AppearancePreferences(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val scheme = remember(preferences.theme, preferences.customAccent, preferences.forceDarkCustom, systemDark) {
        buildScheme(
            context = context,
            theme = preferences.theme,
            customAccent = preferences.customAccent,
            forceDark = preferences.forceDarkCustom,
            systemDark = systemDark
        )
    }
    val onSurface = scheme.onSurface
    val accents = remember(scheme) {
        UltimateAccents(
            glow = scheme.primary,
            success = if (scheme.isDark) Color(0xFF74D5AE) else Color(0xFF176A4A),
            warning = if (scheme.isDark) Color(0xFFFFC46B) else Color(0xFF8A5D00),
            danger = if (scheme.isDark) Color(0xFFFFB4AB) else Color(0xFFB3261E)
        )
    }
    CompositionLocalProvider(LocalUltimateAccents provides accents) {
        MaterialTheme(
            colorScheme = scheme,
            typography = ExpressiveTypography,
            shapes = ExpressiveShapes,
            content = content
        )
    }
}

private val ColorScheme.isDark: Boolean get() = surface.luminance < 0.5f

private val Color.luminance: Float
    get() = 0.2126f * red + 0.7152f * green + 0.0722f * blue

private fun buildScheme(
    context: android.content.Context,
    theme: ThemePreset,
    customAccent: Long,
    forceDark: Boolean,
    systemDark: Boolean
): ColorScheme {
    if (theme == ThemePreset.DYNAMIC) {
        return if (Build.VERSION.SDK_INT >= 31) {
            if (systemDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            if (systemDark) violetDark() else violetLight()
        }
    }
    if (theme == ThemePreset.LIGHT) return violetLight()
    if (theme == ThemePreset.DARK) return violetDark()
    if (theme == ThemePreset.AMOLED) return amoled()
    if (theme == ThemePreset.MIDNIGHT) return midnight()
    if (theme == ThemePreset.GRAPHITE) return graphite()
    if (theme == ThemePreset.OCEAN) return if (systemDark) oceanDark() else oceanLight()
    if (theme == ThemePreset.VIOLET) return if (systemDark) violetDark() else violetLight()
    if (theme == ThemePreset.EMERALD) return if (systemDark) emeraldDark() else emeraldLight()
    val custom = Color(customAccent)
    return if (forceDark || systemDark) customDark(custom) else customLight(custom)
}

private fun lightFrom(primary: Color, secondary: Color, tertiary: Color, surface: Color = Color(0xFFF8F7FC)): ColorScheme =
    lightColorScheme(
        primary = primary,
        onPrimary = Color.White,
        primaryContainer = primary.copy(alpha = 0.14f).compositeOver(Color.White),
        onPrimaryContainer = primary.darken(0.35f),
        secondary = secondary,
        onSecondary = Color.White,
        secondaryContainer = secondary.copy(alpha = 0.13f).compositeOver(Color.White),
        onSecondaryContainer = secondary.darken(0.35f),
        tertiary = tertiary,
        onTertiary = Color.White,
        tertiaryContainer = tertiary.copy(alpha = 0.13f).compositeOver(Color.White),
        onTertiaryContainer = tertiary.darken(0.35f),
        background = surface,
        onBackground = Color(0xFF1B1B20),
        surface = surface,
        onSurface = Color(0xFF1B1B20),
        surfaceVariant = Color(0xFFE8E7ED),
        onSurfaceVariant = Color(0xFF5C5D68),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF4F2F8),
        surfaceContainer = Color(0xFFEFEDF4),
        surfaceContainerHigh = Color(0xFFE9E7EF),
        surfaceContainerHighest = Color(0xFFE3E1E9),
        outline = Color(0xFF7D7D88),
        outlineVariant = Color(0xFFCAC8D2),
        error = Color(0xFFB3261E),
        errorContainer = Color(0xFFF9DEDC),
        onErrorContainer = Color(0xFF410E0B),
        inverseSurface = Color(0xFF303036),
        inverseOnSurface = Color(0xFFF3F0F7),
        inversePrimary = primary.lighten(0.35f),
        scrim = Color.Black
    )

private fun darkFrom(primary: Color, secondary: Color, tertiary: Color, surface: Color = Color(0xFF121218), pureBlack: Boolean = false): ColorScheme =
    darkColorScheme(
        primary = primary,
        onPrimary = if (primary.luminance > 0.55f) Color(0xFF17131F) else Color.White,
        primaryContainer = primary.darken(0.58f),
        onPrimaryContainer = primary.lighten(0.55f),
        secondary = secondary,
        onSecondary = if (secondary.luminance > 0.55f) Color(0xFF17131F) else Color.White,
        secondaryContainer = secondary.darken(0.56f),
        onSecondaryContainer = secondary.lighten(0.55f),
        tertiary = tertiary,
        onTertiary = if (tertiary.luminance > 0.55f) Color(0xFF17131F) else Color.White,
        tertiaryContainer = tertiary.darken(0.55f),
        onTertiaryContainer = tertiary.lighten(0.5f),
        background = surface,
        onBackground = Color(0xFFF0EDF5),
        surface = surface,
        onSurface = Color(0xFFF0EDF5),
        surfaceVariant = if (pureBlack) Color(0xFF1A1A1A) else Color(0xFF2A2933),
        onSurfaceVariant = Color(0xFFB7B4C2),
        surfaceContainerLowest = if (pureBlack) Color(0xFF000000) else surface.darken(0.15f),
        surfaceContainerLow = if (pureBlack) Color(0xFF0A0A0A) else surface.lighten(0.03f),
        surfaceContainer = if (pureBlack) Color(0xFF101010) else surface.lighten(0.05f),
        surfaceContainerHigh = if (pureBlack) Color(0xFF151515) else surface.lighten(0.08f),
        surfaceContainerHighest = if (pureBlack) Color(0xFF1C1C1C) else surface.lighten(0.11f),
        outline = Color(0xFF8B8895),
        outlineVariant = if (pureBlack) Color(0xFF2A2A2A) else Color(0xFF46444F),
        error = Color(0xFFFFB4AB),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        inverseSurface = Color(0xFFE7E2EC),
        inverseOnSurface = Color(0xFF302E36),
        inversePrimary = primary.darken(0.2f),
        scrim = Color.Black
    )

private fun violetLight() = lightFrom(Color(0xFF5B4BD6), Color(0xFF8155A5), Color(0xFF0E7C86))
private fun violetDark() = darkFrom(Color(0xFFB9B0FF), Color(0xFFE0B6FF), Color(0xFF77D6DE))
private fun amoled() = darkFrom(Color(0xFFC9BEFF), Color(0xFFFFB2D9), Color(0xFF86E0DF), surface = Color.Black, pureBlack = true)
private fun midnight() = darkFrom(Color(0xFF8EB8FF), Color(0xFFA9C7FF), Color(0xFF7DE2D1), surface = Color(0xFF0B1220))
private fun graphite() = darkFrom(Color(0xFFE8C27A), Color(0xFFC9C6BE), Color(0xFFB6C7D8), surface = Color(0xFF171715))
private fun oceanLight() = lightFrom(Color(0xFF006B77), Color(0xFF2B6B8E), Color(0xFF006D3B), surface = Color(0xFFF4FAFB))
private fun oceanDark() = darkFrom(Color(0xFF64D7E4), Color(0xFF9CCBFF), Color(0xFF74DDAA), surface = Color(0xFF07171B))
private fun emeraldLight() = lightFrom(Color(0xFF156C45), Color(0xFF3B6A3C), Color(0xFF2B6388), surface = Color(0xFFF5FAF5))
private fun emeraldDark() = darkFrom(Color(0xFF80DCA9), Color(0xFFA5D6A0), Color(0xFF9CCBF5), surface = Color(0xFF0B1710))
private fun customLight(accent: Color) = lightFrom(accent, accent.rotateHue(28f), accent.rotateHue(-42f))
private fun customDark(accent: Color) = darkFrom(accent.lighten(0.35f), accent.lighten(0.48f).rotateHue(20f), accent.lighten(0.38f).rotateHue(-35f))

private fun Color.darken(amount: Float): Color {
    val factor = (1f - amount).coerceIn(0f, 1f)
    return Color(red * factor, green * factor, blue * factor, alpha)
}

private fun Color.lighten(amount: Float): Color = Color(
    red + (1f - red) * amount,
    green + (1f - green) * amount,
    blue + (1f - blue) * amount,
    alpha
)

private fun Color.compositeOver(background: Color): Color {
    val a = alpha
    return Color(
        red * a + background.red * (1 - a),
        green * a + background.green * (1 - a),
        blue * a + background.blue * (1 - a),
        1f
    )
}

private fun Color.rotateHue(degrees: Float): Color {
    val max = maxOf(red, green, blue)
    val min = minOf(red, green, blue)
    var hue = when (max) {
        red -> 60f * (((green - blue) / (max - min).coerceAtLeast(0.0001f)) % 6f)
        green -> 60f * (((blue - red) / (max - min).coerceAtLeast(0.0001f)) + 2f)
        else -> 60f * (((red - green) / (max - min).coerceAtLeast(0.0001f)) + 4f)
    }
    if (hue < 0) hue += 360f
    hue = (hue + degrees + 360f) % 360f
    val c = max - min
    val x = c * (1 - abs((hue / 60f) % 2 - 1))
    val m = min
    val rgb = when {
        hue < 60f -> Triple(c, x, 0f)
        hue < 120f -> Triple(x, c, 0f)
        hue < 180f -> Triple(0f, c, x)
        hue < 240f -> Triple(0f, x, c)
        hue < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(rgb.first + m, rgb.second + m, rgb.third + m, alpha)
}
