package com.hisnulmuslim.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hisnulmuslim.app.prayer.TASBIH_PHRASES
import com.hisnulmuslim.app.prayer.TASBIH_TARGETS
import com.hisnulmuslim.app.ui.theme.Fx
import com.hisnulmuslim.app.ui.theme.arabicTextStyle

@Composable
fun TasbihScreen(tools: ToolsViewModel, labels: Labels, arabicScale: Float) {
    val fx = Fx.colors
    val state by tools.tasbih.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    val view = LocalView.current
    val phrase = TASBIH_PHRASES[state.phrase]

    LaunchedEffect(Unit) { tools.tasbihRefresh() }
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(labels.tasbihTitle, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = fx.accent, letterSpacing = labels.tracking, modifier = Modifier.weight(1f))
            GlassIconButton(onClick = tools::tasbihReset) { Icon(Icons.Rounded.RestartAlt, labels.reset, tint = fx.ink) }
        }

        // phrase picker
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TASBIH_PHRASES.forEachIndexed { i, p ->
                Pill(text = if (labels.isArabic) p.arabic else p.en, selected = i == state.phrase) { tools.tasbihPhrase(i) }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().card(RoundedCornerShape(30.dp)).padding(vertical = 20.dp, horizontal = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(phrase.arabic, style = arabicTextStyle(arabicScale * 1.35f), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
            if (!labels.isArabic) Text(phrase.en, style = MaterialTheme.typography.bodyMedium, color = fx.muted)
        }

        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            OrbDial(
                count = state.count,
                total = state.target,
                subLabel = labels.of(state.target),
                doneLabel = labels.complete,
                diameter = minOf(maxWidth - 40.dp, 320.dp),
                onTick = {
                    val completed = tools.tasbihTap()
                    haptics.performHapticFeedback(if (completed) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove)
                },
            )
        }
        Text(labels.tasbihHint, style = MaterialTheme.typography.labelMedium, color = fx.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())

        Text(labels.target, style = MaterialTheme.typography.labelMedium, color = fx.muted, modifier = Modifier.padding(start = 8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TASBIH_TARGETS.forEach { t -> Pill(text = t.toString(), selected = t == state.target) { tools.tasbihTarget(t) } }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat(labels.todayTotal, state.today.toString(), Modifier.weight(1f))
            Stat(labels.rounds, state.rounds.toString(), Modifier.weight(1f))
            Stat(labels.allTime, state.allTime.toString(), Modifier.weight(1f))
        }
    }
}

@Composable
private fun Pill(text: String, selected: Boolean, onClick: () -> Unit) {
    val fx = Fx.colors
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = if (selected) fx.onAccent else fx.ink,
        maxLines = 1,
        modifier = Modifier
            .clip(CircleShape)
            .then(if (selected) Modifier.background(fx.accent, CircleShape) else Modifier.card(CircleShape, elevated = false))
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    )
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier = Modifier) {
    val fx = Fx.colors
    Column(
        modifier = modifier.card(RoundedCornerShape(22.dp), elevated = false).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = fx.muted)
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
    }
}
