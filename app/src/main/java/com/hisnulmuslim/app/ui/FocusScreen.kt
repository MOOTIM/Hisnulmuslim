package com.hisnulmuslim.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hisnulmuslim.app.data.Load
import com.hisnulmuslim.app.ui.theme.Fx
import com.hisnulmuslim.app.ui.theme.Mono
import com.hisnulmuslim.app.ui.theme.arabicTextStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Distraction-free counting: one dhikr at a time, a large dial you can tap or spin,
 * automatic advance when a dhikr is complete, and the screen stays awake.
 */
@Composable
fun FocusScreen(vm: AppViewModel, chapterId: Int, startIndex: Int, onClose: () -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val content by vm.chapter.collectAsStateWithLifecycle()
    val counts by vm.counts.collectAsStateWithLifecycle()
    val audio by vm.audio.state.collectAsStateWithLifecycle()
    val labels = remember(settings.language) { Labels(settings.language) }
    val fx = Fx.colors
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(chapterId, settings.language) { vm.openChapter(chapterId) }

    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = false
            vm.audio.stop()
        }
    }

    var index by rememberSaveable { mutableStateOf(startIndex) }
    val ready = (content as? Load.Ready)?.data?.takeIf { it.chapterId == chapterId && it.items.isNotEmpty() }

    Scaffold(containerColor = Color.Transparent) { padding ->
        if (ready == null) {
            Box(Modifier.fillMaxSize().padding(padding)) {
                if (content is Load.Failed) {
                    ErrorState(labels, Modifier.align(Alignment.Center)) { vm.openChapter(chapterId, force = true) }
                } else {
                    LoadingState()
                }
                IconButton(onClick = onClose, modifier = Modifier.align(Alignment.TopStart).padding(8.dp)) {
                    Icon(Icons.Rounded.Close, labels.close)
                }
            }
            return@Scaffold
        }

        val items = ready.items
        val last = items.lastIndex
        val i = index.coerceIn(0, last)
        val dhikr = items[i]
        val count = counts[dhikr.id] ?: 0
        val flags = items.map { (counts[it.id] ?: 0) >= it.repeat }

        val config = LocalConfiguration.current
        val dialSize = minOf(minOf((config.screenWidthDp - 72).dp, (config.screenHeightDp * 0.36f).dp), 320.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                GlassIconButton(onClick = onClose) { Icon(Icons.Rounded.Close, labels.close) }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        "${(i + 1).toString().padStart(2, '0')} / ${(last + 1).toString().padStart(2, '0')}",
                        fontFamily = Mono,
                        style = MaterialTheme.typography.titleMedium,
                        color = fx.neon,
                    )
                }
                if (dhikr.audioUrl.isNotBlank()) {
                    AudioButton(if (audio.url == dhikr.audioUrl) audio else IdleAudio, dhikr.audioUrl, labels) {
                        vm.audio.toggle(dhikr.audioUrl)
                    }
                } else {
                    Box(Modifier.padding(24.dp))
                }
            }

            SegmentedBar(flags, Modifier.padding(top = 12.dp, bottom = 8.dp))

            AnimatedContent(
                targetState = i,
                label = "dhikr",
                modifier = Modifier.weight(1f).fillMaxWidth(),
                transitionSpec = {
                    (fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 12 }) togetherWith fadeOut(tween(120))
                },
            ) { idx ->
                val d = items[idx.coerceIn(0, last)]
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    if (d.arabic.isNotBlank()) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                d.arabic,
                                style = arabicTextStyle(settings.arabicScale * 1.1f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            )
                        }
                    }
                    if (settings.showTranslation && d.translation.isNotBlank() && d.translation != d.arabic) {
                        Text(
                            d.translation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    } else if (d.instruction.isNotBlank() && d.instruction != d.arabic) {
                        Text(
                            d.instruction,
                            style = MaterialTheme.typography.bodyMedium,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }

            DialCounter(
                count = count,
                total = dhikr.repeat,
                diameter = dialSize,
                large = true,
                enableRotate = true,
                modifier = Modifier.padding(vertical = 12.dp),
                onTick = {
                    val result = vm.count(dhikr)
                    haptics.forCount(result)
                    if (result == CountResult.COMPLETED && i < last) {
                        scope.launch {
                            delay(700)
                            if (index == i) index = i + 1
                        }
                    }
                },
            )

            Text(
                if (flags.all { it }) labels.allDone else labels.focusHint,
                style = MaterialTheme.typography.labelMedium,
                color = if (flags.all { it }) fx.gold else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalIconButton(onClick = { index = (i - 1).coerceAtLeast(0) }, enabled = i > 0) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, labels.previous)
                }
                FilledTonalIconButton(onClick = { vm.resetCount(dhikr.id) }, enabled = count > 0) {
                    Icon(Icons.Rounded.RestartAlt, labels.reset)
                }
                FilledTonalIconButton(onClick = { index = (i + 1).coerceAtMost(last) }, enabled = i < last) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, labels.next)
                }
            }
        }
    }
}
