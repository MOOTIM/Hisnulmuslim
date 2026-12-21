package com.hisnulmuslim.app.prayer

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

data class TasbihPhrase(val arabic: String, val en: String)

val TASBIH_PHRASES = listOf(
    TasbihPhrase("سُبْحَانَ اللَّهِ", "SubhanAllah"),
    TasbihPhrase("الْحَمْدُ لِلَّهِ", "Alhamdulillah"),
    TasbihPhrase("اللَّهُ أَكْبَرُ", "Allahu Akbar"),
    TasbihPhrase("لَا إِلَٰهَ إِلَّا اللَّهُ", "La ilaha illa Allah"),
    TasbihPhrase("أَسْتَغْفِرُ اللَّهَ", "Astaghfirullah"),
    TasbihPhrase("سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", "SubhanAllahi wa bihamdihi"),
    TasbihPhrase("اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ", "Salawat on the Prophet ﷺ"),
)

val TASBIH_TARGETS = listOf(33, 99, 100, 1000)

data class TasbihState(
    val phrase: Int = 0,
    val target: Int = 33,
    val count: Int = 0,
    val rounds: Int = 0,
    val today: Int = 0,
    val allTime: Long = 0,
)

/** Free counter. Survives app restarts; the daily total resets at local midnight. */
class TasbihStore(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("tasbih_prefs", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(read())
    val state: StateFlow<TasbihState> = _state.asStateFlow()

    /** Returns true when this tap completed a round. */
    fun tap(): Boolean {
        val s = rolled(_state.value)
        val start = if (s.count >= s.target) 0 else s.count
        val next = start + 1
        val completed = next == s.target
        save(s.copy(count = next, rounds = s.rounds + if (completed) 1 else 0, today = s.today + 1, allTime = s.allTime + 1))
        return completed
    }

    fun reset() = save(_state.value.copy(count = 0, rounds = 0))
    fun setPhrase(i: Int) = save(_state.value.copy(phrase = i.coerceIn(0, TASBIH_PHRASES.lastIndex), count = 0, rounds = 0))
    fun setTarget(t: Int) = save(_state.value.copy(target = t, count = 0, rounds = 0))

    /** Re-checks the date so "today" is right after midnight even if the app stayed open. */
    fun refresh() = save(rolled(_state.value))

    private fun rolled(s: TasbihState): TasbihState {
        val today = LocalDate.now().toString()
        return if (sp.getString(K_DAY, today) != today) s.copy(today = 0) else s
    }

    private fun save(s: TasbihState) {
        _state.value = s
        sp.edit()
            .putInt(K_PHRASE, s.phrase)
            .putInt(K_TARGET, s.target)
            .putInt(K_COUNT, s.count)
            .putInt(K_ROUNDS, s.rounds)
            .putInt(K_TODAY, s.today)
            .putLong(K_ALL, s.allTime)
            .putString(K_DAY, LocalDate.now().toString())
            .apply()
    }

    private fun read(): TasbihState {
        val sameDay = sp.getString(K_DAY, null) == LocalDate.now().toString()
        return TasbihState(
            phrase = sp.getInt(K_PHRASE, 0).coerceIn(0, TASBIH_PHRASES.lastIndex),
            target = sp.getInt(K_TARGET, 33).takeIf { it in TASBIH_TARGETS } ?: 33,
            count = sp.getInt(K_COUNT, 0),
            rounds = sp.getInt(K_ROUNDS, 0),
            today = if (sameDay) sp.getInt(K_TODAY, 0) else 0,
            allTime = sp.getLong(K_ALL, 0),
        )
    }

    private companion object {
        const val K_PHRASE = "phrase"
        const val K_TARGET = "target"
        const val K_COUNT = "count"
        const val K_ROUNDS = "rounds"
        const val K_TODAY = "today"
        const val K_ALL = "all_time"
        const val K_DAY = "day"
    }
}
