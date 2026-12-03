package com.hisnulmuslim.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hisnulmuslim.app.ui.theme.Fx

private fun Color.clear() = copy(alpha = 0f)

/**
 * Living mesh gradient: three large soft colour fields over a pale base.
 * Built once per size in drawWithCache and placed behind the navigation host,
 * so scrolling and screen changes never redraw it.
 */
@Composable
fun MeshBackground(modifier: Modifier = Modifier) {
    val fx = Fx.colors
    Box(
        modifier
            .fillMaxSize()
            .drawWithCache {
                val w = size.width
                val h = size.height
                val strength = if (fx.isDark) 0.55f else 1f
                fun glow(c: Color, x: Float, y: Float, r: Float) = Brush.radialGradient(
                    listOf(c.copy(alpha = strength), c.copy(alpha = strength * 0.35f), c.clear()),
                    center = Offset(w * x, h * y),
                    radius = w * r,
                )
                val mint = glow(fx.glowMint, 0.12f, 0.08f, 0.95f)
                val violet = glow(fx.glowViolet, 0.98f, 0.32f, 0.85f)
                val amber = glow(fx.glowAmber, 0.25f, 0.98f, 0.95f)
                onDrawBehind {
                    drawRect(fx.base)
                    drawRect(mint)
                    drawRect(violet)
                    drawRect(amber)
                }
            },
    )
}

/** Solid reading surface. All Arabic and translation text lives on one of these. */
@Composable
fun Modifier.card(shape: Shape = RoundedCornerShape(30.dp), elevated: Boolean = true): Modifier {
    val fx = Fx.colors
    return this
        .then(
            if (elevated) {
                Modifier.shadow(
                    elevation = 18.dp,
                    shape = shape,
                    ambientColor = fx.shadow.copy(alpha = 0.10f),
                    spotColor = fx.shadow.copy(alpha = 0.16f),
                )
            } else {
                Modifier
            },
        )
        .clip(shape)
        .background(fx.card, shape)
}

/**
 * Liquid-glass control surface: translucent fill, a bright rim that fades downward and a
 * top highlight. Used for floating controls only. No real-time blur on purpose: behind these
 * controls there is mostly a smooth gradient, and skipping blur keeps scrolling fast on any phone.
 */
@Composable
fun Modifier.liquidGlass(shape: Shape = CircleShape, elevated: Boolean = true): Modifier {
    val fx = Fx.colors
    val rim = Brush.verticalGradient(listOf(fx.glassEdge, fx.glassEdge.copy(alpha = fx.glassEdge.alpha * 0.35f)))
    val sheen = Brush.verticalGradient(
        0f to fx.glassHighlight.copy(alpha = if (fx.isDark) 0.10f else 0.45f),
        0.5f to fx.glassHighlight.copy(alpha = 0f),
    )
    return this
        .then(
            if (elevated) {
                Modifier.shadow(
                    elevation = 14.dp,
                    shape = shape,
                    ambientColor = fx.shadow.copy(alpha = 0.10f),
                    spotColor = fx.shadow.copy(alpha = 0.18f),
                )
            } else {
                Modifier
            },
        )
        .clip(shape)
        .background(fx.glassFill, shape)
        .background(sheen, shape)
        .border(1.dp, rim, shape)
}

@Composable
fun GlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier
            .size(size)
            .liquidGlass(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** The one strong call to action per screen: a mint-to-violet pill. */
@Composable
fun GradientButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 58.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val fx = Fx.colors
    val shape = RoundedCornerShape(50)
    Row(
        modifier
            .height(height)
            .shadow(16.dp, shape, ambientColor = fx.accent2.copy(alpha = 0.3f), spotColor = fx.accent2.copy(alpha = 0.4f))
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(fx.accent, fx.accent2)))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        content = content,
    )
}
