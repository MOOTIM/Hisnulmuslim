package com.hisnulmuslim.app.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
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
import com.hisnulmuslim.app.ui.theme.Fx
import com.hisnulmuslim.app.ui.theme.Mono
import com.hisnulmuslim.app.ui.theme.arabicTextStyle
import kotlinx.coroutines.launch

/** Haptics shared by the list dials and the focus dial. */
fun HapticFeedback.forCount(result: CountResult) {
    when (result) {
        CountResult.STEP -> performHapticFeedback(HapticFeedbackType.TextHandleMove)
        CountResult.COMPLETED -> performHapticFeedback(HapticFeedbackType.LongPress)
        CountResult.NONE -> Unit
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChapterScreen(vm: AppViewModel, chapterId: Int, onBack: () -> Unit, onFocus: (index: Int) -> Unit) {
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

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        containerColor = Color.Transparent,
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
                        AudioButton(if (audio.url == url) audio else IdleAudio, url, labels) { vm.audio.toggle(url) }
                    }
                    IconButton(onClick = { vm.toggleFavorite(chapterId) }) {
                        Icon(
                            if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = labels.favorite,
                            tint = if (isFavorite) fx.gold else LocalContentColor.current,
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = fx.glassStrong,
                ),
            )
        },
    ) { padding ->
        val state = content
        when {
            ready != null -> {
                val items = ready.items
                val flags = items.map { (counts[it.id] ?: 0) >= it.repeat }
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = padding.calculateTopPadding() + 8.dp,
                        bottom = padding.calculateBottomPadding() + 40.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item(key = "progress", contentType = "progress") {
                        ProgressCard(flags, labels) { vm.resetCounts() }
                    }
                    itemsIndexed(items, key = { _, d -> d.id }, contentType = { _, _ -> "dhikr" }) { index, dhikr ->
                        DhikrCard(
                            number = index + 1,
                            dhikr = dhikr,
                            count = counts[dhikr.id] ?: 0,
                            arabicScale = settings.arabicScale,
                            showTranslation = settings.showTranslation,
                            audio = if (audio.url == dhikr.audioUrl) audio else IdleAudio,
                            labels = labels,
                            onTick = { haptics.forCount(vm.count(dhikr)) },
                            onPlay = { vm.audio.toggle(dhikr.audioUrl) },
                            onCopy = {
                                clipboard.setText(AnnotatedString(shareTextFor(dhikr, title)))
                                scope.launch { snackbar.showSnackbar(labels.copied) }
                            },
                            onShare = { shareText(context, shareTextFor(dhikr, title)) },
                            onFocus = { onFocus(index) },
                        )
                    }
                    if (items.isNotEmpty() && flags.all { it }) {
                        item(key = "done", contentType = "done") { CompletionCard(labels) }
                    }
                }
            }
            state is Load.Failed -> ErrorState(labels, Modifier.padding(padding)) { vm.openChapter(chapterId, force = true) }
            else -> LoadingState(Modifier.padding(padding))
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
            .glass(RoundedCornerShape(24.dp))
            .padding(start = 18.dp, end = 10.dp, top = 12.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    labels.session,
                    style = MaterialTheme.typography.labelSmall,
                    color = fx.neon,
                    letterSpacing = labels.tracking,
                )
                Text(
                    labels.progress(done, flags.size),
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = Mono,
                )
            }
            if (done > 0) {
                TextButton(onClick = onReset) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(labels.reset)
                }
            }
        }
        SegmentedBar(flags, Modifier.padding(end = 8.dp))
        Text(
            labels.tapHint,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 8.dp),
        )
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
    onTick: () -> Unit,
    onPlay: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onFocus: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val fx = Fx.colors
    val done = count >= dhikr.repeat

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(28.dp), tint = if (done) fx.gold else null)
            .clickable(role = Role.Button, onClick = onFocus)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                number.toString().padStart(2, '0'),
                fontFamily = Mono,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = fx.neon,
                modifier = Modifier
                    .background(fx.neon.copy(alpha = 0.10f), CircleShape)
                    .border(1.dp, fx.neon.copy(alpha = 0.45f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
            Spacer(Modifier.weight(1f))
            if (dhikr.repeat > 1) {
                Text(
                    labels.times(dhikr.repeat),
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = Mono,
                    color = fx.gold,
                    modifier = Modifier
                        .border(1.dp, fx.gold.copy(alpha = 0.6f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                )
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
            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.7f))
            Text(dhikr.translation, style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp))
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            DialCounter(count = count, total = dhikr.repeat, diameter = 92.dp, onTick = onTick)
            Spacer(Modifier.weight(1f))
            if (dhikr.audioUrl.isNotBlank()) AudioButton(audio, dhikr.audioUrl, labels, Modifier.size(40.dp), onPlay)
            IconButton(onClick = onCopy, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Rounded.ContentCopy, labels.copy, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onShare, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Rounded.Share, labels.share, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onFocus, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Rounded.Fullscreen, labels.focus, tint = fx.neon2)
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
            .glass(RoundedCornerShape(24.dp), strong = true, tint = fx.gold)
            .padding(20.dp),
    ) {
        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Verified, contentDescription = null, tint = fx.gold)
        }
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
