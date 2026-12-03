package com.hisnulmuslim.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hisnulmuslim.app.data.Dhikr
import com.hisnulmuslim.app.data.Load
import com.hisnulmuslim.app.ui.theme.Fx
import com.hisnulmuslim.app.ui.theme.arabicTextStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

fun HapticFeedback.forCount(result: CountResult) {
    when (result) {
        CountResult.STEP -> performHapticFeedback(HapticFeedbackType.TextHandleMove)
        CountResult.COMPLETED -> performHapticFeedback(HapticFeedbackType.LongPress)
        CountResult.NONE -> Unit
    }
}

/**
 * One dhikr per page. Swipe between them; the orb counts, and when a dhikr is complete the
 * pager moves on by itself. The screen stays awake while this page is open.
 */
@Composable
fun DhikrScreen(vm: AppViewModel, chapterId: Int, startIndex: Int, onClose: () -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val content by vm.chapter.collectAsStateWithLifecycle()
    val labels = remember(settings.language) { Labels(settings.language) }

    LaunchedEffect(chapterId, settings.language) { vm.openChapter(chapterId) }

    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = false
            vm.audio.stop()
        }
    }

    val ready = (content as? Load.Ready)?.data?.takeIf { it.chapterId == chapterId && it.items.isNotEmpty() }
    if (ready == null) {
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
            if (content is Load.Failed) {
                ErrorState(labels, Modifier.align(Alignment.Center)) { vm.openChapter(chapterId, force = true) }
            } else {
                LoadingState()
            }
            GlassIconButton(onClick = onClose, modifier = Modifier.padding(16.dp)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, labels.back, tint = Fx.colors.ink)
            }
        }
        return
    }

    DhikrPager(vm, ready.title, ready.items, startIndex, labels, settings.arabicScale, settings.showTranslation, onClose)
}

@Composable
private fun DhikrPager(
    vm: AppViewModel,
    chapterTitle: String,
    items: List<Dhikr>,
    startIndex: Int,
    labels: Labels,
    arabicScale: Float,
    showTranslation: Boolean,
    onClose: () -> Unit,
) {
    val fx = Fx.colors
    val counts by vm.counts.collectAsStateWithLifecycle()
    val audio by vm.audio.state.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    val last = items.lastIndex
    val pager = rememberPagerState(initialPage = startIndex.coerceIn(0, last)) { items.size }
    val current = items[pager.currentPage.coerceIn(0, last)]

    LaunchedEffect(pager.currentPage) { vm.audio.stop() }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GlassIconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, labels.back, tint = fx.ink) }
                Column(Modifier.weight(1f)) {
                    Text(
                        labels.position(pager.currentPage + 1, items.size),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = fx.accent,
                        letterSpacing = labels.tracking,
                    )
                    Text(chapterTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (current.audioUrl.isNotBlank()) {
                    AudioButton(if (audio.url == current.audioUrl) audio else IdleAudio, current.audioUrl, labels) {
                        vm.audio.toggle(current.audioUrl)
                    }
                }
            }

            SegmentedBar(
                items.map { (counts[it.id] ?: 0) >= it.repeat },
                Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp),
                barHeight = 5.dp,
            )

            HorizontalPager(
                state = pager,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                beyondViewportPageCount = 1,
                key = { items[it].id },
            ) { page ->
                val d = items[page]
                val count = counts[d.id] ?: 0
                DhikrPage(
                    dhikr = d,
                    count = count,
                    labels = labels,
                    arabicScale = arabicScale,
                    showTranslation = showTranslation,
                    onTick = {
                        val result = vm.count(d)
                        haptics.forCount(result)
                        if (result == CountResult.COMPLETED && page < last) {
                            scope.launch {
                                delay(650)
                                if (pager.currentPage == page) pager.animateScrollToPage(page + 1)
                            }
                        }
                    },
                    onCopy = {
                        clipboard.setText(AnnotatedString(shareTextFor(d, chapterTitle)))
                        scope.launch { snackbar.showSnackbar(labels.copied) }
                    },
                    onShare = { shareText(context, shareTextFor(d, chapterTitle)) },
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GlassIconButton(onClick = { vm.resetCount(current.id) }, size = 58.dp) {
                    Icon(Icons.Rounded.RestartAlt, labels.reset, tint = fx.ink)
                }
                val isLast = pager.currentPage >= last
                GradientButton(
                    onClick = {
                        if (isLast) onClose() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        if (isLast) labels.finish else labels.nextDhikr,
                        color = fx.onAccent,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        if (isLast) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = fx.onAccent,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp))
    }
}

@Composable
private fun DhikrPage(
    dhikr: Dhikr,
    count: Int,
    labels: Labels,
    arabicScale: Float,
    showTranslation: Boolean,
    onTick: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
) {
    val fx = Fx.colors
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Large orb, but always leaves room for the text above it.
        val dial = minOf(maxWidth - 80.dp, maxHeight * 0.48f, 320.dp)
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Solid reading card; scrolls on its own when a dhikr is long, so the orb never moves off screen.
            Column(
                modifier = Modifier
                    .padding(top = 14.dp)
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .card(RoundedCornerShape(30.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (dhikr.repeat > 1) {
                    Text(labels.times(dhikr.repeat), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = fx.accent2)
                }
                if (dhikr.arabic.isNotBlank()) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(dhikr.arabic, style = arabicTextStyle(arabicScale), modifier = Modifier.fillMaxWidth())
                    }
                }
                if (showTranslation && dhikr.translation.isNotBlank() && dhikr.translation != dhikr.arabic) {
                    HorizontalDivider(color = fx.cardLine)
                    Text(dhikr.translation, style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 25.sp), color = fx.ink)
                }
                if (dhikr.instruction.isNotBlank() && dhikr.instruction != dhikr.arabic && dhikr.instruction != dhikr.translation) {
                    Text(dhikr.instruction, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic, color = fx.muted)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    IconButton(onClick = onCopy) { Icon(Icons.Rounded.ContentCopy, labels.copy, tint = fx.muted, modifier = Modifier.size(20.dp)) }
                    IconButton(onClick = onShare) { Icon(Icons.Rounded.Share, labels.share, tint = fx.muted, modifier = Modifier.size(20.dp)) }
                }
            }

            OrbDial(
                count = count,
                total = dhikr.repeat,
                subLabel = labels.of(dhikr.repeat),
                doneLabel = labels.complete,
                diameter = dial,
                modifier = Modifier.padding(top = 12.dp),
                onTick = onTick,
            )
            Text(
                labels.dialHint,
                style = MaterialTheme.typography.labelMedium,
                color = fx.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
            )
        }
    }
}
