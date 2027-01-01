package com.quran.space.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.quran.space.data.Hadith
import com.quran.space.data.HadithBook
import com.quran.space.data.HadithCollection
import com.quran.space.data.BookmarkPin
import com.quran.space.data.HadithRepository
import com.quran.space.data.HadithTranslationEdition
import com.quran.space.data.HadithTranslationManager
import com.quran.space.ui.components.AlQuranIcons
import com.quran.space.ui.components.DraggableScrollbar
import com.quran.space.ui.components.glassSurface
import com.quran.space.ui.components.jellyClickable
import com.quran.space.ui.components.vellumSurface
import com.quran.space.ui.theme.SpacePalette
import com.quran.space.ui.theme.ThemeMode

@Composable
internal fun HadithCollectionsScreen(
    palette: SpacePalette,
    arabicFontFamily: FontFamily,
    collections: List<HadithCollection>,
    hadithInstalled: Boolean,
    hadithDownloading: Boolean,
    hadithDownloadedBytes: Long,
    hadithTotalBytes: Long,
    hadithError: String?,
    onDownloadHadith: () -> Unit,
    onPickCollection: (String) -> Unit,
) {
    val silver = palette.emblemInk
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Text(
                text = "الحديث",
                color = silver.copy(alpha = 0.85f),
                fontFamily = arabicFontFamily,
                fontSize = 24.sp,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Collections",
            color = palette.dimInk,
            fontSize = 13.sp,
            modifier = Modifier.padding(bottom = 26.dp),
        )

        if (!hadithInstalled) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .vellumSurface(palette, RoundedCornerShape(20.dp), strong = true)
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Sahih al-Bukhari & Sahih Muslim",
                    color = palette.arabicInk,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = HadithRepository.PACK_SIZE_LABEL,
                    color = palette.dimInk,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                )
                if (hadithDownloading) {
                    if (hadithTotalBytes > 0L) {
                        val frac = (hadithDownloadedBytes.toFloat() / hadithTotalBytes.toFloat()).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { frac },
                            color = palette.accent,
                            trackColor = palette.divider,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = "${(frac * 100).toInt()}%",
                            color = palette.accentText,
                            fontSize = 11.5.sp,
                        )
                    } else {
                        LinearProgressIndicator(
                            color = palette.accent,
                            trackColor = palette.divider,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = "Downloading…",
                            color = palette.accentText,
                            fontSize = 11.5.sp,
                        )
                    }
                } else {
                    if (hadithError != null) {
                        Text(
                            text = hadithError,
                            color = palette.arabicInk,
                            fontSize = 11.5.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.accentSoft)
                            .border(1.dp, palette.accent, RoundedCornerShape(999.dp))
                            .jellyClickable(onClick = onDownloadHadith)
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = if (hadithError != null) "Retry Download" else "Download Hadith Library",
                            color = palette.accentText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            return@Column
        }

        collections.forEachIndexed { idx, col ->
            if (idx > 0) Spacer(Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .vellumSurface(palette, RoundedCornerShape(20.dp), strong = true)
                    .jellyClickable { onPickCollection(col.id) }
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = col.nameEn,
                        color = palette.arabicInk,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = col.nameAr,
                            color = silver.copy(alpha = 0.9f),
                            fontFamily = arabicFontFamily,
                            fontSize = 21.sp,
                        )
                    }
                }
                Text(
                    text = "${col.bookCount} books · ${"%,d".format(col.hadithCount)} hadiths",
                    color = palette.dimInk,
                    fontSize = 12.sp,
                )
            }
        }
    }
}

@Composable
internal fun HadithBooksScreen(
    palette: SpacePalette,
    arabicFontFamily: FontFamily,
    collectionId: String,
    collectionMeta: HadithCollection?,
    hadithRepository: HadithRepository,
    onPickBook: (Int) -> Unit,
) {
    val silver = palette.emblemInk
    var books by remember(collectionId) { mutableStateOf<List<HadithBook>>(emptyList()) }

    val listState = rememberLazyListState()

    LaunchedEffect(collectionId) {
        books = hadithRepository.getBooks(collectionId)
    }

    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        item(key = "header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = HadithRepository.collectionNameAr(collectionId),
                        color = silver.copy(alpha = 0.88f),
                        fontFamily = arabicFontFamily,
                        fontSize = 22.sp,
                    )
                }
                if (collectionMeta != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${collectionMeta.bookCount} books · ${"%,d".format(collectionMeta.hadithCount)} hadiths",
                        color = palette.dimInk,
                        fontSize = 12.5.sp,
                    )
                }
            }
        }

        items(books, key = { "${it.collection}_${it.bookNumber}" }) { book ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .vellumSurface(palette, RoundedCornerShape(16.dp), strong = true)
                    .jellyClickable { onPickBook(book.bookNumber) }
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.chipBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = book.bookNumber.toString(),
                        color = palette.accentText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = book.nameEn,
                        color = palette.arabicInk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${book.hadithCount} hadiths",
                        color = palette.dimInk,
                        fontSize = 11.5.sp,
                    )
                }
            }
        }
    }
    DraggableScrollbar(
        listState = listState,
        thumbColor = palette.accent,
        activeThumbColor = palette.accentText,
        modifier = Modifier
            .align(Alignment.CenterEnd)
            .padding(top = 14.dp, bottom = 92.dp, end = 0.dp),
    )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun HadithReaderScreen(
    palette: SpacePalette,
    arabicFontFamily: FontFamily,
    arabicSize: Int,
    translationSize: Int,
    collectionId: String,
    bookNumber: Int,
    initialHadith: Double?,
    hadithRepository: HadithRepository,
    hadithTranslationManager: HadithTranslationManager,
    activeLanguageCode: String, // "en" or downloaded code like "tam"
    activeEditionRefreshKey: Int,
    highlightHadithNumber: Double? = null,
    bookmarkPins: List<BookmarkPin> = emptyList(),
    onAddBookmarkPin: (BookmarkPin) -> Unit = {},
    onRemoveBookmarkPin: (String) -> Unit = {},
) {
    val silver = palette.emblemInk
    val haptics = LocalHapticFeedback.current
    var hadiths by remember(collectionId, bookNumber) { mutableStateOf<List<Hadith>>(emptyList()) }
    var activeEdition by remember(collectionId, activeLanguageCode, activeEditionRefreshKey) {
        mutableStateOf<HadithTranslationEdition?>(null)
    }
    var translationMap by remember(collectionId, activeLanguageCode, activeEditionRefreshKey) {
        mutableStateOf<Map<String, String>>(emptyMap())
    }
    val expandedArabic = remember(collectionId, bookNumber) { mutableStateMapOf<String, Boolean>() }
    var highlightedNum by remember(collectionId, bookNumber, highlightHadithNumber) {
        mutableStateOf(highlightHadithNumber)
    }
    val listState = rememberLazyListState()

    LaunchedEffect(listState.isScrollInProgress, highlightedNum) {
        if (highlightedNum != null && listState.isScrollInProgress) {
            highlightedNum = null
        }
    }

    LaunchedEffect(collectionId, bookNumber, initialHadith) {
        hadiths = hadithRepository.getHadithsByBook(collectionId, bookNumber)
        if (initialHadith != null && hadiths.isNotEmpty()) {
            val idx = hadiths.indexOfFirst { it.hadithNumber == initialHadith }
            if (idx >= 0) {
                listState.scrollToItem(idx + 1)
            }
        }
    }

    LaunchedEffect(collectionId, activeLanguageCode, activeEditionRefreshKey) {
        if (activeLanguageCode == "en" || activeLanguageCode.isBlank()) {
            activeEdition = null
            translationMap = emptyMap()
        } else {
            val found = hadithTranslationManager.findDownloadedForLanguage(collectionId, activeLanguageCode)
            activeEdition = found
            translationMap = if (found != null) {
                hadithTranslationManager.loadEditionMap(found.id)
            } else {
                emptyMap()
            }
        }
    }

    val bookName = hadiths.firstOrNull()?.bookNameEn ?: "Book $bookNumber"

    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "reader_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = HadithRepository.collectionNameAr(collectionId),
                        color = silver.copy(alpha = 0.88f),
                        fontFamily = arabicFontFamily,
                        fontSize = 21.sp,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Book $bookNumber · $bookName",
                    color = palette.dimInk,
                    fontSize = 12.5.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }

        items(hadiths, key = { "${it.collection}_${it.hadithNumber}" }) { hadith ->
            val key = "${hadith.collection}_${hadith.hadithNumber}"
            val isExpanded = expandedArabic[key] == true
            val translated = translationMap[hadith.numberLabel]?.takeIf { it.isNotBlank() }
            val usingFallback = activeEdition != null && translated == null
            val displayText = translated ?: hadith.textEn
            val footerTag = when {
                activeEdition == null -> "EN · Built-in"
                usingFallback -> "Fallback: EN"
                else -> "${activeEdition!!.shortLabel} · Downloaded"
            }

            val hadithPinTarget = "$collectionId:$bookNumber:${hadith.hadithNumber}"
            val existingPin = bookmarkPins.firstOrNull { it.kind == "hadith" && it.targetId == hadithPinTarget }
            val isBookmarked = existingPin != null
            val isHighlighted = highlightedNum != null && hadith.hadithNumber == highlightedNum
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .vellumSurface(palette, RoundedCornerShape(20.dp), strong = true)
                    .then(
                        if (isHighlighted) {
                            Modifier
                                .background(palette.accent.copy(alpha = 0.24f), RoundedCornerShape(20.dp))
                                .border(2.dp, palette.accent, RoundedCornerShape(20.dp))
                        } else {
                            Modifier
                        },
                    )
                    .combinedClickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                        onClick = { if (isHighlighted) highlightedNum = null },
                        onLongClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (existingPin != null) {
                                onRemoveBookmarkPin(existingPin.id)
                            } else {
                                onAddBookmarkPin(
                                    BookmarkPin(
                                        id = "hadith_${collectionId}_${bookNumber}_${hadith.hadithNumber}",
                                        kind = "hadith",
                                        targetId = hadithPinTarget,
                                        label = "${hadith.collectionNameEn} · #${hadith.numberLabel}",
                                        subId = 0,
                                        nx = 0f,
                                        ny = 0f,
                                        viewMode = "hadith",
                                    ),
                                )
                            }
                        },
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Top metadata row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = hadith.collectionNameEn,
                            color = palette.arabicInk,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Book ${hadith.bookNumber} · ${hadith.bookNameEn}",
                            color = palette.dimInk,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    if (isBookmarked) {
                        AlQuranIcons.Bookmark(
                            filled = true,
                            tint = palette.accent,
                            size = 15.dp,
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.accentSoft)
                            .border(1.dp, palette.glassBorder, RoundedCornerShape(999.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "#${hadith.numberLabel}",
                            color = palette.accentText,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                // Collapsible Arabic pill above translation (collapsed by default)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.chipBg)
                        .border(1.dp, palette.glassBorder, RoundedCornerShape(12.dp))
                        .jellyClickable { expandedArabic[key] = !isExpanded }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isExpanded) "Hide Arabic" else "Show Arabic",
                        color = if (isExpanded) palette.arabicInk else palette.dimInk,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = "عرض العربية",
                                color = silver.copy(alpha = 0.9f),
                                fontFamily = arabicFontFamily,
                                fontSize = 15.sp,
                            )
                        }
                        AlQuranIcons.ChevronVertical(expanded = isExpanded, tint = palette.dimInk, size = 14.dp)
                    }
                }

                AnimatedVisibility(visible = isExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = hadith.textAr,
                                color = palette.arabicInk,
                                fontFamily = arabicFontFamily,
                                fontSize = arabicSize.sp,
                                lineHeight = (arabicSize * 1.9f).sp,
                                textAlign = TextAlign.Right,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        HorizontalDivider(color = palette.divider, thickness = 1.dp)
                    }
                }

                // Active translation (default visible)
                Text(
                    text = displayText,
                    color = palette.englishInk,
                    fontSize = translationSize.sp,
                    lineHeight = (translationSize * 1.62f).sp,
                )

                // Footer row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (usingFallback) palette.accentSoft else palette.chipBg)
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = footerTag,
                            color = if (usingFallback) palette.accentText else palette.dimInk,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    val numSummary = if (hadith.hadithInBook != null && hadith.hadithInBook > 0) {
                        "Global #${hadith.numberLabel} · Book #${hadith.hadithInBook}"
                    } else {
                        "Global #${hadith.numberLabel}"
                    }
                    Text(
                        text = numSummary,
                        color = palette.dimInk,
                        fontSize = 11.sp,
                    )
                }
            }
        }
    }
    DraggableScrollbar(
        listState = listState,
        thumbColor = palette.accent,
        activeThumbColor = palette.accentText,
        modifier = Modifier
            .align(Alignment.CenterEnd)
            .padding(top = 14.dp, bottom = 92.dp, end = 0.dp),
    )
    }
}

@Composable
internal fun HadithTranslationSheet(
    palette: SpacePalette,
    backdrop: Backdrop,
    glassOpacity: Float,
    glassBlur: Int,
    rimGlow: Boolean,
    collectionId: String,
    activeLanguageCode: String,
    catalog: List<HadithTranslationEdition>,
    catalogLoading: Boolean,
    downloadedIds: Set<String>,
    downloadingId: String?,
    onSelectLanguage: (String) -> Unit,
    onDownloadEdition: (HadithTranslationEdition) -> Unit,
    onDeleteEdition: (String) -> Unit,
    onLoadCatalog: () -> Unit,
    onClose: () -> Unit,
) {
    LaunchedEffect(Unit) {
        if (catalog.isEmpty() && !catalogLoading) onLoadCatalog()
    }

    val colEditions = remember(catalog, collectionId) {
        catalog.filter { it.collection == collectionId }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 390.dp)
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
                text = "Hadith Translation · ${HadithRepository.collectionNameEn(collectionId)}",
                color = palette.arabicInk,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Close",
                color = palette.dimInk,
                fontSize = 12.sp,
                modifier = Modifier.jellyClickable(onClick = onClose),
            )
        }

        // Built-in English option
        val enSelected = activeLanguageCode == "en"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (enSelected) palette.accentSoft else palette.chipBg)
                .border(1.dp, if (enSelected) palette.accent else palette.glassBorder, RoundedCornerShape(12.dp))
                .jellyClickable {
                    onSelectLanguage("en")
                    onClose()
                }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("English (Built-in)", color = if (enSelected) palette.accentText else palette.arabicInk, fontSize = 13.sp)
            if (enSelected) AlQuranIcons.Check(tint = palette.accentText, size = 16.dp)
        }

        if (catalogLoading) {
            Text("Loading available languages…", color = palette.dimInk, fontSize = 12.sp)
        } else if (colEditions.isEmpty()) {
            Text("No extra languages loaded yet. Check connection and reopen.", color = palette.dimInk, fontSize = 12.sp)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(colEditions, key = { it.id }) { ed ->
                    val isDownloaded = ed.id in downloadedIds
                    val isSelected = isDownloaded && activeLanguageCode.equals(ed.languageCode, ignoreCase = true)
                    val isDownloading = downloadingId == ed.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) palette.accentSoft else palette.chipBg)
                            .border(1.dp, if (isSelected) palette.accent else palette.glassBorder, RoundedCornerShape(12.dp))
                            .jellyClickable {
                                if (isDownloaded) {
                                    onSelectLanguage(ed.languageCode)
                                    onClose()
                                } else if (downloadingId == null) {
                                    onDownloadEdition(ed)
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${ed.language} (${ed.shortLabel})",
                                color = if (isSelected) palette.accentText else palette.arabicInk,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = ed.id,
                                color = palette.dimInk,
                                fontSize = 10.5.sp,
                            )
                        }
                        when {
                            isDownloading -> Text("…", color = palette.accentText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            isSelected -> AlQuranIcons.Check(tint = palette.accentText, size = 16.dp)
                            isDownloaded -> Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "Use",
                                    color = palette.accentText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .jellyClickable { onDeleteEdition(ed.id) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    AlQuranIcons.Delete(tint = palette.dimInk, size = 15.dp)
                                }
                            }
                            else -> AlQuranIcons.Download(tint = palette.accentText, size = 16.dp)
                        }
                    }
                }
            }
        }
    }
}
