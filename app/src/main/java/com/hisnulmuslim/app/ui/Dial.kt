package com.hisnulmuslim.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hisnulmuslim.app.ui.theme.Fx
import com.hisnulmuslim.app.ui.theme.Mono
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Custom rotary counting dial, drawn entirely on a Canvas.
 *
 *  - an outer ring of tick marks that light up one by one (every 3rd/5th/10th is a long tick)
 *  - a glowing sweep arc with a bright knob riding its tip
 *  - a glass centre showing the count, which turns into a gold check when complete
 *  - an expanding pulse ring and a small "press" scale on every count
 *  - tap anywhere on the dial to count; with [enableRotate] you can also spin it clockwise
 *
 * The animated values (sweep, pulse) are only ever read inside draw / graphicsLayer lambdas, so
 * counting redraws the dial and nothing else. It never recomposes the surrounding list.
 */
@Composable
fun DialCounter(
    count: Int,
    total: Int,
    modifier: Modifier = Modifier,
    diameter: Dp = 92.dp,
    large: Boolean = false,
    enableRotate: Boolean = false,
    onTick: () -> Unit,
) {
    val fx = Fx.colors
    val cs = MaterialTheme.colorScheme
    val safeTotal = total.coerceAtLeast(1)
    val done = count >= safeTotal
    val target = (count.toFloat() / safeTotal).coerceIn(0f, 1f)

    val sweep = remember { Animatable(target) }
    val pulse = remember { Animatable(1f) } // 1 = at rest; 0 -> 1 plays the pulse
    val previous = remember { mutableIntStateOf(count) }

    LaunchedEffect(target) {
        sweep.animateTo(target, spring(dampingRatio = 0.72f, stiffness = 420f))
    }
    LaunchedEffect(count) {
        val increased = count > previous.intValue
        previous.intValue = count
        if (increased) {
            pulse.snapTo(0f)
            pulse.animateTo(1f, tween(durationMillis = 460, easing = FastOutSlowInEasing))
        }
    }

    val ticks = remember(safeTotal) {
        when {
            safeTotal <= 12 -> 12
            safeTotal <= 60 -> safeTotal
            else -> 60
        }
    }
    val majorEvery = remember(ticks) {
        when {
            ticks >= 40 -> 10
            ticks >= 20 -> 5
            else -> 3
        }
    }
    val dirs = remember(ticks) {
        FloatArray(ticks * 2).also { arr ->
            for (i in 0 until ticks) {
                val a = Math.toRadians(-90.0 + 360.0 * i / ticks)
                arr[i * 2] = cos(a).toFloat()
                arr[i * 2 + 1] = sin(a).toFloat()
            }
        }
    }

    // Degrees of rotation per count when spinning the dial by hand.
    val stepAngle = 360f / safeTotal.coerceIn(8, 40)
    val currentOnTick by rememberUpdatedState(onTick)
    val description = "$count / $safeTotal"

    Box(
        modifier = modifier
            .size(diameter)
            .graphicsLayer {
                val s = 1f + 0.06f * (1f - pulse.value)
                scaleX = s
                scaleY = s
            }
            .semantics { contentDescription = description }
            .clip(CircleShape)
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
                                acc += d
                                if (acc < 0f) acc = 0f // only clockwise turns count
                                while (acc >= stepAngle) {
                                    acc -= stepAngle
                                    currentOnTick()
                                }
                            },
                        )
                    }
                } else {
                    Modifier
                },
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
            ) { currentOnTick() },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val c = center
            val r = size.minDimension / 2f
            val p = sweep.value

            // --- completed halo ---
            if (done) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(fx.gold.copy(alpha = 0.22f), fx.gold.copy(alpha = 0f)),
                        center = c,
                        radius = r,
                    ),
                    radius = r,
                    center = c,
                )
            }

            // --- tick ring ---
            val lit = (p * ticks + 0.001f).toInt().coerceAtMost(ticks)
            val outer = r * 0.99f
            val minor = r * 0.07f
            val major = r * 0.12f
            val tickWidth = max(1.2f, r * 0.02f)
            for (i in 0 until ticks) {
                val dx = dirs[i * 2]
                val dy = dirs[i * 2 + 1]
                val len = if (i % majorEvery == 0) major else minor
                val color = when {
                    i >= lit -> fx.dim
                    done -> fx.gold
                    else -> lerp(fx.neon2, fx.neon, i / ticks.toFloat())
                }
                drawLine(
                    color = color,
                    start = Offset(c.x + dx * (outer - len), c.y + dy * (outer - len)),
                    end = Offset(c.x + dx * outer, c.y + dy * outer),
                    strokeWidth = tickWidth,
                    cap = StrokeCap.Round,
                )
            }

            // --- sweep arc ---
            val arcR = r * 0.74f
            val sw = r * 0.10f
            drawCircle(color = fx.dim.copy(alpha = 0.55f), radius = arcR, center = c, style = Stroke(width = sw))
            if (p > 0.002f) {
                val angle = 360f * p
                val topLeft = Offset(c.x - arcR, c.y - arcR)
                val arcSize = Size(arcR * 2f, arcR * 2f)
                val brush = Brush.sweepGradient(listOf(fx.neon2, fx.neon, fx.gold), center = c)
                rotate(degrees = -90f, pivot = c) {
                    drawArc(
                        brush = brush,
                        startAngle = 0f,
                        sweepAngle = angle,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        alpha = 0.25f,
                        style = Stroke(width = sw * 2.4f, cap = StrokeCap.Round),
                    )
                    drawArc(
                        brush = brush,
                        startAngle = 0f,
                        sweepAngle = angle,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = sw, cap = StrokeCap.Round),
                    )
                }
                // knob riding the tip of the arc
                val rad = Math.toRadians((-90f + angle).toDouble())
                val knob = Offset(c.x + (arcR * cos(rad)).toFloat(), c.y + (arcR * sin(rad)).toFloat())
                drawCircle(color = fx.neon.copy(alpha = 0.35f), radius = sw * 1.5f, center = knob)
                drawCircle(color = Color.White, radius = sw * 0.62f, center = knob)
            }

            // --- glass centre ---
            val discR = r * 0.62f
            drawCircle(
                brush = Brush.radialGradient(listOf(fx.glassStrong, fx.glass), center = c, radius = discR),
                radius = discR,
                center = c,
            )
            drawCircle(
                color = (if (done) fx.gold else fx.neon).copy(alpha = 0.35f),
                radius = discR,
                center = c,
                style = Stroke(width = 1.dp.toPx()),
            )

            // --- pulse ring ---
            val pu = pulse.value
            if (pu < 0.995f) {
                drawCircle(
                    color = (if (done) fx.gold else fx.neon).copy(alpha = (1f - pu) * 0.55f),
                    radius = r * (0.62f + 0.36f * pu),
                    center = c,
                    style = Stroke(width = max(1.5f, sw * 0.45f)),
                )
            }
        }

        if (done) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = null,
                tint = fx.gold,
                modifier = Modifier.size(diameter * 0.30f),
            )
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "$count",
                    fontFamily = Mono,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (large) 60.sp else 22.sp,
                    color = cs.onSurface,
                )
                Text(
                    "/ $safeTotal",
                    fontFamily = Mono,
                    fontSize = if (large) 16.sp else 10.sp,
                    color = cs.onSurfaceVariant,
                )
            }
        }
    }
}

/** Angle of a point relative to the dial centre, in degrees. Clockwise on screen is increasing. */
private fun angleDeg(dx: Float, dy: Float): Float =
    Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
