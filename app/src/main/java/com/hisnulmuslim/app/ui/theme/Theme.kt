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

/**
 * "Liquid" design tokens. Two kinds of surface:
 *  - card:  solid and near-opaque. Every piece of reading text sits on one of these.
 *  - glass: translucent with a bright edge and top highlight. Only for floating controls
 *           (back, play, nav bar), never behind text.
 */
@Immutable
data class FxColors(
    val isDark: Boolean,
    val base: Color,
    val glowMint: Color,
    val glowViolet: Color,
    val glowAmber: Color,
    val card: Color,
    val cardLine: Color,
    val glassFill: Color,
    val glassEdge: Color,
    val glassHighlight: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color,
    val accent2: Color,
    val onAccent: Color,
    val gold: Color,
    val track: Color,
    val shadow: Color,
)

private val LightFx = FxColors(
    isDark = false,
    base = Color(0xFFDCEBEA),
    glowMint = Color(0xFF7EF0C9),
    glowViolet = Color(0xFF9C8BFF),
    glowAmber = Color(0xFFFFC97A),
    card = Color(0xFFFFFFFF).copy(alpha = 0.92f),
    cardLine = Color(0xFFE3ECEA),
    glassFill = Color(0xFFFFFFFF).copy(alpha = 0.55f),
    glassEdge = Color(0xFFFFFFFF).copy(alpha = 0.85f),
    glassHighlight = Color(0xFFFFFFFF),
    ink = Color(0xFF0E1A18),
    muted = Color(0xFF4A5654),
    accent = Color(0xFF0B8A73),
    accent2 = Color(0xFF5B4BE0),
    onAccent = Color(0xFFFFFFFF),
    gold = Color(0xFFD9961F),
    track = Color(0xFFFFFFFF).copy(alpha = 0.6f),
    shadow = Color(0xFF0E1A18),
)

private val DarkFx = FxColors(
    isDark = true,
    base = Color(0xFF0B1220),
    glowMint = Color(0xFF1C8F74),
    glowViolet = Color(0xFF4B3FB8),
    glowAmber = Color(0xFF8A5A12),
    card = Color(0xFF141C2A).copy(alpha = 0.94f),
    cardLine = Color(0xFF243044),
    glassFill = Color(0xFFFFFFFF).copy(alpha = 0.10f),
    glassEdge = Color(0xFFFFFFFF).copy(alpha = 0.22f),
    glassHighlight = Color(0xFFFFFFFF).copy(alpha = 0.35f),
    ink = Color(0xFFEAF0F2),
    muted = Color(0xFFA3B0BC),
    accent = Color(0xFF5EE3C1),
    accent2 = Color(0xFFA99CFF),
    onAccent = Color(0xFF04231C),
    gold = Color(0xFFF2C05A),
    track = Color(0xFFFFFFFF).copy(alpha = 0.14f),
    shadow = Color(0xFF000000),
)

val LocalFx = staticCompositionLocalOf { LightFx }

object Fx {
    val colors: FxColors
        @Composable
        @ReadOnlyComposable
        get() = LocalFx.current
}

private val Light = lightColorScheme(
    primary = Color(0xFF0B8A73),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCFF5E7),
    onPrimaryContainer = Color(0xFF002019),
    secondary = Color(0xFF5B4BE0),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2DDFF),
    onSecondaryContainer = Color(0xFF16006B),
    tertiary = Color(0xFF8A5A00),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE3B3),
    onTertiaryContainer = Color(0xFF2C1A00),
    background = Color(0xFFDCEBEA),
    onBackground = Color(0xFF0E1A18),
    surface = Color(0xFFF7FBFA),
    onSurface = Color(0xFF0E1A18),
    surfaceVariant = Color(0xFFDDE7E5),
    onSurfaceVariant = Color(0xFF4A5654),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF2F7F6),
    surfaceContainer = Color(0xFFECF3F1),
    surfaceContainerHigh = Color(0xFFE5EDEB),
    surfaceContainerHighest = Color(0xFFDEE8E5),
    outline = Color(0xFF74817F),
    outlineVariant = Color(0xFFC8D4D1),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF5EE3C1),
    onPrimary = Color(0xFF04231C),
    primaryContainer = Color(0xFF0E4A3E),
    onPrimaryContainer = Color(0xFFBDF8E6),
    secondary = Color(0xFFA99CFF),
    onSecondary = Color(0xFF1E1170),
    secondaryContainer = Color(0xFF332A80),
    onSecondaryContainer = Color(0xFFE3DEFF),
    tertiary = Color(0xFFF2C05A),
    onTertiary = Color(0xFF3F2C00),
    tertiaryContainer = Color(0xFF5A4100),
    onTertiaryContainer = Color(0xFFFFE3B3),
    background = Color(0xFF0B1220),
    onBackground = Color(0xFFEAF0F2),
    surface = Color(0xFF111927),
    onSurface = Color(0xFFEAF0F2),
    surfaceVariant = Color(0xFF243044),
    onSurfaceVariant = Color(0xFFA3B0BC),
    surfaceContainerLowest = Color(0xFF070C16),
    surfaceContainerLow = Color(0xFF111927),
    surfaceContainer = Color(0xFF151E2D),
    surfaceContainerHigh = Color(0xFF1B2536),
    surfaceContainerHighest = Color(0xFF222D40),
    outline = Color(0xFF6B788A),
    outlineVariant = Color(0xFF2C3850),
)

private val AppTypography = Typography().let { base ->
    base.copy(
        displaySmall = base.displaySmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp),
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

/** Arabic text uses the system Naskh serif face for a classical, readable look. */
fun arabicTextStyle(scale: Float) = TextStyle(
    fontFamily = FontFamily.Serif,
    fontSize = (24f * scale).sp,
    lineHeight = (24f * scale * 1.9f).sp,
    textDirection = TextDirection.Rtl,
)

@Composable
fun HisnTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    val scheme = if (darkTheme) Dark else Light
    val fx = if (darkTheme) DarkFx else LightFx
    CompositionLocalProvider(LocalFx provides fx) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography) {
            // Our cards are not Material surfaces, so set the default text colour explicitly.
            CompositionLocalProvider(LocalContentColor provides fx.ink, content = content)
        }
    }
}
