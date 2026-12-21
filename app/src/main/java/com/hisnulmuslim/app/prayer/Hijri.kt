package com.hisnulmuslim.app.prayer

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

data class HijriDay(val day: Int, val month: Int, val year: Int)

/** Hijri date from java.time's Umm al-Qura based calendar, plus a user offset for local sighting. */
object Hijri {
    private val EN = listOf(
        "Muharram", "Safar", "Rabi al-Awwal", "Rabi al-Thani", "Jumada al-Ula", "Jumada al-Akhirah",
        "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qadah", "Dhu al-Hijjah",
    )
    private val AR = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة",
    )

    fun of(date: LocalDate, offsetDays: Int = 0): HijriDay? = runCatching {
        val h = HijrahDate.from(date.plusDays(offsetDays.toLong()))
        HijriDay(h.get(ChronoField.DAY_OF_MONTH), h.get(ChronoField.MONTH_OF_YEAR), h.get(ChronoField.YEAR))
    }.getOrNull() // outside the calendar's supported range

    fun format(h: HijriDay, arabic: Boolean): String =
        if (arabic) "${h.day} ${AR[h.month - 1]} ${h.year} هـ" else "${h.day} ${EN[h.month - 1]} ${h.year} AH"
}
