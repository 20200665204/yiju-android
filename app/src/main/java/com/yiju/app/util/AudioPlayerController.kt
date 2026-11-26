package com.yiju.app.util

import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class AudioPlaybackState(
    val playingPath: String? = null,
    val isPlaying: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L
)

/**
 * 看房录音存档回放控制器（支持播放、暂停、拖拽进度条快进快退复听重点）
 */
class AudioPlayerController {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    fun togglePlay(filePath: String, fallbackDurationMs: Long = 0L) {
        val current = _state.value
        if (current.playingPath == filePath && mediaPlayer != null) {
            val mp = mediaPlayer ?: return
            if (mp.isPlaying) {
                mp.pause()
                _state.value = current.copy(isPlaying = false, currentPositionMs = mp.currentPosition.toLong())
            } else {
                mp.start()
                _state.value = current.copy(isPlaying = true)
                startProgressTicker()
            }
            return
        }

        // 切换播放另一段录音
        stopPlayback()
        val f = File(filePath)
        if (!f.exists()) return

        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(filePath)
                prepare()
                setOnCompletionListener {
                    progressJob?.cancel()
                    _state.value = _state.value.copy(
                        isPlaying = false,
                        currentPositionMs = 0L
                    )
                    seekTo(0)
                }
                start()
            }
            mediaPlayer = mp
            val dur = mp.duration.toLong().takeIf { it > 0 } ?: fallbackDurationMs
            _state.value = AudioPlaybackState(
                playingPath = filePath,
                isPlaying = true,
                currentPositionMs = 0L,
                durationMs = dur
            )
            startProgressTicker()
        }.onFailure {
            stopPlayback()
        }
    }

    fun seekToFraction(filePath: String, fraction: Float) {
        val cur = _state.value
        if (cur.playingPath != filePath) return
        val mp = mediaPlayer ?: return
        val dur = cur.durationMs.takeIf { it > 0 } ?: mp.duration.toLong()
        if (dur <= 0L) return
        val targetMs = (dur * fraction.coerceIn(0f, 1f)).toInt()
        runCatching {
            mp.seekTo(targetMs)
            _state.value = cur.copy(currentPositionMs = targetMs.toLong())
        }
    }

    fun stopPlayback() {
        progressJob?.cancel()
        progressJob = null
        runCatching {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.reset()
                it.release()
            }
        }
        mediaPlayer = null
        _state.value = AudioPlaybackState()
    }

    fun release() {
        stopPlayback()
        scope.cancel()
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive && mediaPlayer != null) {
                val mp = mediaPlayer ?: break
                val playing = runCatching { mp.isPlaying }.getOrDefault(false)
                if (playing) {
                    val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L)
                    val dur = runCatching { mp.duration.toLong() }.getOrDefault(_state.value.durationMs)
                    _state.value = _state.value.copy(
                        isPlaying = true,
                        currentPositionMs = pos.coerceAtMost(dur.coerceAtLeast(pos)),
                        durationMs = dur.coerceAtLeast(1L)
                    )
                }
                delay(150L)
            }
        }
    }
}
