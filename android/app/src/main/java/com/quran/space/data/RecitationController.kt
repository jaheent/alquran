package com.quran.space.data

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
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

data class RecitationUiState(
    val reciter: Reciter = RecitationRepository.FEATURED.first(),
    val mode: RecitationMode = RecitationMode.FULL_SURAH,
    val surahNumber: Int? = null,
    val surahNameEn: String = "",
    val surahNameAr: String = "",
    val ayahCount: Int = 0,
    val currentAyah: Int? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val repeatMode: Int = Player.REPEAT_MODE_ALL,
    val error: String? = null,
)

/**
 * UI-facing controller wrapping MediaController -> RecitationService.
 * Supports both Full-Surah MP3 and Ayah-by-Ayah playlist playback with auto-advance.
 */
class RecitationController(
    context: Context,
    private val repository: RecitationRepository,
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var pendingPlay: (() -> Unit)? = null
    private var tickerJob: Job? = null
    private var currentSurahs: List<SurahMeta> = emptyList()

    private val _state = MutableStateFlow(RecitationUiState())
    val state: StateFlow<RecitationUiState> = _state.asStateFlow()

    init {
        connect()
    }

    private fun connect() {
        val token = SessionToken(appContext, ComponentName(appContext, RecitationService::class.java))
        val future = MediaController.Builder(appContext, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                val mc = runCatching { future.get() }.getOrNull() ?: return@addListener
                controller = mc
                if (mc.mediaItemCount > 0) {
                    val extras = mc.currentMediaItem?.mediaMetadata?.extras
                    val sNum = extras?.getInt("surah", 0)?.takeIf { it > 0 }
                    val ayah = extras?.getInt("ayah", 0)?.takeIf { it > 0 }
                    val meta = sNum?.let { n -> currentSurahs.firstOrNull { it.number == n } }
                    val fallbackTitle = mc.currentMediaItem?.mediaMetadata?.title?.toString()
                        ?.substringBefore(" · Ayah ")
                        ?.substringAfter(". ")
                        .orEmpty()
                    _state.update {
                        it.copy(
                            surahNumber = sNum ?: it.surahNumber,
                            surahNameEn = meta?.nameEn ?: it.surahNameEn.ifBlank { fallbackTitle },
                            surahNameAr = meta?.nameAr ?: it.surahNameAr,
                            ayahCount = meta?.ayahCount ?: it.ayahCount,
                            currentAyah = ayah,
                            isPlaying = mc.isPlaying,
                            isBuffering = mc.playbackState == Player.STATE_BUFFERING,
                            positionMs = mc.currentPosition.coerceAtLeast(0L),
                            durationMs = mc.duration.coerceAtLeast(0L),
                            repeatMode = mc.repeatMode,
                            playbackSpeed = mc.playbackParameters.speed,
                        )
                    }
                } else {
                    mc.repeatMode = _state.value.repeatMode
                    mc.setPlaybackSpeed(_state.value.playbackSpeed)
                }
                mc.addListener(playerListener)
                startTicker()
                val queued = pendingPlay
                pendingPlay = null
                queued?.invoke()
            },
            ContextCompat.getMainExecutor(appContext),
        )
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying, error = null) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _state.update {
                it.copy(
                    isBuffering = playbackState == Player.STATE_BUFFERING,
                    durationMs = controller?.duration?.coerceAtLeast(0L) ?: 0L,
                )
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val extras = mediaItem?.mediaMetadata?.extras ?: return
            val sNum = extras.getInt("surah", 0).takeIf { it > 0 } ?: return
            val ayah = extras.getInt("ayah", 0).takeIf { it > 0 }
            val meta = currentSurahs.firstOrNull { it.number == sNum }
            _state.update {
                it.copy(
                    surahNumber = sNum,
                    surahNameEn = meta?.nameEn ?: it.surahNameEn,
                    surahNameAr = meta?.nameAr ?: it.surahNameAr,
                    ayahCount = meta?.ayahCount ?: it.ayahCount,
                    currentAyah = ayah,
                    positionMs = 0L,
                    durationMs = controller?.duration?.coerceAtLeast(0L) ?: 0L,
                )
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    error = "Stream unavailable. Check connection or try another Qari.",
                )
            }
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                val mc = controller
                if (mc != null && mc.isPlaying && _state.value.surahNumber != null) {
                    _state.update {
                        it.copy(
                            positionMs = mc.currentPosition.coerceAtLeast(0L),
                            durationMs = mc.duration.coerceAtLeast(0L),
                        )
                    }
                }
                delay(350L)
            }
        }
    }

    fun selectReciter(reciter: Reciter) {
        val currentMode = _state.value.mode
        val resolvedMode = when {
            currentMode == RecitationMode.FULL_SURAH && reciter.supportsFullSurah -> RecitationMode.FULL_SURAH
            currentMode == RecitationMode.AYAH_BY_AYAH && reciter.supportsAyahByAyah -> RecitationMode.AYAH_BY_AYAH
            reciter.supportsFullSurah -> RecitationMode.FULL_SURAH
            else -> RecitationMode.AYAH_BY_AYAH
        }
        _state.update { it.copy(reciter = reciter, mode = resolvedMode, error = null) }
    }

    fun setMode(mode: RecitationMode) {
        val rec = _state.value.reciter
        if (mode == RecitationMode.FULL_SURAH && !rec.supportsFullSurah) return
        if (mode == RecitationMode.AYAH_BY_AYAH && !rec.supportsAyahByAyah) return
        _state.update { it.copy(mode = mode, error = null) }
        val activeSurah = _state.value.surahNumber
        if (activeSurah != null && currentSurahs.isNotEmpty()) {
            playSurah(activeSurah, currentSurahs, modeOverride = mode)
        }
    }

    fun playSurah(
        surahNumber: Int,
        surahs: List<SurahMeta>,
        startAyah: Int = 1,
        modeOverride: RecitationMode? = null,
    ) {
        currentSurahs = surahs
        val mc = controller
        if (mc == null) {
            pendingPlay = { playSurah(surahNumber, surahs, startAyah, modeOverride) }
            _state.update { it.copy(isBuffering = true, error = null) }
            return
        }
        val rec = _state.value.reciter
        val mode = modeOverride ?: _state.value.mode
        val meta = surahs.firstOrNull { it.number == surahNumber } ?: return

        val items = if (mode == RecitationMode.AYAH_BY_AYAH && rec.supportsAyahByAyah) {
            val baseOffset = RecitationRepository.SURAH_GLOBAL_AYAH_START.getOrElse(surahNumber) { 1 }
            (1..meta.ayahCount).mapNotNull { ayah ->
                val uri = repository.ayahPlayableUri(rec, baseOffset + ayah - 1) ?: return@mapNotNull null
                val extras = Bundle().apply {
                    putInt("surah", surahNumber)
                    putInt("ayah", ayah)
                }
                MediaItem.Builder()
                    .setUri(uri)
                    .setMediaId("${rec.id}_${surahNumber}_$ayah")
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle("${meta.number}. ${meta.nameEn} · Ayah $ayah")
                            .setArtist(rec.nameEn)
                            .setExtras(extras)
                            .build(),
                    )
                    .build()
            }
        } else {
            surahs.mapNotNull { s ->
                val uri = repository.surahPlayableUri(rec, s.number) ?: return@mapNotNull null
                val extras = Bundle().apply {
                    putInt("surah", s.number)
                    putInt("ayah", 0)
                }
                MediaItem.Builder()
                    .setUri(uri)
                    .setMediaId("${rec.id}_${s.number}")
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle("${s.number}. ${s.nameEn}")
                            .setArtist(rec.nameEn)
                            .setExtras(extras)
                            .build(),
                    )
                    .build()
            }
        }

        if (items.isEmpty()) {
            _state.update { it.copy(error = "No audio available for this Qari and mode.") }
            return
        }

        val startIndex = if (mode == RecitationMode.AYAH_BY_AYAH && rec.supportsAyahByAyah) {
            (startAyah - 1).coerceIn(0, items.lastIndex)
        } else {
            items.indexOfFirst { it.mediaId == "${rec.id}_$surahNumber" }.coerceIn(0, items.lastIndex)
        }

        mc.setMediaItems(items, startIndex, 0L)
        mc.prepare()
        mc.play()

        _state.update {
            it.copy(
                mode = if (mode == RecitationMode.AYAH_BY_AYAH && rec.supportsAyahByAyah) RecitationMode.AYAH_BY_AYAH else RecitationMode.FULL_SURAH,
                surahNumber = surahNumber,
                surahNameEn = meta.nameEn,
                surahNameAr = meta.nameAr,
                ayahCount = meta.ayahCount,
                currentAyah = if (mode == RecitationMode.AYAH_BY_AYAH && rec.supportsAyahByAyah) startAyah else null,
                isPlaying = true,
                error = null,
            )
        }
    }

    fun togglePlayPause() {
        val mc = controller ?: return
        if (mc.isPlaying) mc.pause() else mc.play()
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceAtLeast(0L))
        _state.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun skipNext() {
        controller?.seekToNextMediaItem()
    }

    fun skipPrev() {
        controller?.seekToPreviousMediaItem()
    }

    fun cycleSpeed() {
        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f)
        val idx = speeds.indexOfFirst { kotlin.math.abs(it - _state.value.playbackSpeed) < 0.05f }
        val next = speeds[(idx + 1) % speeds.size]
        controller?.setPlaybackSpeed(next)
        _state.update { it.copy(playbackSpeed = next) }
    }

    fun cycleRepeat() {
        val next = when (_state.value.repeatMode) {
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_OFF
            else -> Player.REPEAT_MODE_ALL
        }
        controller?.repeatMode = next
        _state.update { it.copy(repeatMode = next) }
    }

    fun stopAndClear() {
        controller?.stop()
        controller?.clearMediaItems()
        _state.update {
            it.copy(
                surahNumber = null,
                currentAyah = null,
                isPlaying = false,
                isBuffering = false,
                positionMs = 0L,
                durationMs = 0L,
                error = null,
            )
        }
    }

    fun release() {
        pendingPlay = null
        tickerJob?.cancel()
        scope.cancel()
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
    }
}
