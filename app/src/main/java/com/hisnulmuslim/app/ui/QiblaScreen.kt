package com.hisnulmuslim.app.ui

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hisnulmuslim.app.prayer.PrayerEngine
import com.hisnulmuslim.app.ui.theme.Fx
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val ALIGNED_DEG = 4f

/** Signed smallest difference a - b, in (-180, 180]. */
private fun angleDiff(a: Float, b: Float): Float {
    var d = (a - b) % 360f
    if (d > 180f) d -= 360f
    if (d <= -180f) d += 360f
    return d
}

@Composable
fun QiblaScreen(tools: ToolsViewModel, labels: Labels) {
    val fx = Fx.colors
    val config by tools.config.collectAsStateWithLifecycle()
    val place = config.place

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            Column(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).padding(start = 8.dp, top = 12.dp)) {
                Text(labels.qiblaTitle, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = fx.accent, letterSpacing = labels.tracking)
                Text(
                    place?.let { placeName(it, labels) } ?: labels.setLocationTitle,
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 30.sp, lineHeight = 36.sp),
                    maxLines = 1,
                )
            }
        }
        if (place == null) {
            item(key = "setup") { SetLocationCard(tools, labels) }
        } else {
            item(key = "compass") { Compass(place.lat, place.lng, labels) }
        }
    }
}

@Composable
private fun Compass(lat: Double, lng: Double, labels: Labels) {
    val fx = Fx.colors
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val view = LocalView.current
    val qibla = remember(lat, lng) { PrayerEngine.qibla(lat, lng).toFloat() }
    val km = remember(lat, lng) { PrayerEngine.distanceToMakkahKm(lat, lng).roundToInt() }
    val declination = remember(lat, lng) {
        GeomagneticField(lat.toFloat(), lng.toFloat(), 0f, System.currentTimeMillis()).declination
    }

    var heading by remember { mutableFloatStateOf(0f) }
    var hasSensor by remember { mutableStateOf(true) }
    var accuracy by remember { mutableIntStateOf(SensorManager.SENSOR_STATUS_ACCURACY_HIGH) }

    DisposableEffect(Unit) {
        view.keepScreenOn = true
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sm?.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)
        hasSensor = sensor != null
        val rot = FloatArray(9)
        val orient = FloatArray(3)
        var first = true
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(rot, e.values)
                SensorManager.getOrientation(rot, orient)
                val magnetic = Math.toDegrees(orient[0].toDouble()).toFloat()
                val trueHeading = (magnetic + declination + 360f) % 360f
                // Low-pass filter along the shortest arc, so the dial glides instead of jittering.
                heading = if (first) trueHeading else (heading + angleDiff(trueHeading, heading) * 0.15f + 360f) % 360f
                first = false
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {
                accuracy = a
            }
        }
        if (sensor != null) sm?.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose {
            view.keepScreenOn = false
            sm?.unregisterListener(listener)
        }
    }

    val delta = angleDiff(qibla, heading)
    val aligned = hasSensor && abs(delta) <= ALIGNED_DEG
    LaunchedEffect(aligned) { if (aligned) haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
    val ringColor by animateColorAsState(if (aligned) fx.gold else fx.accent, label = "ring")
    val measurer = rememberTextMeasurer()
    val cardinal = if (labels.isArabic) listOf("ش", "شر", "ج", "غ") else listOf("N", "E", "S", "W")
    val cardinalStyle = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = fx.ink)
    val northStyle = cardinalStyle.copy(color = fx.accent2)

    Column(
        modifier = Modifier.fillMaxWidth().card(RoundedCornerShape(34.dp)).padding(vertical = 24.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val dial = minOf(maxWidth, 340.dp)
            Canvas(Modifier.size(dial)) {
                val c = center
                val r = size.minDimension / 2f
                val ringR = r * 0.92f

                // fixed pointer at the top: "the direction your phone faces"
                val pointer = Path().apply {
                    moveTo(c.x, c.y - r)
                    lineTo(c.x - r * 0.05f, c.y - r * 0.86f)
                    lineTo(c.x + r * 0.05f, c.y - r * 0.86f)
                    close()
                }
                drawPath(pointer, ringColor)

                // halo when aligned
                if (aligned) {
                    drawCircle(Brush.radialGradient(listOf(fx.gold.copy(alpha = 0.28f), Color.Transparent), c, r), r, c)
                }

                rotate(-heading, pivot = c) {
                    drawCircle(fx.cardLine, ringR, c, style = Stroke(r * 0.012f))
                    for (deg in 0 until 360 step 5) {
                        val major = deg % 30 == 0
                        val len = if (major) r * 0.09f else r * 0.045f
                        val a = Math.toRadians(deg.toDouble() - 90)
                        val o = Offset(c.x + (ringR * cos(a)).toFloat(), c.y + (ringR * sin(a)).toFloat())
                        val i = Offset(c.x + ((ringR - len) * cos(a)).toFloat(), c.y + ((ringR - len) * sin(a)).toFloat())
                        drawLine(if (major) fx.ink.copy(alpha = 0.6f) else fx.muted.copy(alpha = 0.45f), i, o, strokeWidth = if (major) 3f else 2f, cap = StrokeCap.Round)
                    }
                    // N E S W, kept upright
                    cardinal.forEachIndexed { idx, label ->
                        val a = Math.toRadians(idx * 90.0 - 90)
                        val p = Offset(c.x + (ringR * 0.74f * cos(a)).toFloat(), c.y + (ringR * 0.74f * sin(a)).toFloat())
                        val layout = measurer.measure(label, if (idx == 0) northStyle else cardinalStyle)
                        rotate(heading, pivot = p) {
                            drawText(layout, topLeft = Offset(p.x - layout.size.width / 2f, p.y - layout.size.height / 2f))
                        }
                    }
                    // Qibla needle and Kaaba marker
                    val qa = Math.toRadians(qibla.toDouble() - 90)
                    val tip = Offset(c.x + (ringR * 0.80f * cos(qa)).toFloat(), c.y + (ringR * 0.80f * sin(qa)).toFloat())
                    drawLine(
                        brush = Brush.linearGradient(listOf(fx.accent.copy(alpha = 0.15f), ringColor), start = c, end = tip),
                        start = c, end = tip, strokeWidth = r * 0.035f, cap = StrokeCap.Round,
                    )
                    val kaaba = Offset(c.x + (ringR * 0.92f * cos(qa)).toFloat(), c.y + (ringR * 0.92f * sin(qa)).toFloat())
                    val s = r * 0.11f
                    rotate(heading, pivot = kaaba) {
                        drawRoundRect(Color(0xFF1C1C1E), Offset(kaaba.x - s / 2, kaaba.y - s / 2), Size(s, s), androidx.compose.ui.geometry.CornerRadius(s * 0.12f))
                        drawRect(fx.gold, Offset(kaaba.x - s / 2, kaaba.y - s * 0.22f), Size(s, s * 0.14f))
                    }
                }
                drawCircle(ringColor, r * 0.05f, c)
            }
        }

        Text("${qibla.roundToInt()}°", fontSize = 48.sp, fontWeight = FontWeight.ExtraBold, color = if (aligned) fx.gold else fx.ink)
        Text(
            when {
                !hasSensor -> labels.noCompass
                aligned -> labels.facingQibla
                else -> labels.turn(delta > 0, abs(delta).roundToInt())
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (aligned) fx.gold else fx.accent,
            textAlign = TextAlign.Center,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(labels.bearing(qibla.roundToInt()), style = MaterialTheme.typography.bodyMedium, color = fx.muted)
            Text(labels.toMakkah(km), style = MaterialTheme.typography.bodyMedium, color = fx.muted)
        }
        if (hasSensor) {
            Text(
                if (accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW) labels.calibrate else labels.holdFlat,
                style = MaterialTheme.typography.bodySmall,
                color = if (accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW) MaterialTheme.colorScheme.error else fx.muted,
                textAlign = TextAlign.Center,
            )
        }
    }
}
