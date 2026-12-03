package com.hisnulmuslim.app.ui

import android.content.Context
import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hisnulmuslim.app.data.AudioController
import com.hisnulmuslim.app.data.Dhikr
import com.hisnulmuslim.app.data.Load
import com.hisnulmuslim.app.ui.theme.arabicTextStyle
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChapterScreen(vm: AppViewModel, chapterId: Int, onBack: () -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val chapters by vm.chapters.collectAsStateWithLifecycle()
    val content by vm.chapter.collectAsStateWithLifecycle()
    val counts by vm.counts.collectAsStateWithLifecycle()
    val audio by vm.audio.state.collectAsStateWithLifecycle()
    val labels = remember(settings.language) { Labels(settings.language) }

    LaunchedEffect(chapterId, settings.language) { vm.openChapter(chapterId) }
    DisposableEffect(Unit) { onDispose { vm.audio.stop() } }

    val meta = (chapters as? Load.Ready)?.data?.firstOrNull { it.id == chapterId }
    val ready = (content as? Load.Ready)?.data?.takeIf { it.chapterId == chapterId }
    val title = ready?.title?.takeIf { it.isNotBlank() } ?: meta?.title.orEmpty()
    val isFavorite = chapterId in settings.favorites

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, labels.back) }
                },
                actions = {
                    meta?.audioUrl?.takeIf { it.isNotBlank() }?.let { url ->
                        AudioButton(audio, url, labels) { vm.audio.toggle(url) }
                    }
                    IconButton(onClick = { vm.toggleFavorite(chapterId) }) {
                        Icon(
                            if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = labels.favorite,
                            tint = if (isFavorite) MaterialTheme.colorScheme.tertiary else LocalContentColor.current,
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        },
    ) { padding ->
        val state = content
        when {
            ready != null -> {
                val items = ready.items
                val done = items.count { (counts[it.id] ?: 0) >= it.repeat }
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize().padding(padding),
                ) {
                    item(key = "progress") {
                        ProgressHeader(done, items.size, labels) { vm.resetCounts() }
                    }
                    itemsIndexed(items, key = { _, d -> d.id }) { index, dhikr ->
                        DhikrCard(
                            number = index + 1,
                            dhikr = dhikr,
                            count = counts[dhikr.id] ?: 0,
                            arabicScale = settings.arabicScale,
                            showTranslation = settings.showTranslation,
                            audio = audio,
                            labels = labels,
                            onCount = {
                                when (vm.count(dhikr)) {
                                    CountResult.STEP -> haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    CountResult.COMPLETED -> haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    CountResult.NONE -> Unit
                                }
                            },
                            onPlay = { vm.audio.toggle(dhikr.audioUrl) },
                            onCopy = {
                                clipboard.setText(AnnotatedString(shareTextFor(dhikr, title)))
                                scope.launch { snackbar.showSnackbar(labels.copied) }
                            },
                            onShare = { shareText(context, shareTextFor(dhikr, title)) },
                        )
                    }
                    if (items.isNotEmpty() && done == items.size) {
                        item(key = "done") { CompletionCard(labels) }
                    }
                }
            }
            state is Load.Failed -> ErrorState(labels, Modifier.padding(padding)) { vm.openChapter(chapterId, force = true) }
            else -> LoadingState(Modifier.padding(padding))
        }
    }
}

@Composable
private fun ProgressHeader(done: Int, total: Int, labels: Labels, onReset: () -> Unit) {
    val progress by animateFloatAsState(if (total == 0) 0f else done.toFloat() / total, label = "progress")
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(40.dp)) {
                Text(labels.progress(done, total), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                if (done > 0) {
                    TextButton(onClick = onReset) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(labels.reset)
                    }
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                strokeCap = StrokeCap.Round,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.fillMaxWidth().padding(end = 8.dp).height(8.dp),
            )
            Text(
                labels.tapHint,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

@Composable
private fun DhikrCard(
    number: Int,
    dhikr: Dhikr,
    count: Int,
    arabicScale: Float,
    showTranslation: Boolean,
    audio: AudioController.State,
    labels: Labels,
    onCount: () -> Unit,
    onPlay: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val done = count >= dhikr.repeat
    val container by animateColorAsState(
        if (done) cs.primaryContainer.copy(alpha = 0.55f) else cs.surfaceContainerLow,
        label = "card",
    )

    Card(
        onClick = onCount,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = container),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(30.dp).clip(CircleShape).background(cs.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("$number", style = MaterialTheme.typography.labelMedium, color = cs.onSecondaryContainer, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.weight(1f))
                if (dhikr.repeat > 1) {
                    Surface(shape = CircleShape, color = cs.tertiaryContainer) {
                        Text(
                            labels.times(dhikr.repeat),
                            style = MaterialTheme.typography.labelLarge,
                            color = cs.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            if (dhikr.arabic.isNotBlank()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        dhikr.arabic,
                        style = arabicTextStyle(arabicScale),
                        color = cs.onSurface,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (dhikr.instruction.isNotBlank() && dhikr.instruction != dhikr.translation && dhikr.instruction != dhikr.arabic) {
                Text(
                    dhikr.instruction,
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = FontStyle.Italic,
                    color = cs.onSurfaceVariant,
                )
            }

            if (showTranslation && dhikr.translation.isNotBlank() && dhikr.translation != dhikr.arabic) {
                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
                Text(dhikr.translation, style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp))
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Counter(count, dhikr.repeat, onCount)
                Spacer(Modifier.weight(1f))
                if (dhikr.audioUrl.isNotBlank()) AudioButton(audio, dhikr.audioUrl, labels, onPlay)
                IconButton(onClick = onCopy) { Icon(Icons.Rounded.ContentCopy, labels.copy) }
                IconButton(onClick = onShare) { Icon(Icons.Rounded.Share, labels.share) }
            }
        }
    }
}

/** Circular tasbih counter: the ring fills with each tap and turns into a check when complete. */
@Composable
private fun Counter(count: Int, repeat: Int, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val done = count >= repeat
    val progress by animateFloatAsState(count.toFloat() / repeat, label = "counter")
    val bg by animateColorAsState(if (done) cs.primary else cs.surfaceContainerHighest, label = "counterBg")
    Box(
        Modifier.size(54.dp).clip(CircleShape).background(bg).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (done) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = cs.onPrimary)
        } else {
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxSize().padding(3.dp),
                color = cs.primary,
                trackColor = Color.Transparent,
                strokeWidth = 3.dp,
                strokeCap = StrokeCap.Round,
            )
            Text("$count/$repeat", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun CompletionCard(labels: Labels) {
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.tertiaryContainer) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(20.dp),
        ) {
            Icon(Icons.Rounded.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
            Spacer(Modifier.width(12.dp))
            Text(labels.allDone, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
        }
    }
}

private fun shareTextFor(dhikr: Dhikr, chapterTitle: String): String = buildString {
    if (dhikr.arabic.isNotBlank()) appendLine(dhikr.arabic)
    if (dhikr.translation.isNotBlank() && dhikr.translation != dhikr.arabic) {
        appendLine()
        appendLine(dhikr.translation)
    }
    appendLine()
    append("— Hisnul Muslim")
    if (chapterTitle.isNotBlank()) append(" · $chapterTitle")
}.trim()

private fun shareText(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(send, null))
}
