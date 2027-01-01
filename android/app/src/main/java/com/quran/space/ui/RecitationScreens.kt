package com.quran.space.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.kyant.backdrop.Backdrop
import com.quran.space.data.RecitationMode
import com.quran.space.data.RecitationUiState
import com.quran.space.data.Reciter
import com.quran.space.data.SurahMeta
import com.quran.space.ui.components.AlQuranIcons
import com.quran.space.ui.components.glassSurface
import com.quran.space.ui.components.jellyClickable
import com.quran.space.ui.components.vellumSurface
import com.quran.space.ui.theme.SpacePalette

private fun formatTimeMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%d:%02d".format(min, sec)
}

@Composable
internal fun RecitationScreen(
    palette: SpacePalette,
    arabicFontFamily: FontFamily,
    surahs: List<SurahMeta>,
    state: RecitationUiState,
    downloadedSurahs: Set<Int>,
    downloadingSurah: Int?,
    onOpenReciterPicker: () -> Unit,
    onSetMode: (RecitationMode) -> Unit,
    onPlaySurah: (Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipPrev: () -> Unit,
    onSkipNext: () -> Unit,
    onCycleSpeed: () -> Unit,
    onCycleRepeat: () -> Unit,
    onDownloadActiveSurah: (Int) -> Unit,
    onFollowSurah: (Int) -> Unit,
    onMinimize: () -> Unit = {},
) {
    val activeSurahNum = state.surahNumber ?: 1
    val activeMeta = remember(surahs, activeSurahNum) {
        surahs.firstOrNull { it.number == activeSurahNum }
    }
    val repeatLabel = when (state.repeatMode) {
        Player.REPEAT_MODE_ONE -> "Repeat One"
        Player.REPEAT_MODE_ALL -> "Auto-play next · Repeat All"
        else -> "Auto-play off"
    }
    val subtitle = when {
        state.error != null -> state.error
        state.isBuffering -> "Buffering…"
        state.mode == RecitationMode.AYAH_BY_AYAH && state.currentAyah != null ->
            "Ayah ${state.currentAyah} of ${state.ayahCount.coerceAtLeast(activeMeta?.ayahCount ?: 1)} · $repeatLabel"
        else -> repeatLabel
    }
    val speedLabel = if (state.playbackSpeed % 1f == 0f) "${state.playbackSpeed.toInt()}×" else "${state.playbackSpeed}×"
    val isActiveDownloaded = activeSurahNum in downloadedSurahs
    val isDownloadingActive = downloadingSurah == activeSurahNum

    val listState = rememberLazyListState()
    val minimizeConnection = remember(listState, onMinimize) {
        var pulledDown = 0f
        var fired = false
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0f) {
                    pulledDown = 0f
                    fired = false
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                val atTop = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
                if (atTop && available.y > 0f && source == NestedScrollSource.UserInput && !fired) {
                    pulledDown += available.y
                    if (pulledDown > 110f) {
                        fired = true
                        pulledDown = 0f
                        onMinimize()
                    }
                }
                return Offset.Zero
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxWidth()
            .nestedScroll(minimizeConnection),
        contentPadding = PaddingValues(top = 4.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "drag_handle") {
            var draggedY by remember { mutableStateOf(0f) }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = { draggedY = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                draggedY += dragAmount
                                if (draggedY > 90f) {
                                    draggedY = -9999f
                                    onMinimize()
                                }
                            },
                        )
                    }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 40.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(palette.divider),
                )
            }
        }
        item(key = "qari_chip") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .vellumSurface(palette, RoundedCornerShape(14.dp), strong = true)
                    .jellyClickable(onClick = onOpenReciterPicker)
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.reciter.nameEn,
                        color = palette.arabicInk,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = listOf(state.reciter.nameAr, state.reciter.style)
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")
                            .ifBlank { state.reciter.modeLabel },
                        color = palette.dimInk,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                AlQuranIcons.ChevronVertical(expanded = false, tint = palette.dimInk, size = 16.dp)
            }
        }

        item(key = "player_card") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .vellumSurface(palette, RoundedCornerShape(22.dp), strong = true)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Active Surah Arabic + English
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = state.surahNameAr.ifBlank { activeMeta?.nameAr.orEmpty() },
                            color = palette.arabicInk,
                            fontFamily = arabicFontFamily,
                            fontSize = 28.sp,
                        )
                    }
                    Text(
                        text = "$activeSurahNum · ${state.surahNameEn.ifBlank { activeMeta?.nameEn ?: "Surah $activeSurahNum" }}",
                        color = palette.englishInk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = subtitle,
                        color = if (state.error != null) palette.accentText else palette.dimInk,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Scrubber
                Column {
                    val dur = state.durationMs.coerceAtLeast(1L)
                    var scrubbingMs by remember { mutableStateOf<Long?>(null) }
                    val shownMs = (scrubbingMs ?: state.positionMs).coerceIn(0L, dur)
                    Slider(
                        value = shownMs.toFloat(),
                        onValueChange = { scrubbingMs = it.toLong() },
                        onValueChangeFinished = {
                            scrubbingMs?.let(onSeekTo)
                            scrubbingMs = null
                        },
                        valueRange = 0f..dur.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = palette.accent,
                            activeTrackColor = palette.accent,
                            inactiveTrackColor = palette.chipBg,
                        ),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(formatTimeMs(shownMs), color = palette.dimInk, fontSize = 10.5.sp)
                        Text(formatTimeMs(state.durationMs), color = palette.dimInk, fontSize = 10.5.sp)
                    }
                }

                // Transport controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(if (state.repeatMode != Player.REPEAT_MODE_OFF) palette.accentSoft else androidx.compose.ui.graphics.Color.Transparent)
                            .jellyClickable(scaleOnPress = true, onClick = onCycleRepeat),
                        contentAlignment = Alignment.Center,
                    ) {
                        AlQuranIcons.Repeat(
                            tint = if (state.repeatMode != Player.REPEAT_MODE_OFF) palette.accentText else palette.dimInk,
                            repeatOne = state.repeatMode == Player.REPEAT_MODE_ONE,
                            size = 16.dp,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .jellyClickable(scaleOnPress = true, onClick = onSkipPrev),
                        contentAlignment = Alignment.Center,
                    ) {
                        AlQuranIcons.SkipPrev(tint = palette.emblemInk, size = 18.dp)
                    }

                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(palette.accentSoft)
                            .border(1.5.dp, palette.accent, CircleShape)
                            .jellyClickable(scaleOnPress = true) {
                                if (state.surahNumber == null) onPlaySurah(activeSurahNum) else onTogglePlayPause()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (state.isPlaying) {
                            AlQuranIcons.Pause(tint = palette.accentText, size = 22.dp)
                        } else {
                            AlQuranIcons.Play(tint = palette.accentText, size = 22.dp)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .jellyClickable(scaleOnPress = true, onClick = onSkipNext),
                        contentAlignment = Alignment.Center,
                    ) {
                        AlQuranIcons.SkipNext(tint = palette.emblemInk, size = 18.dp)
                    }

                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.chipBg)
                            .border(1.dp, palette.divider, CircleShape)
                            .jellyClickable(scaleOnPress = true, onClick = onCycleSpeed)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(speedLabel, color = palette.englishInk, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Follow + Save offline row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.accentSoft)
                            .border(1.dp, palette.accent, CircleShape)
                            .jellyClickable { onFollowSurah(activeSurahNum) }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AlQuranIcons.MushafBook(tint = palette.accentText, size = 15.dp)
                        Text("Follow", color = palette.accentText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    if (state.reciter.supportsFullSurah && state.mode == RecitationMode.FULL_SURAH) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.chipBg)
                                .border(1.dp, palette.glassBorder, CircleShape)
                                .jellyClickable(enabled = downloadingSurah == null) {
                                    onDownloadActiveSurah(activeSurahNum)
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            AlQuranIcons.Download(tint = palette.englishInk, size = 14.dp)
                            Text(
                                text = when {
                                    isDownloadingActive -> "Saving…"
                                    downloadingSurah != null -> "Busy…"
                                    isActiveDownloaded -> "Offline"
                                    else -> "Save offline"
                                },
                                color = palette.englishInk,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }

        item(key = "queue_header") {
            Text(
                text = "SURAH QUEUE",
                color = palette.dimInk,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
                modifier = Modifier.padding(top = 6.dp, start = 4.dp),
            )
        }

        items(surahs, key = { "rec_surah_${it.number}" }) { s ->
            val isActive = state.surahNumber == s.number
            val isOffline = s.number in downloadedSurahs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .vellumSurface(palette, RoundedCornerShape(14.dp), strong = true)
                    .then(
                        if (isActive) {
                            Modifier
                                .background(palette.accentSoft, RoundedCornerShape(14.dp))
                                .border(1.dp, palette.accent, RoundedCornerShape(14.dp))
                        } else {
                            Modifier
                        },
                    )
                    .jellyClickable { onPlaySurah(s.number) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.chipBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = s.number.toString(),
                        color = palette.accentText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.nameEn,
                        color = palette.arabicInk,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = buildString {
                            append("${s.ayahCount} ayahs")
                            if (isOffline) append(" · Offline")
                            if (isActive && state.isPlaying) append(" · Playing")
                        },
                        color = palette.dimInk,
                        fontSize = 11.sp,
                    )
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = s.nameAr,
                        color = palette.emblemInk,
                        fontFamily = arabicFontFamily,
                        fontSize = 17.sp,
                    )
                }
            }
        }
    }
}

@Composable
internal fun RecitationMiniPlayer(
    palette: SpacePalette,
    backdrop: Backdrop,
    glassOpacity: Float,
    glassBlur: Int,
    rimGlow: Boolean,
    state: RecitationUiState,
    onOpenPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val surahNum = state.surahNumber ?: return
    val progress = if (state.durationMs > 0L) (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    Column(
        modifier = modifier
            .fillMaxWidth()
            .glassSurface(palette, RoundedCornerShape(16.dp), opacity = glassOpacity, rimGlow = rimGlow, strong = true, backdrop = backdrop, blurDp = glassBlur)
            .jellyClickable(onClick = onOpenPlayer),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(palette.accentSoft)
                    .border(1.dp, palette.accent, CircleShape)
                    .jellyClickable(scaleOnPress = true, onClick = onTogglePlayPause),
                contentAlignment = Alignment.Center,
            ) {
                if (state.isPlaying) {
                    AlQuranIcons.Pause(tint = palette.accentText, size = 14.dp)
                } else {
                    AlQuranIcons.Play(tint = palette.accentText, size = 14.dp)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = buildString {
                        append("$surahNum · ${state.surahNameEn}")
                        if (state.currentAyah != null) append(" (Ayah ${state.currentAyah})")
                    },
                    color = palette.arabicInk,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = state.reciter.nameEn,
                    color = palette.dimInk,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .jellyClickable(scaleOnPress = true, onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                AlQuranIcons.Close(tint = palette.dimInk, size = 14.dp)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(palette.divider),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(2.dp)
                    .background(palette.accent),
            )
        }
    }
}

@Composable
internal fun ReciterPickerSheet(
    palette: SpacePalette,
    backdrop: Backdrop,
    glassOpacity: Float,
    glassBlur: Int,
    rimGlow: Boolean,
    catalog: List<Reciter>,
    catalogLoading: Boolean,
    selectedReciterId: String,
    onLoadCatalog: () -> Unit,
    onPickReciter: (Reciter) -> Unit,
    onClose: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        if (catalog.size <= 6 && !catalogLoading) onLoadCatalog()
    }
    val q = query.trim().lowercase()
    val filtered = remember(catalog, q) {
        if (q.isEmpty()) catalog
        else catalog.filter {
            it.nameEn.lowercase().contains(q) ||
                it.nameAr.contains(query.trim()) ||
                it.style.lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 420.dp)
            .glassSurface(palette, RoundedCornerShape(24.dp), opacity = glassOpacity, rimGlow = rimGlow, strong = true, backdrop = backdrop, blurDp = glassBlur)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Select Qari (${catalog.size})",
                color = palette.arabicInk,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "Close",
                color = palette.dimInk,
                fontSize = 12.sp,
                modifier = Modifier.jellyClickable(onClick = onClose),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.chipBg)
                .border(1.dp, palette.glassBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp),
        ) {
            if (query.isEmpty()) {
                Text("Search reciters…", color = palette.dimInk, fontSize = 12.5.sp)
            }
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = TextStyle(color = palette.arabicInk, fontSize = 12.5.sp),
                cursorBrush = SolidColor(palette.accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (catalogLoading && catalog.size <= 6) {
            Text("Loading reciters…", color = palette.dimInk, fontSize = 11.5.sp)
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            items(filtered, key = { it.id }) { rec ->
                val isSelected = rec.id == selectedReciterId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) palette.accentSoft else palette.chipBg)
                        .border(1.dp, if (isSelected) palette.accent else palette.divider, RoundedCornerShape(14.dp))
                        .jellyClickable {
                            onPickReciter(rec)
                            onClose()
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = rec.nameEn,
                            color = if (isSelected) palette.accentText else palette.arabicInk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (rec.nameAr.isNotBlank() || rec.style.isNotBlank()) {
                            Text(
                                text = listOf(rec.nameAr, rec.style).filter { it.isNotBlank() }.joinToString(" · "),
                                color = palette.dimInk,
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.chipBg)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = if (isSelected) "Active" else rec.modeLabel,
                            color = if (isSelected) palette.accentText else palette.dimInk,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}
