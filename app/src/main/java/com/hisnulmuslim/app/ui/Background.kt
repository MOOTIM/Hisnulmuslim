package com.hisnulmuslim.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.hisnulmuslim.app.ui.theme.Fx

private fun Color.clear() = copy(alpha = 0f)

/**
 * Deep-space gradient with three soft glows and a faint eight-pointed-star lattice.
 * Everything is built once per size in drawWithCache, and it sits behind the navigation host,
 * so scrolling and screen changes never redraw it.
 */
@Composable
fun AuroraBackground(modifier: Modifier = Modifier) {
    val fx = Fx.colors
    Box(
        modifier
            .fillMaxSize()
            .drawWithCache {
                val w = size.width
                val h = size.height
                val base = Brush.verticalGradient(listOf(fx.bgTop, fx.bgBottom))
                val glowA = Brush.radialGradient(
                    listOf(fx.glowA, fx.glowA.clear()), center = Offset(w * 0.08f, h * 0.02f), radius = w * 0.95f,
                )
                val glowB = Brush.radialGradient(
                    listOf(fx.glowB, fx.glowB.clear()), center = Offset(w * 0.98f, h * 0.55f), radius = w * 0.85f,
                )
                val glowC = Brush.radialGradient(
                    listOf(fx.glowC, fx.glowC.clear()), center = Offset(w * 0.1f, h * 0.99f), radius = w * 0.8f,
                )
                val lattice = starLattice(w, h, cell = 56.dp.toPx())
                val hairline = Stroke(width = 1.dp.toPx())
                onDrawBehind {
                    drawRect(base)
                    drawRect(glowA)
                    drawRect(glowB)
                    drawRect(glowC)
                    drawPath(lattice, fx.pattern, style = hairline)
                }
            },
    )
}

/** Octagram (two overlapping squares) per cell, with a small diamond between neighbours. */
private fun starLattice(w: Float, h: Float, cell: Float): Path {
    val path = Path()
    val a = cell * 0.26f
    val d = a * 1.4142135f
    val s = cell * 0.07f
    var cy = cell / 2f
    while (cy < h + cell) {
        var cx = cell / 2f
        while (cx < w + cell) {
            path.moveTo(cx - a, cy - a)
            path.lineTo(cx + a, cy - a)
            path.lineTo(cx + a, cy + a)
            path.lineTo(cx - a, cy + a)
            path.close()

            path.moveTo(cx, cy - d)
            path.lineTo(cx + d, cy)
            path.lineTo(cx, cy + d)
            path.lineTo(cx - d, cy)
            path.close()

            val mx = cx + cell / 2f
            val my = cy + cell / 2f
            path.moveTo(mx, my - s)
            path.lineTo(mx + s, my)
            path.lineTo(mx, my + s)
            path.lineTo(mx - s, my)
            path.close()
            cx += cell
        }
        cy += cell
    }
    return path
}

/**
 * Frosted-glass surface: translucent fill plus a thin gradient edge light.
 * (Real blur is skipped on purpose - it's costly on mid-range phones and unsupported before Android 12.)
 */
@Composable
fun Modifier.glass(
    shape: Shape = RoundedCornerShape(24.dp),
    strong: Boolean = false,
    tint: Color? = null,
): Modifier {
    val fx = Fx.colors
    val fill = if (strong) fx.glassStrong else fx.glass
    val edge = remember(tint, fx) {
        Brush.linearGradient(
            listOf(
                tint?.copy(alpha = 0.80f) ?: fx.borderStart,
                tint?.copy(alpha = 0.10f) ?: fx.borderEnd,
            ),
        )
    }
    return this
        .clip(shape)
        .background(fill, shape)
        .border(1.dp, edge, shape)
}

@Composable
fun GlassIconButton(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .size(44.dp)
            .glass(CircleShape, strong = true)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}
