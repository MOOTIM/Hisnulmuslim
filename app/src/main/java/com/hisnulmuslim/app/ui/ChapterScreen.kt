package com.hisnulmuslim.app.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hisnulmuslim.app.data.Dhikr
import com.hisnulmuslim.app.data.Load
import com.hisnulmuslim.app.ui.theme.Fx
import com.hisnulmuslim.app.ui.theme.arabicTextStyle

@Composable
fun ChapterScreen(vm: AppViewModel, chapterId: Int, onBack: () -> Unit, onOpenDhikr: (index: Int) -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val chapters by vm.chapters.collectAsStateWithLifecycle()
    val content by vm.chapter.collectAsStateWithLifecycle()
    val counts by vm.counts.collectAsStateWithLifecycle()
    val audio by vm.audio.state.collectAsStateWithLifecycle()
    val labels = remember(settings.language) { Labels(settings.language) }
    val fx = Fx.colors

    LaunchedEffect(chapterId, settings.language) { vm.openChapter(chapterId) }
    DisposableEffect(Unit) { onDispose { vm.audio.stop() } }

    val meta = (chapters as? Load.Ready)?.data?.firstOrNull { it.id == chapterId }
    val ready = (content as? Load.Ready)?.data?.takeIf { it.chapterId == chapterId }
    val title = ready?.title?.takeIf { it.isNotBlank() } ?: meta?.title.orEmpty()
    val isFavorite = chapterId in settings.favorites

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            // top bar: glass controls, title on the gradient
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GlassIconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, labels.back, tint = fx.ink) }
                Column(Modifier.weight(1f)) {
                    Text(
                        "${labels.chapters.uppercase()} · $chapterId",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = fx.accent,
                        letterSpacing = labels.tracking,
                    )
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                meta?.audioUrl?.takeIf { it.isNotBlank() }?.let { url ->
                    AudioButton(if (audio.url == url) audio else IdleAudio, url, labels) { vm.audio.toggle(url) }
                }
                GlassIconButton(onClick = { vm.toggleFavorite(chapterId) }) {
                    Icon(
                        if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = labels.favorite,
                        tint = if (isFavorite) Color(0xFFE0457B) else fx.ink,
                    )
                }
            }

            val state = content
            when {
                ready != null -> {
                    val items = ready.items
                    val flags = items.map { (counts[it.id] ?: 0) >= it.repeat }
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 120.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        item(key = "progress", contentType = "progress") {
                            ProgressCard(flags, labels) { vm.resetCounts() }
                        }
                        itemsIndexed(items, key = { _, d -> d.id }, contentType = { _, _ -> "dhikr" }) { index, dhikr ->
                            DhikrRow(
                                dhikr = dhikr,
                                count = counts[dhikr.id] ?: 0,
                                labels = labels,
                                arabicScale = settings.arabicScale,
                            ) { onOpenDhikr(index) }
                        }
                        if (items.isNotEmpty() && flags.all { it }) {
                            item(key = "done", contentType = "done") { CompletionCard(labels) }
                        }
                    }
                }
                state is Load.Failed -> ErrorState(labels) { vm.openChapter(chapterId, force = true) }
                else -> LoadingState()
            }
        }

        // primary action, in thumb reach
        val items = ready?.items.orEmpty()
        if (items.isNotEmpty()) {
            val next = items.indexOfFirst { (counts[it.id] ?: 0) < it.repeat }
            if (next >= 0) {
                GradientButton(
                    onClick = { onOpenDhikr(next) },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                        .fillMaxWidth(),
                ) {
                    Text(
                        if (next == 0) labels.begin else labels.continueFrom(next + 1),
                        color = fx.onAccent,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = fx.onAccent, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun ProgressCard(flags: List<Boolean>, labels: Labels, onReset: () -> Unit) {
    val fx = Fx.colors
    val done = flags.count { it }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .card(RoundedCornerShape(26.dp))
            .padding(start = 18.dp, end = 10.dp, top = 10.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(labels.progress(done, flags.size), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (done > 0) {
                TextButton(onClick = onReset) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp), tint = fx.accent)
                    Spacer(Modifier.width(6.dp))
                    Text(labels.reset, color = fx.accent)
                }
            }
        }
        SegmentedBar(flags, Modifier.padding(end = 8.dp))
    }
}

@Composable
private fun DhikrRow(dhikr: Dhikr, count: Int, labels: Labels, arabicScale: Float, onClick: () -> Unit) {
    val fx = Fx.colors
    val sub = when {
        dhikr.instruction.isNotBlank() && dhikr.instruction != dhikr.arabic -> dhikr.instruction
        dhikr.translation.isNotBlank() && dhikr.translation != dhikr.arabic -> dhikr.translation
        else -> ""
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .card(RoundedCornerShape(24.dp), elevated = false)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        MiniRing(count, dhikr.repeat)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (dhikr.arabic.isNotBlank()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        dhikr.arabic,
                        style = arabicTextStyle(arabicScale * 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (dhikr.repeat > 1) {
                    Text(labels.times(dhikr.repeat), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = fx.accent2)
                }
                if (sub.isNotBlank()) {
                    Text(sub, style = MaterialTheme.typography.bodySmall, color = fx.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun CompletionCard(labels: Labels) {
    val fx = Fx.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .card(RoundedCornerShape(24.dp))
            .padding(20.dp),
    ) {
        Icon(Icons.Rounded.Verified, contentDescription = null, tint = fx.gold, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(12.dp))
        Text(labels.allDone, style = MaterialTheme.typography.titleMedium)
    }
}

internal fun shareTextFor(dhikr: Dhikr, chapterTitle: String): String = buildString {
    if (dhikr.arabic.isNotBlank()) appendLine(dhikr.arabic)
    if (dhikr.translation.isNotBlank() && dhikr.translation != dhikr.arabic) {
        appendLine()
        appendLine(dhikr.translation)
    }
    appendLine()
    append("— Hisnul Muslim")
    if (chapterTitle.isNotBlank()) append(" · $chapterTitle")
}.trim()

internal fun shareText(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(send, null))
}
