package com.hisnulmuslim.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hisnulmuslim.app.prayer.Cities
import com.hisnulmuslim.app.prayer.City
import com.hisnulmuslim.app.prayer.LocationHelper
import com.hisnulmuslim.app.prayer.Place
import com.hisnulmuslim.app.prayer.PrayerConfig
import com.hisnulmuslim.app.prayer.PrayerName
import com.hisnulmuslim.app.prayer.PrayerSettings
import com.hisnulmuslim.app.prayer.TasbihState
import com.hisnulmuslim.app.prayer.TasbihStore
import com.hisnulmuslim.app.reminders.ReminderScheduler
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** State for prayer times, Qibla, reminders and the free tasbih. */
class ToolsViewModel(app: Application) : AndroidViewModel(app) {
    private val prayer = PrayerSettings.get(app)
    private val tasbihStore = TasbihStore(app)

    val config: StateFlow<PrayerConfig> = prayer.config
    val tasbih: StateFlow<TasbihState> = tasbihStore.state

    private val _locating = MutableStateFlow(false)
    val locating: StateFlow<Boolean> = _locating.asStateFlow()

    private val _locateFailed = MutableStateFlow(false)
    val locateFailed: StateFlow<Boolean> = _locateFailed.asStateFlow()

    private val _results = MutableStateFlow(Cities.all)
    val results: StateFlow<List<City>> = _results.asStateFlow()

    private var searchJob: Job? = null

    // ---- location -------------------------------------------------------------------------

    /** Call only after the location permission was granted. */
    fun useGps() {
        if (_locating.value) return
        _locateFailed.value = false
        _locating.value = true
        viewModelScope.launch {
            val app = getApplication<Application>()
            val fix = runCatching { LocationHelper.currentLocation(app) }.getOrNull()
            if (fix != null) {
                setPlace(LocationHelper.placeFromFix(app, fix.latitude, fix.longitude))
            } else {
                _locateFailed.value = true
            }
            _locating.value = false
        }
    }

    fun pickCity(city: City) = setPlace(LocationHelper.placeFromCity(city))

    private fun setPlace(place: Place) {
        prayer.update { it.copy(place = place) }
        reschedule()
    }

    fun search(query: String) {
        searchJob?.cancel()
        val local = Cities.search(query)
        _results.value = local
        if (query.trim().length < 3 || local.size >= 3) return
        searchJob = viewModelScope.launch {
            delay(450) // wait for the user to stop typing
            val found = LocationHelper.geocode(getApplication(), query)
            _results.value = (local + found).distinctBy { "${it.nameEn}|${"%.2f".format(it.lat)}" }
        }
    }

    fun clearLocateError() {
        _locateFailed.value = false
    }

    // ---- calculation ----------------------------------------------------------------------

    fun setMethod(name: String?) = edit { it.copy(method = name) }
    fun setHanafi(on: Boolean) = edit { it.copy(hanafiAsr = on) }
    fun setHijriOffset(days: Int) = edit { it.copy(hijriOffset = days.coerceIn(-2, 2)) }

    // ---- reminders ------------------------------------------------------------------------

    fun setReminders(on: Boolean) = edit { it.copy(remindersOn = on) }

    fun togglePrayerAlert(name: PrayerName) = edit {
        val set = if (name in it.prayerAlerts) it.prayerAlerts - name else it.prayerAlerts + name
        it.copy(prayerAlerts = set)
    }

    fun setAdhkarAlerts(on: Boolean) = edit { it.copy(adhkarAlerts = on) }

    fun reschedule() = ReminderScheduler.reschedule(getApplication())

    private fun edit(transform: (PrayerConfig) -> PrayerConfig) {
        prayer.update(transform)
        reschedule()
    }

    // ---- tasbih ---------------------------------------------------------------------------

    fun tasbihTap(): Boolean = tasbihStore.tap()
    fun tasbihReset() = tasbihStore.reset()
    fun tasbihPhrase(i: Int) = tasbihStore.setPhrase(i)
    fun tasbihTarget(t: Int) = tasbihStore.setTarget(t)
    fun tasbihRefresh() = tasbihStore.refresh()
}
