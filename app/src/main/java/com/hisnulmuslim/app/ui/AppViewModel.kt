package com.hisnulmuslim.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hisnulmuslim.app.data.AudioController
import com.hisnulmuslim.app.data.Chapter
import com.hisnulmuslim.app.data.ChapterContent
import com.hisnulmuslim.app.data.ContentLanguage
import com.hisnulmuslim.app.data.Dhikr
import com.hisnulmuslim.app.data.HisnRepository
import com.hisnulmuslim.app.data.Load
import com.hisnulmuslim.app.data.OfflineProgress
import com.hisnulmuslim.app.data.Prefs
import com.hisnulmuslim.app.data.ThemeMode
import com.hisnulmuslim.app.data.UserSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.max

enum class CountResult { NONE, STEP, COMPLETED }

/** Chapters worth having ready first: morning/evening, before sleep, waking up. */
private val PRIORITY_IDS = listOf(27, 28, 1)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = HisnRepository(app)
    private val prefs = Prefs(app)
    val audio = AudioController()

    val settings: StateFlow<UserSettings> = prefs.settings

    private val _chapters = MutableStateFlow<Load<List<Chapter>>>(Load.Loading)
    val chapters: StateFlow<Load<List<Chapter>>> = _chapters.asStateFlow()

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    private val _chapter = MutableStateFlow<Load<ChapterContent>>(Load.Loading)
    val chapter: StateFlow<Load<ChapterContent>> = _chapter.asStateFlow()

    private val _offline = MutableStateFlow(OfflineProgress())
    val offline: StateFlow<OfflineProgress> = _offline.asStateFlow()

    /** Dial counters for the open chapter, keyed by dhikr id. */
    private val _counts = MutableStateFlow<Map<Int, Int>>(emptyMap())
    val counts: StateFlow<Map<Int, Int>> = _counts.asStateFlow()

    private var chaptersJob: Job? = null
    private var chapterJob: Job? = null
    private var prefetchJob: Job? = null
    private var openKey: Pair<ContentLanguage, Int>? = null

    init {
        viewModelScope.launch {
            settings.map { it.language }.distinctUntilChanged().collect {
                audio.stop()
                loadChapters()
            }
        }
    }

    fun loadChapters(force: Boolean = false) {
        chaptersJob?.cancel()
        val lang = settings.value.language
        chaptersJob = viewModelScope.launch {
            val inMemory = if (force) null else repo.peekChapters(lang)
            if (inMemory != null) {
                _chapters.value = Load.Ready(inMemory)
                startPrefetch(lang, inMemory)
                return@launch
            }

            if (force) _refreshing.value = true else _chapters.value = Load.Loading
            try {
                val list = repo.chapters(lang, force)
                _chapters.value = Load.Ready(list)
                startPrefetch(lang, list)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (_chapters.value !is Load.Ready) _chapters.value = Load.Failed(e.message.orEmpty())
            } finally {
                _refreshing.value = false
            }
        }
    }

    /** Saves the whole book in the background, a moment after the list appears so the UI stays snappy. */
    private fun startPrefetch(lang: ContentLanguage, list: List<Chapter>) {
        prefetchJob?.cancel()
        _offline.value = OfflineProgress()
        prefetchJob = viewModelScope.launch {
            delay(600)
            val ids = list.map { it.id }.sortedBy { id ->
                val p = PRIORITY_IDS.indexOf(id)
                if (p >= 0) p else PRIORITY_IDS.size
            }
            repo.prefetch(lang, ids) { done, total ->
                _offline.update { OfflineProgress(max(it.done, done), total) }
            }
        }
    }

    /**
     * Called as soon as a chapter is tapped (before the screen transition even starts).
     * A cached chapter is published synchronously, so the reading screen opens fully populated.
     */
    fun openChapter(id: Int, force: Boolean = false) {
        val lang = settings.value.language
        val key = lang to id
        if (!force && key == openKey && (_chapter.value is Load.Ready || chapterJob?.isActive == true)) return

        if (key != openKey) _counts.value = emptyMap()
        openKey = key
        chapterJob?.cancel()

        val cached = if (force) null else repo.peekChapter(lang, id)
        if (cached != null) {
            _chapter.value = Load.Ready(cached)
            return
        }

        _chapter.value = Load.Loading
        chapterJob = viewModelScope.launch {
            _chapter.value = try {
                Load.Ready(repo.chapter(lang, id, force))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Load.Failed(e.message.orEmpty())
            }
        }
    }

    /** Already-loaded chapter content, or null. Never touches disk or network. */
    fun peekChapter(id: Int): ChapterContent? = repo.peekChapter(settings.value.language, id)

    fun count(dhikr: Dhikr): CountResult {
        val current = _counts.value[dhikr.id] ?: 0
        if (current >= dhikr.repeat) return CountResult.NONE
        val next = current + 1
        _counts.value = _counts.value + (dhikr.id to next)
        return if (next == dhikr.repeat) CountResult.COMPLETED else CountResult.STEP
    }

    fun resetCount(dhikrId: Int) {
        _counts.value = _counts.value - dhikrId
    }

    fun resetCounts() {
        _counts.value = emptyMap()
    }

    fun toggleFavorite(id: Int) = prefs.update {
        it.copy(favorites = if (id in it.favorites) it.favorites - id else it.favorites + id)
    }

    fun setLanguage(lang: ContentLanguage) = prefs.update { it.copy(language = lang) }
    fun setArabicScale(scale: Float) = prefs.update { it.copy(arabicScale = scale) }
    fun setShowTranslation(show: Boolean) = prefs.update { it.copy(showTranslation = show) }
    fun setThemeMode(mode: ThemeMode) = prefs.update { it.copy(themeMode = mode) }

    override fun onCleared() {
        audio.stop()
    }
}
