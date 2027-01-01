package com.quran.space.ui

import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import com.quran.space.ui.components.vellumSurface
import com.quran.space.ui.components.DraggableScrollbar
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.quran.space.ui.components.AlQuranIcons
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quran.space.data.BookmarkPin
import com.quran.space.data.MadaniPackManager
import com.quran.space.data.QuranRepository
import com.quran.space.data.TranslationEdition
import com.quran.space.data.TranslationManager
import com.quran.space.data.SurahAyah
import com.quran.space.data.SurahMeta
import com.quran.space.ui.components.parseTajweed
import com.quran.space.ui.theme.ArabicFont
import com.quran.space.ui.theme.MushafPaper
import com.quran.space.ui.theme.SpacePalette
import com.quran.space.ui.theme.ThemeMode
import com.quran.space.ui.theme.mushafColorsFor
import com.quran.space.ui.theme.toFontFamily
import kotlinx.coroutines.delay

@Composable
internal fun SurahReaderScreen(
    palette: SpacePalette,
    mushafPaper: MushafPaper,
    arabicFontFamily: androidx.compose.ui.text.font.FontFamily,
    surahs: List<SurahMeta>,
    sharedPages: Set<Int>,
    initialSurah: Int,
    initialAyah: Int? = null,
    initialPage: Int? = null,
    followRecitation: Boolean = false,
    followAyah: Int? = null,
    restoreLastPosition: Boolean,
    savedItem: Int,
    savedOffset: Int,
    onPersistLastRead: (surah: Int, itemIndex: Int, scrollOffset: Int) -> Unit,
    onActiveSurahChanged: (Int) -> Unit = {},
    arabicSize: Int,
    translationMode: Boolean,
    translationSize: Int,
    activeTranslations: Set<String>,
    downloadedEditions: List<TranslationEdition>,
    translationManager: TranslationManager,
    tajweedEnabled: Boolean,
    useMadani: Boolean,
    madaniPack: MadaniPackManager,
    quranRepository: QuranRepository,
    bookmarkedKeys: Set<String> = emptySet(),
    bookmarkPins: List<BookmarkPin> = emptyList(),
    onAddBookmarkPin: (BookmarkPin) -> Unit = {},
    onRemoveBookmarkPin: (String) -> Unit = {},
    onToggleBookmark: (surah: Int, ayah: Int, viewMode: String) -> Unit = { _, _, _ -> },
    onPlayFromAyah: (surah: Int, ayah: Int) -> Unit = { _, _ -> },
    onSwipingChanged: (Boolean) -> Unit = {},
) {
    if (surahs.isEmpty()) return
    val haptics = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    val actionScope = androidx.compose.runtime.rememberCoroutineScope()
    var actionTarget by remember { mutableStateOf<Pair<Int, Int>?>(null) } // (surah, ayah) for text/tr view
    var pendingPin by remember { mutableStateOf<BookmarkPin?>(null) }     // Madani long-press anchor pin draft
    var selectedPinId by remember { mutableStateOf<String?>(null) }       // Tapped existing pin (shows Remove)
    val effectiveUseMadani = useMadani && !translationMode
    val readerFontFamily = remember(translationMode, arabicFontFamily) {
        if (translationMode) ArabicFont.SCHEHERAZADE.toFontFamily() else arabicFontFamily
    }
    val activeEditions = remember(downloadedEditions, activeTranslations) {
        downloadedEditions.filter { it.id in activeTranslations }.ifEmpty {
            listOf(translationManager.builtInSahih())
        }
    }
    val paper = mushafColorsFor(mushafPaper, palette)
    val density = LocalDensity.current
    val screenWidthPx = with(density) { (LocalConfiguration.current.screenWidthDp - 44).dp.roundToPx() }.coerceAtLeast(480)
    val isDarkPaper = mushafPaper == MushafPaper.DARK ||
        mushafPaper == MushafPaper.BLACK ||
        (mushafPaper == MushafPaper.AUTO && palette.mode != ThemeMode.LIGHT)
    val pagerInitialIndex = remember(initialSurah, surahs) {
        (surahs.indexOfFirst { it.number == initialSurah }).coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(initialPage = pagerInitialIndex, pageCount = { surahs.size })
    LaunchedEffect(pagerInitialIndex) {
        if (pagerState.currentPage != pagerInitialIndex) {
            pagerState.scrollToPage(pagerInitialIndex)
        }
    }
    val activeMeta = surahs.getOrNull(pagerState.currentPage) ?: return
    LaunchedEffect(activeMeta.number) {
        onActiveSurahChanged(activeMeta.number)
    }

    LaunchedEffect(pagerState.isScrollInProgress) {
        onSwipingChanged(pagerState.isScrollInProgress)
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { onSwipingChanged(false) }
    }

    val isLandscape = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    @Composable
    fun SurahPagerContent(pagerModifier: Modifier) {
        // Reverse layout so swipe LTR (right) goes to NEXT surah, swipe RTL (left) goes to PREVIOUS surah
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            HorizontalPager(
                state = pagerState,
                modifier = pagerModifier,
                pageSpacing = 14.dp,
                beyondViewportPageCount = 1,
            ) { page ->
                val meta = surahs[page]
                val listState = rememberLazyListState()
                var ayahs by remember(meta.number) { mutableStateOf<List<SurahAyah>>(emptyList()) }
                var pages by remember(meta.number) { mutableStateOf<List<Int>>(emptyList()) }
                var highlightedAyah by remember(meta.number, initialSurah, initialAyah) {
                    mutableStateOf(if (meta.number == initialSurah) initialAyah else null)
                }
                var extraTranslations by remember(meta.number) {
                    mutableStateOf<Map<String, Map<Int, String>>>(emptyMap())
                }

                LaunchedEffect(listState.isScrollInProgress, highlightedAyah) {
                    if (highlightedAyah != null && listState.isScrollInProgress) {
                        highlightedAyah = null
                    }
                }

                // Smoothly scroll to the currently playing ayah in Follow mode
                LaunchedEffect(followRecitation, followAyah, ayahs.size) {
                    if (followRecitation && followAyah != null && meta.number == initialSurah && ayahs.isNotEmpty()) {
                        val idx = ayahs.indexOfFirst { it.ayah == followAyah }
                        if (idx >= 0) listState.animateScrollToItem(idx)
                    }
                }

                LaunchedEffect(meta.number, effectiveUseMadani, translationMode, activeTranslations, initialAyah, initialPage) {
                    if (effectiveUseMadani) {
                        pages = quranRepository.getSurahPages(meta.number)
                    } else {
                        ayahs = quranRepository.getSurahArabicAyahs(meta.number)
                    }
                    if (translationMode) {
                        val loaded = mutableMapOf<String, Map<Int, String>>()
                        activeEditions.forEach { ed ->
                            if (!ed.builtIn) {
                                loaded[ed.id] = translationManager.loadSurahTranslations(ed.id, meta.number)
                            }
                        }
                        extraTranslations = loaded
                    }
                    // Scroll to bookmarked Madani page, searched ayah, resume saved position, or start at top
                    if (initialPage != null && meta.number == initialSurah && effectiveUseMadani && pages.isNotEmpty()) {
                        val pageIdx = pages.indexOf(initialPage)
                        if (pageIdx >= 0) listState.scrollToItem(pageIdx, 0) else listState.scrollToItem(0, 0)
                    } else if (initialAyah != null && meta.number == initialSurah && !effectiveUseMadani && ayahs.isNotEmpty()) {
                        val targetIdx = ayahs.indexOfFirst { it.ayah == initialAyah }
                        if (targetIdx >= 0) listState.scrollToItem(targetIdx, 0) else listState.scrollToItem(0, 0)
                    } else if (restoreLastPosition && meta.number == initialSurah && savedItem > 0) {
                        listState.scrollToItem(savedItem, savedOffset)
                    } else {
                        listState.scrollToItem(0, 0)
                    }
                }

                // Start tracking reading position after staying on this surah for 1 minute
                LaunchedEffect(meta.number, pagerState.currentPage) {
                    if (pagerState.currentPage != page) return@LaunchedEffect
                    delay(60_000L)
                    while (true) {
                        onPersistLastRead(
                            meta.number,
                            listState.firstVisibleItemIndex,
                            listState.firstVisibleItemScrollOffset,
                        )
                        delay(5_000L)
                    }
                }

                val isScrollable = listState.canScrollForward || listState.canScrollBackward

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    // Solid Mushaf paper card — hugs exact height & centers ANY surah shorter than screen;
                    // longer surahs fill and scroll top-to-bottom naturally.
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { }
                            .padding(bottom = if (isScrollable) 0.dp else 68.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .wrapContentHeight()
                                .clip(RoundedCornerShape(22.dp))
                                .background(paper.background, RoundedCornerShape(22.dp))
                                .border(1.dp, paper.border, RoundedCornerShape(22.dp))
                                .padding(horizontal = if (effectiveUseMadani) 6.dp else 16.dp, vertical = if (effectiveUseMadani) 12.dp else 18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            if (effectiveUseMadani) {
                                items(pages, key = { "madani_page_${meta.number}_$it" }, contentType = { "madani_page" }) { pageNum ->
                                    val isShared = pageNum in sharedPages
                                    var bmp by remember(pageNum, meta.number, isShared, screenWidthPx) {
                                        mutableStateOf(madaniPack.getCachedBitmap(pageNum, meta.number, isShared, screenWidthPx))
                                    }
                                    LaunchedEffect(pageNum, meta.number, isShared, screenWidthPx) {
                                        if (bmp == null) {
                                            bmp = madaniPack.renderPageBitmap(pageNum, meta.number, isShared, screenWidthPx)
                                        }
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        val rendered = bmp
                                        if (rendered != null) {
                                            val activeMadaniAyah = highlightedAyah ?: if (meta.number == initialSurah) followAyah else null
                                            var ayahPolys by remember(pageNum, meta.number, activeMadaniAyah, isShared) {
                                                mutableStateOf<List<List<Pair<Float, Float>>>>(emptyList())
                                            }
                                            LaunchedEffect(pageNum, meta.number, activeMadaniAyah, isShared) {
                                                ayahPolys = if (activeMadaniAyah != null) {
                                                    madaniPack.loadAyahPolygons(pageNum, meta.number, activeMadaniAyah, isShared)
                                                } else emptyList()
                                            }
                                            val bookmarkedAyahNums = remember(bookmarkedKeys, meta.number) {
                                                bookmarkedKeys.mapNotNull { k ->
                                                    val p = k.split(':')
                                                    if (p.size >= 2 && p[0].toIntOrNull() == meta.number) p[1].toIntOrNull() else null
                                                }.toSet()
                                            }
                                            val pagePins = remember(bookmarkPins, meta.number, pageNum) {
                                                bookmarkPins.filter {
                                                    it.kind == "quran" &&
                                                        it.targetId == meta.number.toString() &&
                                                        it.subId == pageNum &&
                                                        it.viewMode == "madani"
                                                }
                                            }
                                            var boxSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
                                            // Full-width zoom in BOTH portrait and landscape so Arabic is large & easy to read
                                            Box(
                                                modifier = Modifier.fillMaxWidth(),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .onSizeChanged { boxSize = it }
                                                        .pointerInput(pageNum, meta.number) {
                                                            detectTapGestures(
                                                                onTap = {
                                                                    pendingPin = null
                                                                    selectedPinId = null
                                                                },
                                                                onLongPress = { offset ->
                                                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                                                    val nx = (offset.x / w).coerceIn(0.04f, 0.96f)
                                                                    val ny = (offset.y / h).coerceIn(0.04f, 0.96f)
                                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                    selectedPinId = null
                                                                    pendingPin = BookmarkPin(
                                                                        id = "q_${meta.number}_${pageNum}_${System.currentTimeMillis()}",
                                                                        kind = "quran",
                                                                        targetId = meta.number.toString(),
                                                                        label = "${meta.number} · ${meta.nameEn}",
                                                                        subId = pageNum,
                                                                        nx = nx,
                                                                        ny = ny,
                                                                        viewMode = "madani",
                                                                    )
                                                                },
                                                            )
                                                        },
                                                ) {
                                                    Image(
                                                        bitmap = rendered.asImageBitmap(),
                                                        contentDescription = "Madani 1441H page $pageNum",
                                                        contentScale = ContentScale.FillWidth,
                                                        colorFilter = ColorFilter.tint(paper.ink),
                                                        modifier = Modifier.fillMaxWidth(),
                                                    )
                                                    // Saved Nuqṭah Diamond anchor pins at exact normalized positions
                                                    if (boxSize.width > 0 && boxSize.height > 0) {
                                                        pagePins.forEach { pin ->
                                                            val px = (pin.nx * boxSize.width).toInt()
                                                            val py = (pin.ny * boxSize.height).toInt()
                                                            val halfPin = with(density) { 10.dp.roundToPx() }
                                                            Box(
                                                                modifier = Modifier
                                                                    .offset { androidx.compose.ui.unit.IntOffset(px - halfPin, py - halfPin) }
                                                                    .clickable {
                                                                        pendingPin = null
                                                                        selectedPinId = if (selectedPinId == pin.id) null else pin.id
                                                                    },
                                                            ) {
                                                                AlQuranIcons.NuqtahPin(
                                                                    fillColor = palette.accent,
                                                                    ringColor = paper.background,
                                                                    size = 20.dp,
                                                                )
                                                            }
                                                            if (selectedPinId == pin.id) {
                                                                val pillX = (px - with(density) { 52.dp.roundToPx() })
                                                                    .coerceIn(8, (boxSize.width - with(density) { 112.dp.roundToPx() }).coerceAtLeast(8))
                                                                val pillY = (py - with(density) { 46.dp.roundToPx() }).coerceAtLeast(8)
                                                                Row(
                                                                    modifier = Modifier
                                                                        .offset { androidx.compose.ui.unit.IntOffset(pillX, pillY) }
                                                                        .clip(CircleShape)
                                                                        .background(palette.readerSolid)
                                                                        .border(1.dp, palette.accent, CircleShape)
                                                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                                ) {
                                                                    Text(
                                                                        text = "Remove",
                                                                        color = palette.accentText,
                                                                        fontSize = 11.sp,
                                                                        fontWeight = FontWeight.SemiBold,
                                                                        modifier = Modifier.clickable {
                                                                            onRemoveBookmarkPin(pin.id)
                                                                            selectedPinId = null
                                                                        },
                                                                    )
                                                                    AlQuranIcons.Close(
                                                                        tint = palette.dimInk,
                                                                        size = 11.dp,
                                                                        modifier = Modifier.clickable { selectedPinId = null },
                                                                    )
                                                                }
                                                            }
                                                        }
                                                        // Pending draft pin + floating pill right above pressed location
                                                        pendingPin?.takeIf { it.targetId == meta.number.toString() && it.subId == pageNum }?.let { draft ->
                                                            val dx = (draft.nx * boxSize.width).toInt()
                                                            val dy = (draft.ny * boxSize.height).toInt()
                                                            val halfPin = with(density) { 10.dp.roundToPx() }
                                                            Box(
                                                                modifier = Modifier.offset {
                                                                    androidx.compose.ui.unit.IntOffset(dx - halfPin, dy - halfPin)
                                                                },
                                                            ) {
                                                                AlQuranIcons.NuqtahPin(
                                                                    fillColor = palette.accent.copy(alpha = 0.7f),
                                                                    ringColor = paper.background,
                                                                    size = 20.dp,
                                                                )
                                                            }
                                                            val pillW = with(density) { 150.dp.roundToPx() }
                                                            val pillX = (dx - pillW / 2).coerceIn(8, (boxSize.width - pillW - 8).coerceAtLeast(8))
                                                            val pillY = (dy - with(density) { 50.dp.roundToPx() }).coerceAtLeast(8)
                                                            Row(
                                                                modifier = Modifier
                                                                    .offset { androidx.compose.ui.unit.IntOffset(pillX, pillY) }
                                                                    .clip(CircleShape)
                                                                    .background(palette.readerSolid)
                                                                    .border(1.dp, palette.accent, CircleShape)
                                                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                            ) {
                                                                Text(
                                                                    text = "p. $pageNum",
                                                                    color = palette.dimInk,
                                                                    fontSize = 10.5.sp,
                                                                )
                                                                Text(
                                                                    text = "Save Pin",
                                                                    color = palette.accentText,
                                                                    fontSize = 11.sp,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    modifier = Modifier
                                                                        .clip(CircleShape)
                                                                        .background(palette.accentSoft)
                                                                        .clickable {
                                                                            onAddBookmarkPin(draft)
                                                                            pendingPin = null
                                                                        }
                                                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                                                )
                                                                AlQuranIcons.Close(
                                                                    tint = palette.dimInk,
                                                                    size = 11.dp,
                                                                    modifier = Modifier.clickable { pendingPin = null },
                                                                )
                                                            }
                                                        }
                                                    }
                                                    if (ayahPolys.isNotEmpty()) {
                                                        val washColor = palette.accent.copy(
                                                            alpha = if (palette.mode == ThemeMode.LIGHT) 0.16f else 0.22f,
                                                        )
                                                        Canvas(modifier = Modifier.matchParentSize()) {
                                                            val w = size.width
                                                            val h = size.height
                                                            val cornerPx = 10.dp.toPx()
                                                            val paint = android.graphics.Paint().apply {
                                                                isAntiAlias = true
                                                                style = android.graphics.Paint.Style.FILL
                                                                color = washColor.toArgb()
                                                                pathEffect = android.graphics.CornerPathEffect(cornerPx)
                                                            }
                                                            drawContext.canvas.nativeCanvas.let { nc ->
                                                                ayahPolys.forEach { pts ->
                                                                    if (pts.size >= 3) {
                                                                        val p = android.graphics.Path()
                                                                        p.moveTo(pts[0].first * w, pts[0].second * h)
                                                                        for (k in 1 until pts.size) {
                                                                            p.lineTo(pts[k].first * w, pts[k].second * h)
                                                                        }
                                                                        p.close()
                                                                        nc.drawPath(p, paint)
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            Box(
                                                modifier = Modifier.fillMaxWidth().height(if (isShared) 190.dp else 380.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text("Page $pageNum", color = paper.metaInk, fontSize = 12.sp)
                                            }
                                        }
                                        if (pageNum != pages.lastOrNull()) {
                                            HorizontalDivider(color = paper.divider)
                                        }
                                    }
                                }
                                if (isScrollable) {
                                    item(key = "surah_bottom_pad") { Spacer(Modifier.height(92.dp)) }
                                }
                                return@LazyColumn
                            }

                        // Show Bismillah as an unnumbered opening header for every surah except Al-Faatiha (1) and At-Tawbah (9)
                        if (meta.number != 1 && meta.number != 9) {
                            item(key = "bis_${meta.number}", contentType = "bismillah") {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Text(
                                            text = QuranRepository.BISMILLAH_PREFIX.trim(),
                                            color = paper.ink,
                                            fontFamily = readerFontFamily,
                                            fontSize = (arabicSize * 0.94f).sp,
                                            lineHeight = (arabicSize * 1.95f).sp,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                    HorizontalDivider(color = paper.divider)
                                }
                            }
                        }

                        items(ayahs, key = { it.key }, contentType = { "ayah_row" }) { a ->
                            val cleanText = remember(a.arabicUthmani, meta.number, a.ayah) {
                                val withoutBis = if (
                                    meta.number != 1 &&
                                    meta.number != 9 &&
                                    a.ayah == 1 &&
                                    a.arabicUthmani.startsWith(QuranRepository.BISMILLAH_PREFIX)
                                ) {
                                    a.arabicUthmani.removePrefix(QuranRepository.BISMILLAH_PREFIX).trim()
                                } else {
                                    a.arabicUthmani
                                }
                                // Strip decorative Rub-el-Hizb print marker (U+06DE); preserve tajwid silent zero (U+06DF)
                                withoutBis.replace("\u06DE", "").replace("  ", " ").trim()
                            }
                            val displayText = remember(a.tajweedText, cleanText, meta.number, a.ayah, tajweedEnabled, isDarkPaper) {
                                if (tajweedEnabled && a.tajweedText.isNotEmpty()) {
                                    val stripped = if (meta.number != 1 && meta.number != 9 && a.ayah == 1) {
                                        // Strip tagged Bismillah prefix (first 4 words in quran-tajweed)
                                        a.tajweedText.split(" ", limit = 5).let { parts ->
                                            if (parts.size >= 5) parts[4].trim() else a.tajweedText
                                        }
                                    } else {
                                        a.tajweedText
                                    }
                                    parseTajweed(stripped, isDarkPaper = isDarkPaper)
                                } else {
                                    AnnotatedString(cleanText)
                                }
                            }
                            // Separate right-margin ayah number column keeps pure RTL Arabic shaping intact
                            // and prevents waqf marks (قلى/صلى/ج) from ever colliding with ﴿N﴾.
                            val isHighlightedAyah = highlightedAyah != null && a.ayah == highlightedAyah
                            val isFollowAyah = followRecitation && followAyah != null && a.ayah == followAyah && meta.number == initialSurah
                            val pourAlpha = remember(a.key) { androidx.compose.animation.core.Animatable(0f) }
                            LaunchedEffect(isHighlightedAyah, isFollowAyah) {
                                if (isHighlightedAyah || isFollowAyah) {
                                    pourAlpha.animateTo(
                                        if (isHighlightedAyah) 1f else 0.65f,
                                        tween(durationMillis = if (isFollowAyah) 360 else 280, easing = androidx.compose.animation.core.CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
                                    )
                                } else {
                                    pourAlpha.animateTo(
                                        0f,
                                        tween(durationMillis = 280, easing = androidx.compose.animation.core.CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
                                    )
                                }
                            }
                            val bmPrefix = "${meta.number}:${a.ayah}"
                            val isBookmarked = bookmarkedKeys.any { it == bmPrefix || it.startsWith("$bmPrefix:") }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (isBookmarked) Modifier.background(
                                            palette.accent.copy(alpha = if (palette.mode == ThemeMode.LIGHT) 0.08f else 0.12f),
                                            RoundedCornerShape(10.dp),
                                        ) else Modifier
                                    )
                                    .combinedClickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { if (isHighlightedAyah) highlightedAyah = null },
                                        onLongClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            actionTarget = meta.number to a.ayah
                                        },
                                    )
                                    .drawBehind {
                                        val alpha = pourAlpha.value
                                        if (alpha > 0.005f) {
                                            val bleedX = 12.dp.toPx()
                                            val bleedY = 6.dp.toPx()
                                            val rx = size.width * 0.5f + bleedX
                                            val ry = size.height * 0.5f + bleedY
                                            val cx = size.width * 0.5f
                                            val cy = size.height * 0.48f
                                            val isLightMode = palette.mode == ThemeMode.LIGHT
                                            val centerCol = if (isLightMode) {
                                                palette.accent.copy(alpha = 0.34f * alpha)
                                            } else {
                                                palette.accent.copy(alpha = 0.30f * alpha)
                                            }
                                            val midCol = palette.accent.copy(alpha = (if (isLightMode) 0.22f else 0.18f) * alpha)
                                            val edgeCol = palette.accent.copy(alpha = 0.08f * alpha)
                                            val cr = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx())
                                            val tl = Offset(-bleedX, -bleedY)
                                            val sz = androidx.compose.ui.geometry.Size(size.width + bleedX * 2f, size.height + bleedY * 2f)
                                            drawRoundRect(
                                                brush = androidx.compose.ui.graphics.Brush.radialGradient(
                                                    colorStops = arrayOf(
                                                        0.0f to centerCol,
                                                        0.55f to midCol,
                                                        1.0f to edgeCol,
                                                    ),
                                                    center = Offset(cx, cy),
                                                    radius = maxOf(rx, ry),
                                                ),
                                                topLeft = tl,
                                                size = sz,
                                                cornerRadius = cr,
                                            )
                                            drawRoundRect(
                                                color = palette.accent.copy(alpha = 0.55f * alpha),
                                                topLeft = tl,
                                                size = sz,
                                                cornerRadius = cr,
                                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx()),
                                            )
                                        }
                                    },
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Text(
                                            text = displayText,
                                            color = paper.ink,
                                            fontFamily = readerFontFamily,
                                            fontSize = arabicSize.sp,
                                            // Generous line height prevents tall diacritics (shadda/maddah/kasra) from colliding
                                            lineHeight = (arabicSize * 2.15f).sp,
                                            textAlign = TextAlign.Right,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .width(44.dp)
                                            .padding(top = (arabicSize * 0.34f).dp),
                                        contentAlignment = Alignment.TopCenter,
                                    ) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                text = "\uFD3E${a.ayah}\uFD3F",
                                                color = paper.badgeInk,
                                                fontFamily = readerFontFamily,
                                                fontSize = (arabicSize * 0.62f).coerceIn(13f, 18f).sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                                if (translationMode) {
                                    val showLabels = activeEditions.size > 1
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        activeEditions.forEach { ed ->
                                            val trText = if (ed.builtIn) {
                                                a.englishSahih
                                            } else {
                                                extraTranslations[ed.id]?.get(a.ayah).orEmpty()
                                            }
                                            if (trText.isNotBlank()) {
                                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    if (showLabels) {
                                                        Text(
                                                            text = ed.shortLabel.uppercase(),
                                                            color = paper.metaInk,
                                                            fontSize = 9.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            letterSpacing = 0.6.sp,
                                                        )
                                                    }
                                                    Text(
                                                        text = trText,
                                                        color = paper.ink.copy(alpha = 0.86f),
                                                        fontSize = translationSize.sp,
                                                        lineHeight = (translationSize * 1.50f).sp,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                if (a.ayah != ayahs.lastOrNull()?.ayah) {
                                    HorizontalDivider(color = paper.divider)
                                }
                            }
                        }
                        if (isScrollable) {
                            item(key = "surah_bottom_pad") { Spacer(Modifier.height(92.dp)) }
                        }
                    }
                        DraggableScrollbar(
                            listState = listState,
                            thumbColor = paper.badgeInk,
                            activeThumbColor = paper.ink,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(top = 16.dp, bottom = 84.dp, end = 2.dp),
                        )
                    }
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    if (isLandscape) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(end = 52.dp), // reserve space for Right thumb rail
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Left Rail (from Portrait Top): narrow, centered, clears camera cutout via root safeDrawing
            Column(
                modifier = Modifier
                    .width(76.dp)
                    .fillMaxHeight()
                    .vellumSurface(palette, RoundedCornerShape(14.dp), strong = true)
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = activeMeta.nameAr,
                        color = palette.arabicInk,
                        fontFamily = arabicFontFamily,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${activeMeta.number}. ${activeMeta.nameEn}",
                    color = palette.arabicInk,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${activeMeta.revelationLabel}\n${activeMeta.ayahCount} ayahs\n${activeMeta.juzSpanLabel}",
                    color = palette.dimInk,
                    fontSize = 8.5.sp,
                    lineHeight = 11.5.sp,
                    textAlign = TextAlign.Center,
                )
            }
            // Center Stage: max-zoom single Mushaf page (Option A)
            SurahPagerContent(Modifier.weight(1f).fillMaxHeight())
        }
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            // Surah metadata header over dark Space sky — keeps the paper card 100% exclusive to Mushaf text
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 12.dp, start = 4.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "${activeMeta.number}. ${activeMeta.nameEn}",
                        color = palette.arabicInk,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${activeMeta.revelationLabel} · ${activeMeta.ayahCount} ayahs · ${activeMeta.juzSpanLabel}",
                        color = palette.dimInk,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = activeMeta.nameAr,
                        color = palette.arabicInk,
                        fontFamily = arabicFontFamily,
                        fontSize = 22.sp,
                    )
                }
            }
            SurahPagerContent(Modifier.fillMaxSize())
        }
    }
    actionTarget?.let { (sNum, aNum) ->
        val bmPrefix = "$sNum:$aNum"
        val isSaved = bookmarkedKeys.any { it == bmPrefix || it.startsWith("$bmPrefix:") }
        val currentViewMode = when {
            translationMode -> "tr"
            effectiveUseMadani -> "madani"
            else -> "text"
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 86.dp)
                .clip(CircleShape)
                .vellumSurface(palette, CircleShape, strong = true)
                .border(1.dp, palette.accent.copy(alpha = 0.65f), CircleShape)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "$sNum:$aNum",
                color = palette.dimInk,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
            // Bookmark toggle
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isSaved) palette.accentSoft else Color.Transparent)
                    .clickable {
                        onToggleBookmark(sNum, aNum, currentViewMode)
                        actionTarget = null
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AlQuranIcons.Bookmark(
                    filled = isSaved,
                    tint = if (isSaved) palette.accentText else palette.arabicInk,
                    size = 14.dp,
                )
                Text(
                    text = if (isSaved) "Saved" else "Save",
                    color = if (isSaved) palette.accentText else palette.arabicInk,
                    fontSize = 11.sp,
                )
            }
            // Copy Arabic text
            Text(
                text = "Copy",
                color = palette.arabicInk,
                fontSize = 11.sp,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable {
                        actionScope.launch {
                            val txt = quranRepository.getSurahArabicAyahs(sNum)
                                .firstOrNull { it.ayah == aNum }
                                ?.arabicUthmani
                                .orEmpty()
                            if (txt.isNotBlank()) clipboard.setText(AnnotatedString(txt))
                        }
                        actionTarget = null
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
            // Play from here
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(palette.accentSoft)
                    .clickable {
                        onPlayFromAyah(sNum, aNum)
                        actionTarget = null
                    },
                contentAlignment = Alignment.Center,
            ) {
                AlQuranIcons.Play(tint = palette.accentText, size = 12.dp)
            }
            // Dismiss
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .clickable { actionTarget = null },
                contentAlignment = Alignment.Center,
            ) {
                AlQuranIcons.Close(tint = palette.dimInk, size = 11.dp)
            }
        }
    }
    }
}

