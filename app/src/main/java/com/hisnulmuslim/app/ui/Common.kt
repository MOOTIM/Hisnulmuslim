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
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hisnulmuslim.app.data.AudioController
import com.hisnulmuslim.app.ui.theme.Fx

/** Shared "nothing is playing" value, so only the row that is playing recomposes on audio changes. */
val IdleAudio = AudioController.State()

@Composable
fun LoadingState(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = Fx.colors.neon)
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
        FilledTonalButton(onClick = onRetry) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(labels.retry, modifier = Modifier.padding(start = 8.dp))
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
        modifier = modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = Fx.colors.neon, modifier = Modifier.size(48.dp))
        if (title != null) Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        action()
    }
}

/** Play / pause button that reflects the shared audio player's state for one url. */
@Composable
fun AudioButton(
    state: AudioController.State,
    url: String,
    labels: Labels,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val mine = state.url == url
    IconButton(onClick = onClick, modifier = modifier) {
        when {
            mine && state.loading -> CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = Fx.colors.neon,
            )
            mine && state.error -> Icon(Icons.Rounded.ErrorOutline, labels.audioError, tint = MaterialTheme.colorScheme.error)
            mine && state.playing -> Icon(Icons.Rounded.Pause, labels.pause, tint = Fx.colors.neon)
            else -> Icon(Icons.Rounded.PlayArrow, labels.play)
        }
    }
}

/** One slim segment per dhikr in a chapter; a segment lights up when that dhikr is complete. */
@Composable
fun SegmentedBar(flags: List<Boolean>, modifier: Modifier = Modifier, barHeight: Dp = 8.dp) {
    val fx = Fx.colors
    Canvas(modifier.fillMaxWidth().height(barHeight)) {
        val n = flags.size
        if (n == 0) return@Canvas
        val h = size.height
        val gap = (if (n > 40) 1.5.dp else 3.dp).toPx()
        val segment = (size.width - gap * (n - 1)) / n
        if (segment <= 0f) return@Canvas
        for (i in 0 until n) {
            drawRoundRect(
                color = if (flags[i]) fx.neon else fx.dim,
                topLeft = Offset(i * (segment + gap), 0f),
                size = Size(segment, h),
                cornerRadius = CornerRadius(h / 2f),
            )
        }
    }
}
