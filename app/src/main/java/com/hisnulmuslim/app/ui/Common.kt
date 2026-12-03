package com.hisnulmuslim.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hisnulmuslim.app.data.AudioController
import com.hisnulmuslim.app.ui.theme.Fx

/** Shared "nothing is playing" value, so only the row that is playing recomposes on audio changes. */
val IdleAudio = AudioController.State()

@Composable
fun LoadingState(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = Fx.colors.accent)
    }
}

@Composable
fun ErrorState(labels: Labels, modifier: Modifier = Modifier, onRetry: () -> Unit) {
    MessageState(
        icon = Icons.Rounded.CloudOff,
        title = labels.errorTitle,
        body = labels.errorBody,
        modifier = modifier,
    ) {
        GradientButton(onClick = onRetry, height = 48.dp) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Fx.colors.onAccent, modifier = Modifier.size(18.dp))
            Text(labels.retry, color = Fx.colors.onAccent, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
        }
    }
}

@Composable
fun MessageState(
    icon: ImageVector,
    title: String?,
    body: String,
    modifier: Modifier = Modifier,
    action: @Composable () -> Unit = {},
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = Fx.colors.accent, modifier = Modifier.size(44.dp))
        if (title != null) Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = Fx.colors.muted, textAlign = TextAlign.Center)
        action()
    }
}

/** Glass play / pause button that reflects the shared audio player's state for one url. */
@Composable
fun AudioButton(
    state: AudioController.State,
    url: String,
    labels: Labels,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val fx = Fx.colors
    val mine = state.url == url
    GlassIconButton(onClick = onClick, modifier = modifier) {
        when {
            mine && state.loading -> CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = fx.accent)
            mine && state.error -> Icon(Icons.Rounded.ErrorOutline, labels.audioError, tint = MaterialTheme.colorScheme.error)
            mine && state.playing -> Icon(Icons.Rounded.Pause, labels.pause, tint = fx.accent)
            else -> Icon(Icons.Rounded.PlayArrow, labels.play, tint = fx.ink)
        }
    }
}

/** One slim segment per dhikr in a chapter; a segment fills when that dhikr is complete. */
@Composable
fun SegmentedBar(flags: List<Boolean>, modifier: Modifier = Modifier, barHeight: Dp = 6.dp) {
    val fx = Fx.colors
    Canvas(modifier.fillMaxWidth().height(barHeight)) {
        val n = flags.size
        if (n == 0) return@Canvas
        val h = size.height
        val gap = (if (n > 40) 1.5.dp else 3.dp).toPx()
        val segment = (size.width - gap * (n - 1)) / n
        if (segment <= 0f) return@Canvas
        val fill = Brush.horizontalGradient(listOf(fx.accent, fx.accent2), startX = 0f, endX = size.width)
        for (i in 0 until n) {
            val topLeft = Offset(i * (segment + gap), 0f)
            if (flags[i]) {
                drawRoundRect(brush = fill, topLeft = topLeft, size = Size(segment, h), cornerRadius = CornerRadius(h / 2f))
            } else {
                drawRoundRect(color = fx.cardLine, topLeft = topLeft, size = Size(segment, h), cornerRadius = CornerRadius(h / 2f))
            }
        }
    }
}

/** Small read-only progress ring for list rows. */
@Composable
fun MiniRing(count: Int, total: Int, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    val fx = Fx.colors
    val safe = total.coerceAtLeast(1)
    val done = count >= safe
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 4.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(fx.cardLine, 0f, 360f, false, topLeft = Offset(inset, inset), size = arcSize, style = Stroke(stroke))
            val p = (count.toFloat() / safe).coerceIn(0f, 1f)
            if (p > 0f) {
                drawArc(
                    brush = if (done) Brush.linearGradient(listOf(fx.gold, fx.gold)) else Brush.sweepGradient(listOf(fx.accent, fx.accent2, fx.accent)),
                    startAngle = -90f,
                    sweepAngle = 360f * p,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
        }
        if (done) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = fx.gold, modifier = Modifier.size(size * 0.45f))
        } else {
            Text(
                if (safe > 1) "$count/$safe" else "$count",
                fontSize = if (safe >= 100) 9.sp else 11.sp,
                fontWeight = FontWeight.Bold,
                color = fx.muted,
            )
        }
    }
}
