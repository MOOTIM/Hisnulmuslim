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
import com.hisnulmuslim.app.data.Prefs
import com.hisnulmuslim.app.data.UserSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

enum class CountResult { NONE, STEP, COMPLETED }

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

    /** Tasbih-style counters for the open chapter, keyed by dhikr id. */
    private val _counts = MutableStateFlow<Map<Int, Int>>(emptyMap())
    val counts: StateFlow<Map<Int, Int>> = _counts.asStateFlow()

    private var chaptersJob: Job? = null
    private var chapterJob: Job? = null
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
            if (force) _refreshing.value = true else _chapters.value = Load.Loading
            try {
                _chapters.value = Load.Ready(repo.chapters(lang, force))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (_chapters.value !is Load.Ready) _chapters.value = Load.Failed(e.message.orEmpty())
            } finally {
                _refreshing.value = false
            }
        }
    }

    fun openChapter(id: Int, force: Boolean = false) {
        val key = settings.value.language to id
        if (!force && key == openKey && _chapter.value is Load.Ready) return
        if (key != openKey) _counts.value = emptyMap()
        openKey = key
        chapterJob?.cancel()
        _chapter.value = Load.Loading
        chapterJob = viewModelScope.launch {
            _chapter.value = try {
                Load.Ready(repo.chapter(key.first, id, force))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Load.Failed(e.message.orEmpty())
            }
        }
    }

    fun count(dhikr: Dhikr): CountResult {
        val current = _counts.value[dhikr.id] ?: 0
        if (current >= dhikr.repeat) return CountResult.NONE
        val next = current + 1
        _counts.value = _counts.value + (dhikr.id to next)
        return if (next == dhikr.repeat) CountResult.COMPLETED else CountResult.STEP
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

    override fun onCleared() {
        audio.stop()
    }
}
