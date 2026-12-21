package com.hisnulmuslim.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hisnulmuslim.app.prayer.Hijri
import com.hisnulmuslim.app.prayer.LocationHelper
import com.hisnulmuslim.app.prayer.Place
import com.hisnulmuslim.app.prayer.PrayerEngine
import com.hisnulmuslim.app.reminders.ReminderScheduler
import com.hisnulmuslim.app.ui.theme.Fx
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** Current time, ticking once a second on the second. Only the screens that show a clock use it. */
@Composable
fun rememberNow(stepMillis: Long = 1000L): State<Instant> = produceState(Instant.now(), stepMillis) {
    while (true) {
        value = Instant.now()
        delay(stepMillis - System.currentTimeMillis() % stepMillis)
    }
}

fun formatTime(at: Instant, labels: Labels): String =
    DateTimeFormatter.ofPattern("h:mm a", if (labels.isArabic) Locale("ar") else Locale.ENGLISH)
        .format(at.atZone(ZoneId.systemDefault()))

fun formatGregorian(date: LocalDate, labels: Labels): String =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)
        .withLocale(if (labels.isArabic) Locale("ar") else Locale.ENGLISH)
        .format(date)

fun countdown(now: Instant, at: Instant): String {
    val d = Duration.between(now, at).coerceAtLeast(Duration.ZERO)
    val s = d.seconds
    return "%d:%02d:%02d".format(Locale.US, s / 3600, (s % 3600) / 60, s % 60)
}

fun placeName(place: Place, labels: Labels) = if (labels.isArabic) place.nameAr else place.nameEn

/**
 * "Use my location": asks for approximate location if needed, then locates.
 * If the person declines, [onDenied] runs (we open the city picker instead).
 */
@Composable
fun rememberLocateAction(tools: ToolsViewModel, onDenied: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) tools.useGps() else onDenied()
    }
    return remember(tools) {
        {
            if (LocationHelper.hasPermission(context)) tools.useGps()
            else launcher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }
}

/** Turns reminders on (asking for the notification permission on Android 13+) or off. */
@Composable
fun rememberSetReminders(tools: ToolsViewModel): (Boolean) -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        tools.setReminders(granted)
    }
    return remember(tools) {
        { on ->
            if (!on) {
                tools.setReminders(false)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !ReminderScheduler.canNotify(context)) {
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                tools.setReminders(true)
            }
        }
    }
}

/** Shown wherever a feature needs a location and none is set yet. */
@Composable
fun SetLocationCard(tools: ToolsViewModel, labels: Labels, modifier: Modifier = Modifier) {
    val fx = Fx.colors
    val locating by tools.locating.collectAsStateWithLifecycle()
    val failed by tools.locateFailed.collectAsStateWithLifecycle()
    var showSheet by rememberSaveable { mutableStateOf(false) }
    val locate = rememberLocateAction(tools) { showSheet = true }

    Column(
        modifier = modifier.fillMaxWidth().card(RoundedCornerShape(30.dp)).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(48.dp).background(fx.glowMint.copy(alpha = 0.45f), CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Place, contentDescription = null, tint = fx.ink)
        }
        Text(labels.setLocationTitle, style = MaterialTheme.typography.titleLarge)
        Text(labels.setLocationBody, style = MaterialTheme.typography.bodyMedium, color = fx.muted)
        if (failed) Text(labels.locationFailed, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        GradientButton(onClick = locate, modifier = Modifier.fillMaxWidth(), height = 52.dp) {
            if (locating) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = fx.onAccent)
                Spacer(Modifier.width(10.dp))
                Text(labels.locating, color = fx.onAccent, fontWeight = FontWeight.Bold)
            } else {
                Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = fx.onAccent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(labels.useMyLocation, color = fx.onAccent, fontWeight = FontWeight.Bold)
            }
        }
        TextButton(onClick = { showSheet = true }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text(labels.chooseCity, color = fx.accent, fontWeight = FontWeight.SemiBold)
        }
    }
    if (showSheet) LocationSheet(tools, labels) { showSheet = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationSheet(tools: ToolsViewModel, labels: Labels, onDismiss: () -> Unit) {
    val fx = Fx.colors
    val results by tools.results.collectAsStateWithLifecycle()
    val locating by tools.locating.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var closeAfterLocate by remember { mutableStateOf(false) }
    val locate = rememberLocateAction(tools) { }

    LaunchedEffect(Unit) { tools.search("") }
    LaunchedEffect(locating) { if (closeAfterLocate && !locating) onDismiss() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(labels.changeLocation, style = MaterialTheme.typography.headlineMedium)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .card(RoundedCornerShape(20.dp), elevated = false)
                    .clickable(role = Role.Button) { closeAfterLocate = true; locate() }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (locating) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = fx.accent)
                else Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = fx.accent)
                Text(if (locating) labels.locating else labels.useMyLocation, fontWeight = FontWeight.SemiBold, color = fx.accent)
            }
            TextField(
                value = query,
                onValueChange = { query = it; tools.search(it) },
                placeholder = { Text(labels.searchCity, color = fx.muted) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = fx.muted) },
                singleLine = true,
                shape = CircleShape,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = fx.accent,
                ),
                modifier = Modifier.fillMaxWidth().card(CircleShape, elevated = false),
            )
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                items(results, key = { "${it.nameEn}|${it.lat}|${it.lng}" }) { city ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { tools.pickCity(city); onDismiss() }
                            .padding(vertical = 14.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(Icons.Rounded.LocationCity, contentDescription = null, tint = fx.muted, modifier = Modifier.size(20.dp))
                        Text(
                            if (labels.isArabic) city.nameAr else city.nameEn,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(city.country, style = MaterialTheme.typography.labelMedium, color = fx.muted)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

/** Compact Hijri date and next-prayer strip for the top of the home screen. */
@Composable
fun TodayCard(tools: ToolsViewModel, labels: Labels, onOpenPrayer: () -> Unit) {
    val fx = Fx.colors
    val config by tools.config.collectAsStateWithLifecycle()
    val now by rememberNow(stepMillis = 15_000L)
    val date = now.atZone(ZoneId.systemDefault()).toLocalDate()
    val hijri = remember(date, config.hijriOffset) { Hijri.of(date, config.hijriOffset) }
    val place = config.place
    val next = remember(place, config, now.epochSecond / 60) { place?.let { PrayerEngine.next(it, config, now) } }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .card(RoundedCornerShape(26.dp), elevated = false)
            .clickable(role = Role.Button, onClick = onOpenPrayer)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                hijri?.let { Hijri.format(it, labels.isArabic) } ?: formatGregorian(date, labels),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            if (next != null) {
                val mins = Duration.between(now, next.at).toMinutes().coerceAtLeast(0)
                Text(
                    "${labels.prayerName(next.name)} ${formatTime(next.at, labels)} · ${labels.inDuration(mins / 60, mins % 60)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = fx.accent,
                    fontWeight = FontWeight.SemiBold,
                )
            } else {
                Text(labels.todayCardSetup, style = MaterialTheme.typography.bodyMedium, color = fx.accent, fontWeight = FontWeight.SemiBold)
            }
        }
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = labels.tabPrayer, tint = fx.muted, modifier = Modifier.size(20.dp))
    }
}
