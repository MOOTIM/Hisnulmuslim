package com.hisnulmuslim.app.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hisnulmuslim.app.prayer.Hijri
import com.hisnulmuslim.app.prayer.PrayerConfig
import com.hisnulmuslim.app.prayer.PrayerEngine
import com.hisnulmuslim.app.prayer.PrayerName
import com.hisnulmuslim.app.reminders.ReminderScheduler
import com.hisnulmuslim.app.ui.theme.Fx
import java.time.ZoneId

@Composable
fun PrayerScreen(tools: ToolsViewModel, labels: Labels, onOpenQibla: () -> Unit) {
    val fx = Fx.colors
    val config by tools.config.collectAsStateWithLifecycle()
    val now by rememberNow()
    var showLocation by rememberSaveable { mutableStateOf(false) }
    val place = config.place

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).padding(start = 8.dp, top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(labels.prayerTimes, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = fx.accent, letterSpacing = labels.tracking)
                    Text(
                        place?.let { placeName(it, labels) } ?: labels.setLocationTitle,
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 30.sp, lineHeight = 36.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (place != null) {
                    GlassIconButton(onClick = { showLocation = true }) {
                        Icon(Icons.Rounded.Place, contentDescription = labels.changeLocation, tint = fx.ink)
                    }
                }
            }
        }

        if (place == null) {
            item(key = "setup") { SetLocationCard(tools, labels) }
            return@LazyColumn
        }

        val zone = ZoneId.systemDefault()
        val date = now.atZone(zone).toLocalDate()
        val day = PrayerEngine.day(place, config, date)
        val next = PrayerEngine.next(place, config, now)

        item(key = "next") {
            val hijri = Hijri.of(date, config.hijriOffset)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .card(RoundedCornerShape(34.dp))
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(labels.nextPrayer, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = fx.accent, letterSpacing = labels.tracking)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(labels.prayerName(next.name), style = MaterialTheme.typography.displaySmall, modifier = Modifier.weight(1f))
                    Text(formatTime(next.at, labels), style = MaterialTheme.typography.titleLarge, color = fx.muted)
                }
                Text(
                    countdown(now, next.at),
                    fontSize = 44.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-1).sp,
                    style = MaterialTheme.typography.displaySmall.copy(
                        brush = Brush.horizontalGradient(listOf(fx.accent, fx.accent2)),
                    ),
                )
                HorizontalDivider(color = fx.cardLine, modifier = Modifier.padding(vertical = 6.dp))
                Text(
                    listOfNotNull(hijri?.let { Hijri.format(it, labels.isArabic) }, formatGregorian(date, labels)).joinToString("\n"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = fx.muted,
                )
            }
        }

        item(key = "times") {
            val setReminders = rememberSetReminders(tools)
            Column(Modifier.fillMaxWidth().card(RoundedCornerShape(30.dp), elevated = false).padding(vertical = 6.dp)) {
                day.times.forEach { (name, at) ->
                    val isNext = name == next.name && at == next.at
                    val alertOn = config.remindersOn && name in config.prayerAlerts
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                            .then(
                                if (isNext) Modifier.background(fx.accent.copy(alpha = if (fx.isDark) 0.18f else 0.12f), RoundedCornerShape(20.dp))
                                else Modifier,
                            )
                            .padding(start = 14.dp, end = 2.dp)
                            .height(56.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            labels.prayerName(name),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (isNext) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isNext) fx.accent else if (name == PrayerName.SUNRISE) fx.muted else fx.ink,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            formatTime(at, labels),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
                            color = if (isNext) fx.accent else fx.ink,
                        )
                        if (name == PrayerName.SUNRISE) {
                            Spacer(Modifier.width(48.dp))
                        } else {
                            IconButton(onClick = {
                                if (!config.remindersOn) {
                                    // First bell tap turns reminders on, for just this prayer if none were chosen.
                                    if (name !in config.prayerAlerts) tools.togglePrayerAlert(name)
                                    setReminders(true)
                                } else {
                                    tools.togglePrayerAlert(name)
                                }
                            }) {
                                Icon(
                                    if (alertOn) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                                    contentDescription = labels.prayerAlerts,
                                    tint = if (alertOn) fx.accent else fx.muted,
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "reminders") { RemindersCard(tools, config, labels) }
        item(key = "calc") { CalculationCard(tools, config, labels) }

        item(key = "qibla") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .card(RoundedCornerShape(26.dp), elevated = false)
                    .clickable(role = Role.Button, onClick = onOpenQibla)
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(Modifier.size(44.dp).background(fx.glowViolet.copy(alpha = 0.4f), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Explore, contentDescription = null, tint = fx.ink)
                }
                Column(Modifier.weight(1f)) {
                    Text(labels.tabQibla, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(labels.bearing(PrayerEngine.qibla(place.lat, place.lng).toInt()), style = MaterialTheme.typography.bodySmall, color = fx.muted)
                }
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = fx.muted)
            }
        }
    }

    if (showLocation) LocationSheet(tools, labels) { showLocation = false }
}

@Composable
private fun RemindersCard(tools: ToolsViewModel, config: PrayerConfig, labels: Labels) {
    val fx = Fx.colors
    val context = LocalContext.current
    val setReminders = rememberSetReminders(tools)
    val canNotify = ReminderScheduler.canNotify(context)
    val canExact = ReminderScheduler.canScheduleExact(context)

    Column(
        modifier = Modifier.fillMaxWidth().card(RoundedCornerShape(30.dp), elevated = false).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(labels.reminders, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        SwitchRow(labels.prayerAlerts, null, config.remindersOn) { setReminders(it) }
        SwitchRow(labels.adhkarAlerts, labels.adhkarAlertsHint, config.adhkarAlerts, enabled = config.remindersOn) { tools.setAdhkarAlerts(it) }

        if (config.remindersOn && !canNotify) {
            Hint(labels.notifDenied, labels.openSettings) {
                context.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        } else if (config.remindersOn && !canExact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Hint(labels.exactHint, labels.allow) {
                context.startActivity(
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String?, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    val fx = Fx.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = if (enabled) fx.ink else fx.muted)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = fx.muted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(checkedTrackColor = fx.accent, checkedThumbColor = fx.onAccent),
        )
    }
}

@Composable
private fun Hint(text: String, action: String, onAction: () -> Unit) {
    val fx = Fx.colors
    Row(
        modifier = Modifier.fillMaxWidth().background(fx.glowAmber.copy(alpha = 0.22f), RoundedCornerShape(16.dp)).padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.bodySmall, color = fx.ink, modifier = Modifier.weight(1f))
        TextButton(onClick = onAction) { Text(action, color = fx.accent, fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun CalculationCard(tools: ToolsViewModel, config: PrayerConfig, labels: Labels) {
    val fx = Fx.colors
    var menuOpen by remember { mutableStateOf(false) }
    val effective = PrayerEngine.effectiveMethod(config)

    Column(
        modifier = Modifier.fillMaxWidth().card(RoundedCornerShape(30.dp), elevated = false).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(labels.calculation, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(fx.cardLine.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                    .clickable(role = Role.DropdownList) { menuOpen = true }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(labels.method, style = MaterialTheme.typography.labelMedium, color = fx.muted)
                    Text(
                        if (config.method == null) "${labels.automatic} · ${labels.methodName(effective)}" else labels.methodName(effective),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(labels.automatic, fontWeight = if (config.method == null) FontWeight.Bold else FontWeight.Normal) },
                    onClick = { tools.setMethod(null); menuOpen = false },
                )
                PrayerEngine.methods.forEach { m ->
                    DropdownMenuItem(
                        text = { Text(labels.methodName(m), fontWeight = if (config.method == m) FontWeight.Bold else FontWeight.Normal) },
                        onClick = { tools.setMethod(m); menuOpen = false },
                    )
                }
            }
        }

        Text(labels.asrTime, style = MaterialTheme.typography.labelMedium, color = fx.muted)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(selected = !config.hanafiAsr, onClick = { tools.setHanafi(false) }, shape = SegmentedButtonDefaults.itemShape(0, 2)) {
                Text(labels.asrStandard)
            }
            SegmentedButton(selected = config.hanafiAsr, onClick = { tools.setHanafi(true) }, shape = SegmentedButtonDefaults.itemShape(1, 2)) {
                Text(labels.asrHanafi)
            }
        }

        Text(labels.hijriAdjust, style = MaterialTheme.typography.labelMedium, color = fx.muted)
        val offsets = listOf(-1, 0, 1)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            offsets.forEachIndexed { i, n ->
                SegmentedButton(
                    selected = config.hijriOffset == n,
                    onClick = { tools.setHijriOffset(n) },
                    shape = SegmentedButtonDefaults.itemShape(i, offsets.size),
                ) { Text(labels.days(n), maxLines = 1) }
            }
        }
    }
}
