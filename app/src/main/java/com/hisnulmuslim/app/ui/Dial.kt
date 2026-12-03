package com.hisnulmuslim.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hisnulmuslim.app.ui.theme.Fx
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.min

/**
 * Glass orb counter, drawn on a Canvas.
 *
 *  - a soft halo and a mint-to-violet progress ring around the orb (gold when complete)
 *  - a glass orb with a top-left specular highlight and a faint violet underglow
 *  - a springy press, plus an expanding ripple ring on each count
 *  - tap to count; with [enableRotate], dragging clockwise around it also counts
 *
 * Animated values are read only inside draw and graphicsLayer lambdas, so counting redraws
 * the orb and nothing else on screen.
 */
@Composable
fun OrbDial(
    count: Int,
    total: Int,
    subLabel: String,
    doneLabel: String,
    modifier: Modifier = Modifier,
    diameter: Dp = 270.dp,
    enableRotate: Boolean = true,
    onTick: () -> Unit,
) {
    val fx = Fx.colors
    val safeTotal = total.coerceAtLeast(1)
    val done = count >= safeTotal
    val target = (count.toFloat() / safeTotal).coerceIn(0f, 1f)

    val sweep = remember { Animatable(target) }
    val ripple = remember { Animatable(1f) }
    val press = remember { Animatable(1f) }
    val previous = remember { mutableIntStateOf(count) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(target) { sweep.animateTo(target, spring(dampingRatio = 0.75f, stiffness = 380f)) }
    LaunchedEffect(count) {
        val increased = count > previous.intValue
        previous.intValue = count
        if (increased) {
            ripple.snapTo(0f)
            ripple.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        }
    }

    val currentOnTick by rememberUpdatedState(onTick)
    val stepAngle = 360f / safeTotal.coerceIn(8, 40)
    val description = "$count / $safeTotal"

    val tick: () -> Unit = {
        currentOnTick()
        scope.launch {
            press.snapTo(0.93f)
            press.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 600f))
        }
    }

    Box(
        modifier = modifier
            .size(diameter)
            .semantics {
                contentDescription = description
                role = Role.Button
                onClick { tick(); true }
            }
            .pointerInput(Unit) { detectTapGestures(onTap = { tick() }) }
            .then(
                if (enableRotate) {
                    Modifier.pointerInput(stepAngle) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        var last = 0f
                        var acc = 0f
                        detectDragGestures(
                            onDragStart = { o -> last = angleDeg(o.x - cx, o.y - cy); acc = 0f },
                            onDrag = { change, _ ->
                                change.consume()
                                val a = angleDeg(change.position.x - cx, change.position.y - cy)
                                var d = a - last
                                if (d > 180f) d -= 360f
                                if (d < -180f) d += 360f
                                last = a
                                acc = (acc + d).coerceAtLeast(0f) // only clockwise counts
                                while (acc >= stepAngle) {
                                    acc -= stepAngle
                                    tick()
                                }
                            },
                        )
                    }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val c = center
            val r = size.minDimension / 2f
            val p = sweep.value
            val ringR = r * 0.88f
            val ringW = r * 0.075f
            val arcTopLeft = Offset(c.x - ringR, c.y - ringR)
            val arcSize = Size(ringR * 2f, ringR * 2f)
            val ringBrush = if (done) {
                Brush.sweepGradient(listOf(fx.gold, Color(0xFFFFE08A), fx.gold), center = c)
            } else {
                Brush.sweepGradient(listOf(fx.accent, fx.accent2, fx.accent), center = c)
            }

            // halo: stacked wide, faint strokes read as a glow without a blur pass
            if (p > 0.002f) {
                rotate(-90f, pivot = c) {
                    for ((w, a) in listOf(4.2f to 0.10f, 3.0f to 0.14f, 1.9f to 0.20f)) {
                        drawArc(
                            brush = ringBrush, startAngle = 0f, sweepAngle = 360f * p, useCenter = false,
                            topLeft = arcTopLeft, size = arcSize, alpha = a,
                            style = Stroke(ringW * w, cap = StrokeCap.Round),
                        )
                    }
                }
            }

            // track + progress
            drawCircle(fx.track, radius = ringR, center = c, style = Stroke(ringW))
            if (p > 0.002f) {
                rotate(-90f, pivot = c) {
                    drawArc(
                        brush = ringBrush, startAngle = 0f, sweepAngle = 360f * p, useCenter = false,
                        topLeft = arcTopLeft, size = arcSize,
                        style = Stroke(ringW, cap = StrokeCap.Round),
                    )
                }
            }

            // underglow
            val orbR = r * 0.72f
            drawCircle(
                brush = Brush.radialGradient(
                    0f to fx.accent2.copy(alpha = if (fx.isDark) 0.30f else 0.18f),
                    1f to Color.Transparent,
                    center = Offset(c.x, c.y + orbR * 0.55f),
                    radius = orbR * 1.25f,
                ),
                radius = orbR * 1.12f,
                center = Offset(c.x, c.y + orbR * 0.12f),
            )

            // glass body
            val glassTop = Color.White.copy(alpha = if (fx.isDark) 0.22f else 0.98f)
            val glassMid = Color.White.copy(alpha = if (fx.isDark) 0.09f else 0.62f)
            val glassEnd = Color.White.copy(alpha = if (fx.isDark) 0.05f else 0.36f)
            drawCircle(
                brush = Brush.radialGradient(
                    0f to glassTop,
                    0.38f to glassMid,
                    1f to glassEnd,
                    center = Offset(c.x - orbR * 0.36f, c.y - orbR * 0.52f),
                    radius = orbR * 1.7f,
                ),
                radius = orbR,
                center = c,
            )
            drawCircle(
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = if (fx.isDark) 0.45f else 0.95f), Color.White.copy(alpha = 0.15f)),
                    startY = c.y - orbR,
                    endY = c.y + orbR,
                ),
                radius = orbR,
                center = c,
                style = Stroke(1.5.dp.toPx()),
            )

            // specular highlight
            drawOval(
                brush = Brush.radialGradient(
                    listOf(Color.White.copy(alpha = if (fx.isDark) 0.35f else 0.9f), Color.Transparent),
                    center = Offset(c.x - orbR * 0.38f, c.y - orbR * 0.56f),
                    radius = orbR * 0.42f,
                ),
                topLeft = Offset(c.x - orbR * 0.75f, c.y - orbR * 0.86f),
                size = Size(orbR * 0.75f, orbR * 0.48f),
            )

            // ripple
            val rp = ripple.value
            if (rp < 0.995f) {
                drawCircle(
                    color = (if (done) fx.gold else fx.accent).copy(alpha = (1f - rp) * 0.5f),
                    radius = orbR + (ringR - orbR) * rp * 1.2f,
                    center = c,
                    style = Stroke(ringW * 0.5f),
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer {
                scaleX = press.value
                scaleY = press.value
            },
        ) {
            val big = min(diameter.value * 0.27f, 84f)
            if (done) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = fx.gold, modifier = Modifier.size((big * 0.95f).dp))
                Text(doneLabel, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = fx.muted)
            } else {
                Text("$count", fontSize = big.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-2).sp, color = fx.ink)
                Text(subLabel, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = fx.muted)
            }
        }
    }
}

/** Angle of a point relative to the dial centre, in degrees. Clockwise on screen is increasing. */
private fun angleDeg(dx: Float, dy: Float): Float =
    Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
