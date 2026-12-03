package com.hisnulmuslim.app.data

import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Streams one recitation at a time. Tapping the same item again pauses / resumes it. */
class AudioController {
    data class State(
        val url: String? = null,
        val playing: Boolean = false,
        val loading: Boolean = false,
        val error: Boolean = false,
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private var player: MediaPlayer? = null

    fun toggle(url: String) {
        val current = _state.value
        val p = player
        if (current.url == url && p != null && !current.error) {
            when {
                current.loading -> stop()
                p.isPlaying -> { p.pause(); _state.value = current.copy(playing = false) }
                else -> { p.start(); _state.value = current.copy(playing = true) }
            }
            return
        }

        stop()
        _state.value = State(url = url, loading = true)
        player = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            setOnPreparedListener {
                it.start()
                _state.value = State(url = url, playing = true)
            }
            setOnCompletionListener { stop() }
            setOnErrorListener { _, _, _ ->
                releaseQuietly()
                _state.value = State(url = url, error = true)
                true
            }
            try {
                setDataSource(url)
                prepareAsync()
            } catch (e: Exception) {
                releaseQuietly()
                _state.value = State(url = url, error = true)
            }
        }
    }

    fun stop() {
        releaseQuietly()
        _state.value = State()
    }

    private fun releaseQuietly() {
        player?.let {
            runCatching { it.stop() }
            runCatching { it.release() }
        }
        player = null
    }
}
