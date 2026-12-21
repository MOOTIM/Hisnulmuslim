package com.hisnulmuslim.app.prayer

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class PlaceSource { GPS, MANUAL }

/** Where prayer times are calculated for. Stored only on the device. */
data class Place(
    val lat: Double,
    val lng: Double,
    val nameEn: String,
    val nameAr: String,
    val country: String,
    val source: PlaceSource,
)

/** The five daily prayers that can raise a notification (sunrise never does). */
val ALERTABLE = listOf(PrayerName.FAJR, PrayerName.DHUHR, PrayerName.ASR, PrayerName.MAGHRIB, PrayerName.ISHA)

data class PrayerConfig(
    val place: Place? = null,
    /** adhan CalculationMethod name, or null for "automatic, by country". */
    val method: String? = null,
    val hanafiAsr: Boolean = false,
    /** Days added to the calculated Hijri date (-2..2), for local moon sighting. */
    val hijriOffset: Int = 0,
    val remindersOn: Boolean = false,
    val prayerAlerts: Set<PrayerName> = ALERTABLE.toSet(),
    val adhkarAlerts: Boolean = true,
)

/**
 * SharedPreferences-backed store. It is a process-wide singleton because the alarm receiver
 * reads it too, outside any screen.
 */
class PrayerSettings private constructor(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("prayer_prefs", Context.MODE_PRIVATE)
    private val _config = MutableStateFlow(read())
    val config: StateFlow<PrayerConfig> = _config.asStateFlow()

    fun update(transform: (PrayerConfig) -> PrayerConfig): PrayerConfig {
        val next = transform(_config.value)
        _config.value = next
        sp.edit().apply {
            val p = next.place
            if (p == null) {
                remove(K_LAT); remove(K_LNG); remove(K_NAME_EN); remove(K_NAME_AR); remove(K_COUNTRY); remove(K_SOURCE)
            } else {
                putLong(K_LAT, java.lang.Double.doubleToRawLongBits(p.lat))
                putLong(K_LNG, java.lang.Double.doubleToRawLongBits(p.lng))
                putString(K_NAME_EN, p.nameEn)
                putString(K_NAME_AR, p.nameAr)
                putString(K_COUNTRY, p.country)
                putString(K_SOURCE, p.source.name)
            }
            putString(K_METHOD, next.method)
            putBoolean(K_HANAFI, next.hanafiAsr)
            putInt(K_HIJRI, next.hijriOffset)
            putBoolean(K_REMIND, next.remindersOn)
            putStringSet(K_ALERTS, next.prayerAlerts.map { it.name }.toSet())
            putBoolean(K_ADHKAR, next.adhkarAlerts)
        }.apply()
        return next
    }

    private fun read(): PrayerConfig {
        val place = if (sp.contains(K_LAT) && sp.contains(K_LNG)) {
            Place(
                lat = java.lang.Double.longBitsToDouble(sp.getLong(K_LAT, 0)),
                lng = java.lang.Double.longBitsToDouble(sp.getLong(K_LNG, 0)),
                nameEn = sp.getString(K_NAME_EN, null).orEmpty(),
                nameAr = sp.getString(K_NAME_AR, null).orEmpty(),
                country = sp.getString(K_COUNTRY, null).orEmpty(),
                source = PlaceSource.entries.firstOrNull { it.name == sp.getString(K_SOURCE, null) } ?: PlaceSource.MANUAL,
            )
        } else {
            null
        }
        return PrayerConfig(
            place = place,
            method = sp.getString(K_METHOD, null),
            hanafiAsr = sp.getBoolean(K_HANAFI, false),
            hijriOffset = sp.getInt(K_HIJRI, 0),
            remindersOn = sp.getBoolean(K_REMIND, false),
            prayerAlerts = sp.getStringSet(K_ALERTS, null)
                ?.mapNotNull { n -> PrayerName.entries.firstOrNull { it.name == n } }
                ?.toSet()
                ?: ALERTABLE.toSet(),
            adhkarAlerts = sp.getBoolean(K_ADHKAR, true),
        )
    }

    companion object {
        private const val K_LAT = "lat"
        private const val K_LNG = "lng"
        private const val K_NAME_EN = "name_en"
        private const val K_NAME_AR = "name_ar"
        private const val K_COUNTRY = "country"
        private const val K_SOURCE = "source"
        private const val K_METHOD = "method"
        private const val K_HANAFI = "hanafi"
        private const val K_HIJRI = "hijri_offset"
        private const val K_REMIND = "reminders_on"
        private const val K_ALERTS = "prayer_alerts"
        private const val K_ADHKAR = "adhkar_alerts"

        @Volatile private var instance: PrayerSettings? = null

        fun get(context: Context): PrayerSettings =
            instance ?: synchronized(this) { instance ?: PrayerSettings(context).also { instance = it } }
    }
}
