package com.example.ai

import android.media.MediaPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

class SceneAudioPlayer {
    private var mediaPlayer: MediaPlayer? = null

    private val _playingKey = MutableStateFlow<String?>(null)
    val playingKey: StateFlow<String?> = _playingKey.asStateFlow()

    fun togglePlay(key: String, filePath: String, onError: (String) -> Unit = {}) {
        if (_playingKey.value == key) {
            stop()
            return
        }
        stop()

        val file = File(filePath)
        if (!file.exists()) {
            onError("Voiceover audio file not found. Tap Synthesize first.")
            return
        }

        runCatching {
            mediaPlayer = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    _playingKey.value = null
                    release()
                    mediaPlayer = null
                }
                setOnErrorListener { _, what, extra ->
                    _playingKey.value = null
                    onError("Audio playback error ($what/$extra)")
                    true
                }
                prepare()
                start()
            }
            _playingKey.value = key
        }.onFailure { err ->
            _playingKey.value = null
            onError(err.localizedMessage ?: "Unable to play voiceover audio.")
        }
    }

    fun stop() {
        runCatching {
            mediaPlayer?.stop()
        }
        runCatching {
            mediaPlayer?.release()
        }
        mediaPlayer = null
        _playingKey.value = null
    }
}
