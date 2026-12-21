package com.hisnulmuslim.app.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.hisnulmuslim.app.MainActivity
import com.hisnulmuslim.app.R
import com.hisnulmuslim.app.data.ContentLanguage
import com.hisnulmuslim.app.prayer.PrayerEngine
import com.hisnulmuslim.app.prayer.PrayerName
import com.hisnulmuslim.app.prayer.PrayerSettings
import com.hisnulmuslim.app.ui.Labels
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** What an alarm is for. */
enum class ReminderKind { PRAYER, MORNING_ADHKAR, EVENING_ADHKAR }

private data class Event(val kind: ReminderKind, val prayer: PrayerName?, val at: Instant)

/**
 * Keeps exactly one alarm set: the next enabled reminder. When it fires, the receiver shows the
 * notification and schedules the one after it. Times are always recalculated from the saved
 * place, so a changed location, method or time zone is picked up at the next reschedule.
 */
object ReminderScheduler {
    const val CHANNEL_PRAYER = "prayer_times"
    const val CHANNEL_ADHKAR = "adhkar_reminders"
    const val EXTRA_OPEN = "open"
    const val OPEN_PRAYER = "prayer"
    const val OPEN_MORNING_EVENING = "chapter:27"

    private const val REQUEST_CODE = 4100
    private const val EXTRA_KIND = "kind"
    private const val EXTRA_PRAYER = "prayer"
    private const val EXTRA_AT = "at"

    private const val MORNING_AFTER_FAJR_MIN = 30L
    private const val EVENING_AFTER_ASR_MIN = 20L

    fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(AlarmManager::class.java) ?: return false
        return am.canScheduleExactAlarms()
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val labels = Labels(languageOf(context))
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_PRAYER, labels.channelPrayer, NotificationManager.IMPORTANCE_HIGH).apply {
                description = labels.channelPrayerDesc
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ADHKAR, labels.channelAdhkar, NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = labels.channelAdhkarDesc
            },
        )
    }

    fun reschedule(context: Context) {
        val ctx = context.applicationContext
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val pending = alarmIntent(ctx, null)
        am.cancel(pending)

        val config = PrayerSettings.get(ctx).config.value
        val place = config.place
        if (!config.remindersOn || place == null) return

        val zone = ZoneId.systemDefault()
        val now = Instant.now().plusSeconds(5)
        val today = LocalDate.now(zone)
        val events = (0L..1L).flatMap { offset ->
            val day = PrayerEngine.day(place, config, today.plusDays(offset))
            buildList {
                for ((name, at) in day.times) {
                    if (name != PrayerName.SUNRISE && name in config.prayerAlerts) add(Event(ReminderKind.PRAYER, name, at))
                }
                if (config.adhkarAlerts) {
                    add(Event(ReminderKind.MORNING_ADHKAR, null, day.at(PrayerName.FAJR).plusSeconds(MORNING_AFTER_FAJR_MIN * 60)))
                    add(Event(ReminderKind.EVENING_ADHKAR, null, day.at(PrayerName.ASR).plusSeconds(EVENING_AFTER_ASR_MIN * 60)))
                }
            }
        }
        val next = events.filter { it.at.isAfter(now) }.minByOrNull { it.at } ?: return

        val intent = alarmIntent(ctx, next)
        val t = next.at.toEpochMilli()
        if (canScheduleExact(ctx)) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, intent)
        } else {
            // Without the exact-alarm permission, ask for a short window; Android may shift it slightly.
            am.setWindow(AlarmManager.RTC_WAKEUP, t, 3 * 60 * 1000L, intent)
        }
    }

    private fun alarmIntent(ctx: Context, event: Event?): PendingIntent {
        val i = Intent(ctx, ReminderReceiver::class.java).apply {
            if (event != null) {
                putExtra(EXTRA_KIND, event.kind.name)
                putExtra(EXTRA_PRAYER, event.prayer?.name)
                putExtra(EXTRA_AT, event.at.toEpochMilli())
            }
        }
        return PendingIntent.getBroadcast(
            ctx, REQUEST_CODE, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    internal fun handleAlarm(context: Context, intent: Intent) {
        val kind = ReminderKind.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_KIND) }
        val at = intent.getLongExtra(EXTRA_AT, 0L)
        val fresh = at > 0 && System.currentTimeMillis() - at < 30 * 60 * 1000L // skip if the phone was off for long
        if (kind != null && fresh && canNotify(context)) {
            val prayer = PrayerName.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_PRAYER) }
            show(context, kind, prayer, Instant.ofEpochMilli(at))
        }
        reschedule(context)
    }

    @android.annotation.SuppressLint("MissingPermission")
    private fun show(context: Context, kind: ReminderKind, prayer: PrayerName?, at: Instant) {
        ensureChannels(context)
        val lang = languageOf(context)
        val labels = Labels(lang)
        val time = DateTimeFormatter.ofPattern("h:mm a", if (lang == ContentLanguage.AR) Locale("ar") else Locale.ENGLISH)
            .format(at.atZone(ZoneId.systemDefault()))
        val place = PrayerSettings.get(context).config.value.place
        val placeName = place?.let { if (lang == ContentLanguage.AR) it.nameAr else it.nameEn }.orEmpty()

        val (channel, title, text, open) = when (kind) {
            ReminderKind.PRAYER -> {
                val name = labels.prayerName(prayer ?: PrayerName.FAJR)
                Quad(CHANNEL_PRAYER, labels.prayerNow(name), listOf(time, placeName).filter { it.isNotBlank() }.joinToString(" · "), OPEN_PRAYER)
            }
            ReminderKind.MORNING_ADHKAR -> Quad(CHANNEL_ADHKAR, labels.morningAdhkarTitle, labels.adhkarReminderBody, OPEN_MORNING_EVENING)
            ReminderKind.EVENING_ADHKAR -> Quad(CHANNEL_ADHKAR, labels.eveningAdhkarTitle, labels.adhkarReminderBody, OPEN_MORNING_EVENING)
        }

        val tap = PendingIntent.getActivity(
            context,
            kind.ordinal,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_OPEN, open)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_hisn)
            .setContentTitle(title)
            .setContentText(text)
            .setCategory(if (kind == ReminderKind.PRAYER) NotificationCompat.CATEGORY_REMINDER else NotificationCompat.CATEGORY_RECOMMENDATION)
            .setPriority(if (kind == ReminderKind.PRAYER) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(1000 + kind.ordinal, n) }
    }

    private fun languageOf(context: Context): ContentLanguage =
        ContentLanguage.fromCode(context.getSharedPreferences("hisn_prefs", Context.MODE_PRIVATE).getString("language", null))

    private data class Quad(val a: String, val b: String, val c: String, val d: String)
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.handleAlarm(context.applicationContext, intent)
    }
}

/** Re-arms the next reminder after a reboot, an app update, or a clock / time-zone change. */
class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.reschedule(context.applicationContext)
    }
}
