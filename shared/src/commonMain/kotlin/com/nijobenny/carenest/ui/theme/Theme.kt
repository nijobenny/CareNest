package com.nijobenny.carenest.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Fixed feedback colours used across every theme. */
object Feedback {
    val Success = Color(0xFF10B981)
    val Info = Color(0xFF3B82F6)
    val Error = Color(0xFFEF4444)
    val Warning = Color(0xFFF59E0B)
    val Gold = Color(0xFFFFC94A)
    val Flame = Color(0xFFFF7A1A)
    val FlameCore = Color(0xFFFFD25A)
}

@Immutable
data class MsColors(
    val isDark: Boolean,
    val background: Color,
    val backgroundAlt: Color,
    val glass: Color,
    val glassBorder: Color,
    val surfaceHigh: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val shadow: Color,
    val accent: Color,
    val accent2: Color,
    val accent3: Color,
) {
    val gradient: Brush get() = Brush.linearGradient(listOf(accent, accent2))
    val horizontalGradient: Brush get() = Brush.horizontalGradient(listOf(accent, accent2))
    val vividGradient: Brush get() = Brush.linearGradient(listOf(accent3, accent, accent2))
}

private fun base(dark: Boolean, accent: AccentTheme) = if (dark) {
    MsColors(
        isDark = true,
        background = Color(0xFF120A0E),
        backgroundAlt = Color(0xFF1C1218),
        glass = Color(0xEB1F1419),
        glassBorder = Color(0x1FFFFFFF),
        surfaceHigh = Color(0xFF2D2027),
        textPrimary = Color(0xFFFCF1F4),
        textMuted = Color(0xFFB79EA9),
        shadow = Color(0xFF000000),
        accent = Color(accent.primary),
        accent2 = Color(accent.secondary),
        accent3 = Color(accent.tertiary),
    )
} else {
    MsColors(
        isDark = false,
        background = Color(0xFFFFF6F7),
        backgroundAlt = Color(0xFFFBEAEE),
        glass = Color(0xF2FFFFFF),
        glassBorder = Color(0x1A3B1424),
        surfaceHigh = Color(0xFFF8E7EB),
        textPrimary = Color(0xFF2A1520),
        textMuted = Color(0xFF8A6A78),
        shadow = Color(0xFF4A1D30),
        accent = Color(accent.primary),
        accent2 = Color(accent.secondary),
        accent3 = Color(accent.tertiary),
    )
}

val LocalColors = staticCompositionLocalOf { base(false, AccentTheme.Rose) }


private val AppTypography = Typography(
    displaySmall = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 34.sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, letterSpacing = 0.3.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 0.6.sp),
)

/** Every colour animates when the theme or accent changes, so switching is a smooth cross-fade. */
@Composable
fun CareNestTheme(darkTheme: Boolean, accent: AccentTheme, content: @Composable () -> Unit) {
    val target = base(darkTheme, accent)
    val spec = tween<Color>(durationMillis = 500)
    val background by animateColorAsState(target.background, spec, label = "bg")
    val backgroundAlt by animateColorAsState(target.backgroundAlt, spec, label = "bgAlt")
    val glass by animateColorAsState(target.glass, spec, label = "glass")
    val glassBorder by animateColorAsState(target.glassBorder, spec, label = "border")
    val surfaceHigh by animateColorAsState(target.surfaceHigh, spec, label = "surfaceHigh")
    val textPrimary by animateColorAsState(target.textPrimary, spec, label = "text")
    val textMuted by animateColorAsState(target.textMuted, spec, label = "muted")
    val accent1 by animateColorAsState(target.accent, spec, label = "accent")
    val accent2 by animateColorAsState(target.accent2, spec, label = "accent2")
    val accent3 by animateColorAsState(target.accent3, spec, label = "accent3")

    val colors = target.copy(
        background = background,
        backgroundAlt = backgroundAlt,
        glass = glass,
        glassBorder = glassBorder,
        surfaceHigh = surfaceHigh,
        textPrimary = textPrimary,
        textMuted = textMuted,
        accent = accent1,
        accent2 = accent2,
        accent3 = accent3,
    )
    val scheme = if (darkTheme) {
        darkColorScheme(primary = accent1, secondary = accent2, tertiary = accent3, background = background, surface = glass, onSurface = textPrimary, onBackground = textPrimary)
    } else {
        lightColorScheme(primary = accent1, secondary = accent2, tertiary = accent3, background = background, surface = glass, onSurface = textPrimary, onBackground = textPrimary)
    }

    CompositionLocalProvider(LocalColors provides colors) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography, content = content)
    }
}
