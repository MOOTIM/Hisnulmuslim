package com.hisnulmuslim.app.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.sp

/** Extra "HUD" colours the Material scheme has no slot for: glass fills, glow, neon accents. */
@Immutable
data class FxColors(
    val bgTop: Color,
    val bgBottom: Color,
    val glowA: Color,
    val glowB: Color,
    val glowC: Color,
    val glass: Color,
    val glassStrong: Color,
    val borderStart: Color,
    val borderEnd: Color,
    val neon: Color,
    val neon2: Color,
    val gold: Color,
    val dim: Color,
    val pattern: Color,
)

private val DarkFx = FxColors(
    bgTop = Color(0xFF060A0F),
    bgBottom = Color(0xFF0A1420),
    glowA = Color(0xFF00E5C3).copy(alpha = 0.20f),
    glowB = Color(0xFF5B6CFF).copy(alpha = 0.22f),
    glowC = Color(0xFFFFC857).copy(alpha = 0.08f),
    glass = Color(0xFF101A27).copy(alpha = 0.82f),
    glassStrong = Color(0xFF17263A).copy(alpha = 0.88f),
    borderStart = Color(0xFF5AD7FF).copy(alpha = 0.42f),
    borderEnd = Color(0xFF3DF2B6).copy(alpha = 0.06f),
    neon = Color(0xFF3DF2B6),
    neon2 = Color(0xFF5AD7FF),
    gold = Color(0xFFFFC857),
    dim = Color(0xFF2A3A4D),
    pattern = Color(0xFF5AD7FF).copy(alpha = 0.055f),
)

private val LightFx = FxColors(
    bgTop = Color(0xFFF1F7FA),
    bgBottom = Color(0xFFDDEBF2),
    glowA = Color(0xFF00BFA5).copy(alpha = 0.16f),
    glowB = Color(0xFF5B6CFF).copy(alpha = 0.12f),
    glowC = Color(0xFFFFC857).copy(alpha = 0.14f),
    glass = Color(0xFFFFFFFF).copy(alpha = 0.70f),
    glassStrong = Color(0xFFFFFFFF).copy(alpha = 0.90f),
    borderStart = Color(0xFF00796B).copy(alpha = 0.38f),
    borderEnd = Color(0xFF5B6CFF).copy(alpha = 0.06f),
    neon = Color(0xFF00897B),
    neon2 = Color(0xFF0288D1),
    gold = Color(0xFFB07A00),
    dim = Color(0xFFC3D2DC),
    pattern = Color(0xFF00796B).copy(alpha = 0.07f),
)

val LocalFx = staticCompositionLocalOf { DarkFx }

object Fx {
    val colors: FxColors
        @Composable
        @ReadOnlyComposable
        get() = LocalFx.current
}

private val Dark = darkColorScheme(
    primary = Color(0xFF3DF2B6),
    onPrimary = Color(0xFF00382A),
    primaryContainer = Color(0xFF0C3B35),
    onPrimaryContainer = Color(0xFFB8FFE8),
    secondary = Color(0xFF5AD7FF),
    onSecondary = Color(0xFF00344A),
    secondaryContainer = Color(0xFF0E3550),
    onSecondaryContainer = Color(0xFFC6EDFF),
    tertiary = Color(0xFFFFC857),
    onTertiary = Color(0xFF3F2E00),
    tertiaryContainer = Color(0xFF54410A),
    onTertiaryContainer = Color(0xFFFFE3A6),
    background = Color(0xFF060A0F),
    onBackground = Color(0xFFE3ECF4),
    surface = Color(0xFF0B121A),
    onSurface = Color(0xFFE3ECF4),
    surfaceVariant = Color(0xFF1D2B3A),
    onSurfaceVariant = Color(0xFF9FB2C4),
    surfaceContainerLowest = Color(0xFF05080C),
    surfaceContainerLow = Color(0xFF0D151E),
    surfaceContainer = Color(0xFF111B28),
    surfaceContainerHigh = Color(0xFF172435),
    surfaceContainerHighest = Color(0xFF1E2E42),
    outline = Color(0xFF4D6277),
    outlineVariant = Color(0xFF263749),
)

private val Light = lightColorScheme(
    primary = Color(0xFF00796B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFBFF5EA),
    onPrimaryContainer = Color(0xFF00201B),
    secondary = Color(0xFF006783),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFC0E8FF),
    onSecondaryContainer = Color(0xFF001F2A),
    tertiary = Color(0xFF7A5600),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDEA0),
    onTertiaryContainer = Color(0xFF261A00),
    background = Color(0xFFF1F7FA),
    onBackground = Color(0xFF0E1A22),
    surface = Color(0xFFF4F9FC),
    onSurface = Color(0xFF0E1A22),
    surfaceVariant = Color(0xFFD6E4EC),
    onSurfaceVariant = Color(0xFF3F5160),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEBF3F8),
    surfaceContainer = Color(0xFFE3EDF3),
    surfaceContainerHigh = Color(0xFFDAE6EE),
    surfaceContainerHighest = Color(0xFFD0DFE8),
    outline = Color(0xFF6B7F8E),
    outlineVariant = Color(0xFFBFD0DB),
)

private val AppTypography = Typography().let { base ->
    base.copy(
        displaySmall = base.displaySmall.copy(fontWeight = FontWeight.Bold),
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.Medium),
    )
}

/** Digits and HUD read-outs use the monospace face for a technical, instrument-panel feel. */
val Mono: FontFamily = FontFamily.Monospace

/** Arabic text uses the system Naskh serif face for a classical, readable look. */
fun arabicTextStyle(scale: Float) = TextStyle(
    fontFamily = FontFamily.Serif,
    fontSize = (23f * scale).sp,
    lineHeight = (23f * scale * 1.95f).sp,
    textDirection = TextDirection.Rtl,
)

@Composable
fun HisnTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    val scheme = if (darkTheme) Dark else Light
    CompositionLocalProvider(LocalFx provides if (darkTheme) DarkFx else LightFx) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography) {
            // Our glass cards are not Material surfaces, so nothing sets a content colour for them
            // and un-coloured text would default to black. Make the theme's text colour the default.
            CompositionLocalProvider(LocalContentColor provides scheme.onBackground, content = content)
        }
    }
}
