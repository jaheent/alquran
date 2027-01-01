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
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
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
    private var activeTimings: List<AyahTiming> = emptyList()
    private var activeTimingsKey: String = ""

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
                val curState = _state.value
                val sNum = curState.surahNumber
                if (mc != null && mc.isPlaying && sNum != null) {
                    val pos = mc.currentPosition.coerceAtLeast(0L)
                    val dur = mc.duration.coerceAtLeast(0L)
                    val key = "${curState.reciter.id}:$sNum"
                    if (curState.mode == RecitationMode.FULL_SURAH && key != activeTimingsKey) {
                        activeTimingsKey = key
                        activeTimings = repository.loadSurahTimings(curState.reciter.id, sNum)
                    }
                    val trackedAyah = if (curState.mode == RecitationMode.FULL_SURAH && activeTimings.isNotEmpty()) {
                        activeTimings.lastOrNull { pos >= it.fromMs && pos < it.toMs }?.ayah
                            ?: activeTimings.lastOrNull { pos >= it.fromMs }?.ayah
                            ?: curState.currentAyah
                    } else {
                        curState.currentAyah
                    }
                    _state.update {
                        it.copy(
                            positionMs = pos,
                            durationMs = dur,
                            currentAyah = trackedAyah,
                        )
                    }
                }
                delay(160L)
            }
        }
    }

    fun selectReciter(reciter: Reciter) {
        activeTimings = emptyList()
        activeTimingsKey = ""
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
            // Respect REPEAT_MODE_OFF: only queue the active surah so playback stops cleanly at its end.
            val targetSurahs = if (_state.value.repeatMode == Player.REPEAT_MODE_OFF) listOf(meta) else surahs
            targetSurahs.mapNotNull { s ->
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
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    error = "Not downloaded yet. Open Settings → Recitation to download offline.",
                )
            }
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
        val mc = controller
        val prev = _state.value.repeatMode
        val next = when (prev) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ONE
            Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_ALL
            else -> Player.REPEAT_MODE_OFF
        }
        mc?.repeatMode = next
        _state.update { it.copy(repeatMode = next) }

        // Mutate the queue IN PLACE (never setMediaItems/prepare) so audio never glitches.
        val activeSurah = _state.value.surahNumber
        if (mc == null || activeSurah == null || currentSurahs.isEmpty() || _state.value.mode != RecitationMode.FULL_SURAH) {
            return
        }
        val rec = _state.value.reciter
        val curIndex = mc.currentMediaItemIndex
        val buildItem: (SurahMeta) -> MediaItem? = { s ->
            repository.surahPlayableUri(rec, s.number)?.let { uri ->
                MediaItem.Builder()
                    .setUri(uri)
                    .setMediaId("${rec.id}_${s.number}")
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle("${s.number}. ${s.nameEn}")
                            .setArtist(rec.nameEn)
                            .setExtras(Bundle().apply { putInt("surah", s.number); putInt("ayah", 0) })
                            .build(),
                    )
                    .build()
            }
        }

        if (next == Player.REPEAT_MODE_ALL && mc.mediaItemCount == 1) {
            val allPos = currentSurahs.indexOfFirst { it.number == activeSurah }
            if (allPos >= 0) {
                val before = currentSurahs.take(allPos).mapNotNull(buildItem)
                val after = currentSurahs.drop(allPos + 1).mapNotNull(buildItem)
                if (after.isNotEmpty()) mc.addMediaItems(curIndex + 1, after)
                if (before.isNotEmpty()) mc.addMediaItems(0, before)
            }
        } else if (next == Player.REPEAT_MODE_OFF && mc.mediaItemCount > 1) {
            val count = mc.mediaItemCount
            if (curIndex + 1 < count) mc.removeMediaItems(curIndex + 1, count)
            if (curIndex > 0) mc.removeMediaItems(0, curIndex)
        }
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

    fun clearError() {
        _state.update { it.copy(error = null) }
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
