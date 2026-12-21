package com.hisnulmuslim.app.prayer

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.CalculationParameters
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.Qibla
import com.batoulapps.adhan.data.DateComponents
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class PrayerName { FAJR, SUNRISE, DHUHR, ASR, MAGHRIB, ISHA }

data class DayTimes(val date: LocalDate, val times: List<Pair<PrayerName, Instant>>) {
    fun at(name: PrayerName): Instant = times.first { it.first == name }.second
}

data class NextPrayer(val name: PrayerName, val at: Instant)

/**
 * Prayer-time and Qibla calculations, done entirely on the device with the Adhan library.
 * Nothing here needs the network.
 */
object PrayerEngine {
    private const val KAABA_LAT = 21.4225
    private const val KAABA_LNG = 39.8262

    /** Methods offered in Settings, in display order. Only names this library version knows are kept. */
    private val METHOD_ORDER = listOf(
        "UMM_AL_QURA", "MUSLIM_WORLD_LEAGUE", "EGYPTIAN", "KARACHI", "DUBAI",
        "KUWAIT", "QATAR", "SINGAPORE", "NORTH_AMERICA", "MOON_SIGHTING_COMMITTEE",
    )

    val methods: List<String> by lazy {
        METHOD_ORDER.filter { name -> runCatching { CalculationMethod.valueOf(name) }.isSuccess }
    }

    /** Commonly used method for a country. Users can override it in Settings. */
    fun autoMethod(country: String): String {
        val name = when (country.uppercase()) {
            "SA", "YE" -> "UMM_AL_QURA"
            "EG", "SD", "LY", "SY", "LB", "IQ", "PS", "JO" -> "EGYPTIAN"
            "PK", "IN", "BD", "AF" -> "KARACHI"
            "AE", "OM", "BH" -> "DUBAI"
            "KW" -> "KUWAIT"
            "QA" -> "QATAR"
            "SG", "MY", "ID", "BN" -> "SINGAPORE"
            "US", "CA" -> "NORTH_AMERICA"
            "GB" -> "MOON_SIGHTING_COMMITTEE"
            else -> "MUSLIM_WORLD_LEAGUE"
        }
        return if (name in methods) name else if ("UMM_AL_QURA" in methods && name == "DUBAI") "UMM_AL_QURA" else "MUSLIM_WORLD_LEAGUE"
    }

    fun effectiveMethod(config: PrayerConfig): String =
        config.method?.takeIf { it in methods } ?: autoMethod(config.place?.country.orEmpty())

    private fun params(config: PrayerConfig): CalculationParameters {
        val method = runCatching { CalculationMethod.valueOf(effectiveMethod(config)) }.getOrDefault(CalculationMethod.MUSLIM_WORLD_LEAGUE)
        return method.parameters.also { it.madhab = if (config.hanafiAsr) Madhab.HANAFI else Madhab.SHAFI }
    }

    fun day(place: Place, config: PrayerConfig, date: LocalDate): DayTimes {
        val pt = PrayerTimes(
            Coordinates(place.lat, place.lng),
            DateComponents(date.year, date.monthValue, date.dayOfMonth),
            params(config),
        )
        return DayTimes(
            date,
            listOf(
                PrayerName.FAJR to pt.fajr.toInstant(),
                PrayerName.SUNRISE to pt.sunrise.toInstant(),
                PrayerName.DHUHR to pt.dhuhr.toInstant(),
                PrayerName.ASR to pt.asr.toInstant(),
                PrayerName.MAGHRIB to pt.maghrib.toInstant(),
                PrayerName.ISHA to pt.isha.toInstant(),
            ),
        )
    }

    fun today(place: Place, config: PrayerConfig, zone: ZoneId = ZoneId.systemDefault()): DayTimes =
        day(place, config, LocalDate.now(zone))

    /** The next of the five prayers (sunrise is skipped), rolling over to tomorrow's Fajr. */
    fun next(place: Place, config: PrayerConfig, now: Instant = Instant.now(), zone: ZoneId = ZoneId.systemDefault()): NextPrayer {
        val todayDate = now.atZone(zone).toLocalDate() // LocalDate.ofInstant needs API 34
        val upcoming = day(place, config, todayDate).times
            .filter { it.first != PrayerName.SUNRISE }
            .firstOrNull { it.second.isAfter(now) }
        if (upcoming != null) return NextPrayer(upcoming.first, upcoming.second)
        val fajr = day(place, config, todayDate.plusDays(1)).at(PrayerName.FAJR)
        return NextPrayer(PrayerName.FAJR, fajr)
    }

    /** The prayer whose time we are currently in (sunrise counts as "after Fajr ended"), or null before Fajr. */
    fun current(today: DayTimes, now: Instant = Instant.now()): PrayerName? =
        today.times.lastOrNull { !it.second.isAfter(now) }?.first

    /** Bearing to the Kaaba in degrees clockwise from true north. */
    fun qibla(lat: Double, lng: Double): Double = Qibla(Coordinates(lat, lng)).direction

    fun distanceToMakkahKm(lat: Double, lng: Double): Double = Cities.distanceKm(lat, lng, KAABA_LAT, KAABA_LNG)
}
