package com.example.audio

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

private const val TAG = "VoxAudioPlayer"

data class AudioPlaybackState(
    val loadedFilePath: String? = null,
    val isPlaying: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val previewingVoiceId: String? = null,
    val errorMessage: String? = null
)

class VoxAudioPlayer(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    private val player: ExoPlayer by lazy {
        ExoPlayer.Builder(appContext)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            .build()
            .also { exo ->
                exo.addListener(playerListener)
            }
    }

    private var isPlayerInitialized = false
    private var isCurrentMediaPreview = false

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { current ->
                current.copy(
                    isPlaying = if (isCurrentMediaPreview) false else isPlaying,
                    previewingVoiceId = if (isCurrentMediaPreview && isPlaying) current.previewingVoiceId else if (!isCurrentMediaPreview) null else if (!isPlaying && exoPlayerOrNull()?.playbackState == Player.STATE_ENDED) null else current.previewingVoiceId
                )
            }
            if (isPlaying && !isCurrentMediaPreview) {
                startProgressTicker()
            } else {
                stopProgressTicker()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val exo = exoPlayerOrNull() ?: return
            when (playbackState) {
                Player.STATE_READY -> {
                    if (!isCurrentMediaPreview) {
                        val duration = exo.duration.takeIf { it > 0L } ?: _state.value.durationMs
                        _state.update { it.copy(durationMs = duration, errorMessage = null) }
                    }
                }
                Player.STATE_ENDED -> {
                    stopProgressTicker()
                    if (isCurrentMediaPreview) {
                        isCurrentMediaPreview = false
                        _state.update { it.copy(previewingVoiceId = null) }
                    } else {
                        exo.pause()
                        exo.seekTo(0L)
                        _state.update { it.copy(isPlaying = false, currentPositionMs = 0L) }
                    }
                }
                else -> Unit
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            Log.e(TAG, "ExoPlayer playback error: ${error.errorCodeName}", error)
            stopProgressTicker()
            isCurrentMediaPreview = false
            _state.update {
                it.copy(
                    isPlaying = false,
                    previewingVoiceId = null,
                    errorMessage = "Audio playback failed (${error.errorCodeName}). Please try generating the audio again."
                )
            }
        }
    }

    private fun exoPlayerOrNull(): ExoPlayer? = if (isPlayerInitialized) player else null

    private fun ensurePlayer(): ExoPlayer {
        isPlayerInitialized = true
        return player
    }

    fun loadSpeech(filePath: String, fallbackDurationMs: Long, speed: Float, autoPlay: Boolean = false) {
        val file = File(filePath)
        if (!file.exists()) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    errorMessage = "Audio file could not be found."
                )
            }
            return
        }
        isCurrentMediaPreview = false
        val exo = ensurePlayer()
        exo.stop()
        exo.setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
        exo.setPlaybackSpeed(speed)
        exo.prepare()
        exo.playWhenReady = autoPlay
        _state.update {
            it.copy(
                loadedFilePath = filePath,
                isPlaying = autoPlay,
                currentPositionMs = 0L,
                durationMs = fallbackDurationMs,
                playbackSpeed = speed,
                previewingVoiceId = null,
                errorMessage = null
            )
        }
    }

    fun playPreview(voiceId: String, previewFilePath: String) {
        val file = File(previewFilePath)
        if (!file.exists()) return

        val exo = ensurePlayer()
        stopProgressTicker()
        isCurrentMediaPreview = true
        exo.stop()
        exo.setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
        exo.setPlaybackSpeed(1.0f)
        exo.prepare()
        exo.playWhenReady = true
        _state.update {
            it.copy(
                isPlaying = false,
                previewingVoiceId = voiceId,
                errorMessage = null
            )
        }
    }

    fun stopPreview() {
        if (isCurrentMediaPreview) {
            exoPlayerOrNull()?.stop()
            isCurrentMediaPreview = false
            _state.update { it.copy(previewingVoiceId = null) }
        }
    }

    fun togglePlayPause() {
        val loadedPath = _state.value.loadedFilePath ?: return
        val exo = ensurePlayer()
        if (isCurrentMediaPreview) {
            // Reload the generated main speech after a voice preview
            loadSpeech(
                filePath = loadedPath,
                fallbackDurationMs = _state.value.durationMs,
                speed = _state.value.playbackSpeed,
                autoPlay = true
            )
            return
        }
        if (exo.isPlaying) {
            exo.pause()
        } else {
            if (exo.playbackState == Player.STATE_IDLE || exo.playbackState == Player.STATE_ENDED) {
                exo.prepare()
                if (exo.playbackState == Player.STATE_ENDED) {
                    exo.seekTo(0L)
                }
            }
            exo.play()
        }
    }

    fun stop() {
        stopProgressTicker()
        val exo = exoPlayerOrNull()
        if (isCurrentMediaPreview) {
            exo?.stop()
            isCurrentMediaPreview = false
            _state.update { it.copy(previewingVoiceId = null, isPlaying = false) }
            return
        }
        exo?.pause()
        exo?.seekTo(0L)
        _state.update { it.copy(isPlaying = false, currentPositionMs = 0L) }
    }

    fun pauseIfPlaying() {
        val exo = exoPlayerOrNull() ?: return
        if (exo.isPlaying) {
            exo.pause()
        }
    }

    fun seekTo(positionMs: Long) {
        val exo = exoPlayerOrNull() ?: return
        if (isCurrentMediaPreview) return
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(0L))
        exo.seekTo(clamped)
        _state.update { it.copy(currentPositionMs = clamped) }
    }

    fun setPlaybackSpeed(speed: Float) {
        _state.update { it.copy(playbackSpeed = speed) }
        if (!isCurrentMediaPreview) {
            exoPlayerOrNull()?.setPlaybackSpeed(speed)
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val exo = exoPlayerOrNull()
                if (exo != null && !isCurrentMediaPreview) {
                    val pos = exo.currentPosition.coerceAtLeast(0L)
                    val dur = exo.duration.takeIf { it > 0L } ?: _state.value.durationMs
                    _state.update {
                        it.copy(
                            currentPositionMs = pos.coerceAtMost(dur.coerceAtLeast(pos)),
                            durationMs = dur
                        )
                    }
                }
                delay(100L)
            }
        }
    }

    private fun stopProgressTicker() {
        progressJob?.cancel()
        progressJob = null
    }

    fun release() {
        stopProgressTicker()
        if (isPlayerInitialized) {
            player.removeListener(playerListener)
            player.release()
            isPlayerInitialized = false
        }
        scope.cancel()
    }
}
