package com.example.data.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

data class PlaybackState(
    val activeCallId: Long? = null,
    val title: String = "",
    val subtitle: String = "",
    val isPlaying: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val speed: Float = 1.0f
)

class CallAudioPlayer {
    private var mediaPlayer: MediaPlayer? = null

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    fun togglePlay(callId: Long, file: File, title: String, subtitle: String, fallbackDurationSec: Int) {
        val current = _state.value
        if (current.activeCallId == callId && mediaPlayer != null) {
            if (current.isPlaying) pause() else resume()
            return
        }
        playFile(callId, file, title, subtitle, fallbackDurationSec)
    }

    private fun playFile(callId: Long, file: File, title: String, subtitle: String, fallbackDurationSec: Int) {
        stopAndRelease()
        if (!file.exists()) return
        runCatching {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(file.absolutePath)
                prepare()
                setOnCompletionListener {
                    _state.value = _state.value.copy(isPlaying = false, positionMs = _state.value.durationMs)
                }
                start()
            }
            mediaPlayer = player
            val realDuration = player.duration.takeIf { it > 0 } ?: (fallbackDurationSec * 1000)
            _state.value = PlaybackState(
                activeCallId = callId,
                title = title,
                subtitle = subtitle,
                isPlaying = true,
                positionMs = 0,
                durationMs = realDuration,
                speed = 1.0f
            )
        }.onFailure {
            stopAndRelease()
        }
    }

    fun pause() {
        val player = mediaPlayer ?: return
        runCatching {
            if (player.isPlaying) {
                player.pause()
                _state.value = _state.value.copy(isPlaying = false, positionMs = player.currentPosition)
            }
        }
    }

    fun resume() {
        val player = mediaPlayer ?: return
        runCatching {
            val current = _state.value
            if (current.positionMs >= current.durationMs - 150) {
                player.seekTo(0)
            }
            applySpeed(player, current.speed)
            player.start()
            _state.value = _state.value.copy(isPlaying = true)
        }
    }

    fun seekTo(positionMs: Int) {
        val player = mediaPlayer ?: return
        val clamped = positionMs.coerceIn(0, _state.value.durationMs.coerceAtLeast(1))
        runCatching {
            player.seekTo(clamped)
            _state.value = _state.value.copy(positionMs = clamped)
        }
    }

    fun seekBy(deltaMs: Int) {
        seekTo(_state.value.positionMs + deltaMs)
    }

    fun cycleSpeed() {
        val next = when (_state.value.speed) {
            1.0f -> 1.5f
            1.5f -> 2.0f
            else -> 1.0f
        }
        val player = mediaPlayer
        if (player != null) {
            applySpeed(player, next)
        }
        _state.value = _state.value.copy(speed = next)
    }

    private fun applySpeed(player: MediaPlayer, speed: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && player.isPlaying) {
            runCatching {
                player.playbackParams = player.playbackParams.setSpeed(speed)
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            // Avoid auto-starting player on paused setPlaybackParams on some OEMs
            runCatching {
                if (player.isPlaying) {
                    player.playbackParams = player.playbackParams.setSpeed(speed)
                }
            }
        }
    }

    fun refreshProgress() {
        val player = mediaPlayer ?: return
        if (_state.value.isPlaying) {
            runCatching {
                _state.value = _state.value.copy(positionMs = player.currentPosition)
            }
        }
    }

    fun stopAndRelease() {
        val player = mediaPlayer
        mediaPlayer = null
        if (player != null) {
            runCatching {
                if (player.isPlaying) player.stop()
            }
            runCatching { player.release() }
        }
        _state.value = PlaybackState()
    }
}
