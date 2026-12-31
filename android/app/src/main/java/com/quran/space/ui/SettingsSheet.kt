package com.quran.space.ui

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.res.painterResource
import com.quran.space.R
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import com.quran.space.ui.components.AlQuranIcons
import com.quran.space.ui.components.DraggableScrollbar
import com.quran.space.ui.components.LocalJellyPressEnabled
import com.quran.space.ui.components.jellyClickable
import com.quran.space.ui.components.jellyPressScale
import com.quran.space.ui.components.fastGlassRow
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quran.space.data.Ayah
import com.quran.space.data.Hadith
import com.quran.space.data.HadithCollection
import com.quran.space.data.HadithRepository
import com.quran.space.data.HadithTranslationEdition
import com.quran.space.data.HadithTranslationManager
import com.quran.space.data.JournalData
import com.quran.space.data.JournalEntry
import com.quran.space.data.JournalRepository
import com.quran.space.data.JournalTopic
import com.quran.space.data.MadaniPackManager
import com.quran.space.data.QuranRepository
import com.quran.space.data.RecitationController
import com.quran.space.data.RecitationMode
import com.quran.space.data.RecitationRepository
import com.quran.space.data.Reciter
import com.quran.space.data.TranslationEdition
import com.quran.space.data.TranslationManager
import com.quran.space.data.SurahAyah
import com.quran.space.data.SurahMeta
import com.quran.space.data.SearchShortcut
import com.quran.space.data.TranslatedAyahHit
import com.quran.space.data.TranslatedHadithHit
import com.quran.space.data.buildMatchSnippet
import com.quran.space.data.containsArabic
import com.quran.space.data.highlightMatch
import com.quran.space.data.normalizeArabic
import com.quran.space.data.parseSearchShortcut
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.quran.space.ui.components.OnboardingScreen
import com.quran.space.ui.components.SpaceCanvas
import com.quran.space.ui.components.glassSurface
import com.quran.space.ui.components.parseTajweed
import com.quran.space.ui.components.solidReadingSurface
import com.quran.space.ui.components.vellumSurface
import com.quran.space.ui.theme.AccentPreset
import com.quran.space.ui.theme.ArabicFont
import com.quran.space.ui.theme.FontScope
import com.quran.space.ui.theme.MushafPaper
import com.quran.space.ui.theme.SpacePalette
import com.quran.space.ui.theme.ThemeMode
import com.quran.space.ui.theme.TransitionFeel
import com.quran.space.ui.theme.mushafColorsFor
import com.quran.space.ui.theme.paletteFor
import com.quran.space.ui.theme.toFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch


@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsSheet(
    palette: SpacePalette,
    backdrop: com.kyant.backdrop.Backdrop,
    themeMode: ThemeMode,
    accentPreset: AccentPreset,
    glassOpacity: Float,
    glassBlur: Int,
    rimGlow: Boolean,
    arabicSize: Int,
    translationSize: Int,
    backHoldMs: Int,
    mushafPaper: MushafPaper,
    arabicFont: ArabicFont,
    fontScope: FontScope,
    tajweedEnabled: Boolean,
    madaniEnabled: Boolean,
    madaniCount: Int,
    madaniDownloading: Boolean,
    madaniError: String?,
    translationCatalog: List<TranslationEdition>,
    catalogLoading: Boolean,
    downloadedEditions: List<TranslationEdition>,
    downloadingEditionId: String?,
    initialTranslationsOpen: Boolean = false,
    onConsumedInitialTranslations: () -> Unit = {},
    onLoadCatalog: () -> Unit,
    onDownloadEdition: (TranslationEdition) -> Unit,
    onDeleteEdition: (String) -> Unit,
    reducedMotion: Boolean,
    onSelectMode: (ThemeMode) -> Unit,
    onSelectAccent: (AccentPreset) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onBlurChange: (Int) -> Unit,
    onRimGlowChange: (Boolean) -> Unit,
    onArabicSizeChange: (Int) -> Unit,
    onTranslationSizeChange: (Int) -> Unit,
    onBackHoldMsChange: (Int) -> Unit,
    onMushafPaperChange: (MushafPaper) -> Unit,
    onArabicFontChange: (ArabicFont) -> Unit,
    onFontScopeChange: (FontScope) -> Unit,
    onTajweedChange: (Boolean) -> Unit,
    onMadaniToggle: (Boolean) -> Unit,
    onMadaniDownload: () -> Unit,
    onMadaniDelete: () -> Unit,
    onReducedMotionChange: (Boolean) -> Unit,
    onRunSetupAgain: () -> Unit = {},
    onClose: () -> Unit,
) {
    var appearanceOpen by remember { mutableStateOf(false) }
    var readingOpen by remember { mutableStateOf(false) }
    var translationsOpen by remember { mutableStateOf(initialTranslationsOpen) }
    LaunchedEffect(initialTranslationsOpen) {
        if (initialTranslationsOpen) {
            translationsOpen = true
            onLoadCatalog()
            onConsumedInitialTranslations()
        }
    }
    var controlsOpen by remember { mutableStateOf(false) }
    var catalogQuery by remember { mutableStateOf("") }
    val anyExpanded = appearanceOpen || readingOpen || translationsOpen || controlsOpen
    val targetMaxHeight by animateDpAsState(
        targetValue = if (anyExpanded) 620.dp else 440.dp,
        animationSpec = tween(220),
        label = "settings_height",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = targetMaxHeight)
            .glassSurface(palette, RoundedCornerShape(24.dp), opacity = glassOpacity, rimGlow = rimGlow, strong = true, backdrop = backdrop, blurDp = glassBlur)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Settings", color = palette.arabicInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                val isLightMode = themeMode == ThemeMode.LIGHT
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(palette.chipBg)
                        .border(1.dp, palette.divider, CircleShape)
                        .jellyClickable(scaleOnPress = true, clipShape = CircleShape) {
                            onSelectMode(if (isLightMode) ThemeMode.DARK else ThemeMode.LIGHT)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    AlQuranIcons.ThemeToggle(
                        isLight = isLightMode,
                        tint = palette.emblemInk,
                        size = 15.dp,
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ExpandCollapseIconButton(
                    palette = palette,
                    expand = true,
                    onClick = {
                        readingOpen = true
                        translationsOpen = true
                        onLoadCatalog()
                    },
                )
                ExpandCollapseIconButton(
                    palette = palette,
                    expand = false,
                    onClick = {
                        readingOpen = false
                        translationsOpen = false
                    },
                )
                Text(
                    "Close",
                    color = palette.dimInk,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(start = 2.dp).jellyClickable(onClick = onClose),
                )
            }
        }

        // Reading: Paper, Sizes, Quran Font, Scope, Tajweed
        ExpandableSection(
            palette = palette,
            title = "Reading",
            summary = "",
            expanded = readingOpen,
            onToggle = { readingOpen = !readingOpen },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val sliderColors = androidx.compose.material3.SliderDefaults.colors(
                    thumbColor = palette.emblemInk,
                    activeTrackColor = palette.accent,
                    inactiveTrackColor = palette.divider,
                )
                Text("Arabic Size ($arabicSize)", color = palette.englishInk, fontSize = 12.sp)
                Slider(
                    value = arabicSize.toFloat(),
                    onValueChange = { onArabicSizeChange(it.toInt()) },
                    valueRange = 18f..36f,
                    colors = sliderColors,
                )
                Text("Translation Size ($translationSize)", color = palette.englishInk, fontSize = 12.sp)
                Slider(
                    value = translationSize.toFloat(),
                    onValueChange = { onTranslationSizeChange(it.toInt()) },
                    valueRange = 12f..24f,
                    colors = sliderColors,
                )
                Text("Mushaf Paper", color = palette.englishInk, fontSize = 12.sp)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MushafPaper.entries.forEach { option ->
                        val selected = option == mushafPaper
                        val swatch = mushafColorsFor(option, palette)
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selected) palette.accentSoft else palette.chipBg)
                                .border(1.dp, if (selected) palette.accent else palette.divider, CircleShape)
                                .jellyClickable { onMushafPaperChange(option) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(swatch.background)
                                    .border(1.dp, Color.Gray.copy(alpha = 0.45f), CircleShape),
                            )
                            Text(
                                text = option.label,
                                color = if (selected) palette.accentText else palette.englishInk,
                                fontSize = 11.5.sp,
                            )
                        }
                    }
                }
                Text("Quran Font", color = palette.englishInk, fontSize = 12.sp)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Madani 1441H as top option: tap row to toggle on/off (or download), compact delete icon when downloaded
                    val madaniComplete = madaniCount == MadaniPackManager.TOTAL_PAGES
                    val madaniSelected = madaniComplete && madaniEnabled
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (madaniSelected) palette.accentSoft else palette.chipBg)
                            .border(1.dp, if (madaniSelected) palette.accent else palette.divider, RoundedCornerShape(10.dp))
                            .jellyClickable {
                                when {
                                    madaniDownloading -> Unit
                                    madaniComplete -> onMadaniToggle(!madaniEnabled)
                                    else -> onMadaniDownload()
                                }
                            }
                            .padding(start = 12.dp, end = if (madaniComplete) 6.dp else 12.dp, top = 7.dp, bottom = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Madani 1441H",
                                color = if (madaniSelected) palette.accentText else palette.englishInk,
                                fontSize = 12.sp,
                                fontWeight = if (madaniSelected) FontWeight.Medium else FontWeight.Normal,
                            )
                            if (madaniDownloading) {
                                Text(
                                    text = "Downloading $madaniCount / ${MadaniPackManager.TOTAL_PAGES}…",
                                    color = palette.accentText,
                                    fontSize = 10.5.sp,
                                )
                            } else if (!madaniComplete) {
                                Text(
                                    text = madaniError ?: "Tap to download (604 pages)",
                                    color = palette.dimInk,
                                    fontSize = 10.5.sp,
                                )
                            }
                        }
                        if (madaniComplete) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .jellyClickable(onClick = onMadaniDelete),
                                contentAlignment = Alignment.Center,
                            ) {
                                AlQuranIcons.Delete(tint = palette.dimInk, size = 16.dp)
                            }
                        }
                    }

                    ArabicFont.entries.forEach { fontOpt ->
                        val selected = !madaniSelected && fontOpt == arabicFont
                        val previewFamily = remember(fontOpt) { fontOpt.toFontFamily() }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) palette.accentSoft else palette.chipBg)
                                .border(1.dp, if (selected) palette.accent else palette.divider, RoundedCornerShape(10.dp))
                                .jellyClickable { onArabicFontChange(fontOpt) }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = fontOpt.label,
                                color = if (selected) palette.accentText else palette.englishInk,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = "بِسْمِ ٱللَّهِ",
                                    color = if (selected) palette.arabicInk else palette.englishInk,
                                    fontFamily = previewFamily,
                                    fontSize = 18.sp,
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("Apply To", color = palette.englishInk, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    FontScope.entries.forEach { sc ->
                        val selected = sc == fontScope
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selected) palette.accentSoft else palette.chipBg)
                                .border(1.dp, if (selected) palette.accent else palette.divider, CircleShape)
                                .jellyClickable { onFontScopeChange(sc) }
                                .padding(horizontal = 11.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = sc.label,
                                color = if (selected) palette.accentText else palette.englishInk,
                                fontSize = 11.5.sp,
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Tajweed Colors", color = palette.englishInk, fontSize = 12.5.sp)
                    Switch(
                        checked = tajweedEnabled,
                        onCheckedChange = onTajweedChange,
                        colors = androidx.compose.material3.SwitchDefaults.colors(
                            checkedThumbColor = palette.skyMid,
                            checkedTrackColor = palette.accent,
                            checkedBorderColor = palette.accent,
                            uncheckedThumbColor = palette.dimInk,
                            uncheckedTrackColor = palette.chipBg,
                            uncheckedBorderColor = palette.divider,
                        ),
                    )
                }
            }
        }

        // Translations: searchable api.alquran.cloud catalog (100+ languages/editions)
        ExpandableSection(
            palette = palette,
            title = "Translations",
            summary = "${downloadedEditions.size} offline",
            expanded = translationsOpen,
            onToggle = {
                val next = !translationsOpen
                translationsOpen = next
                if (next) onLoadCatalog()
            },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.chipBg)
                        .border(1.dp, palette.divider, RoundedCornerShape(10.dp))
                        .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AlQuranIcons.Search(tint = palette.dimInk, size = 14.dp)
                    BasicTextField(
                        value = catalogQuery,
                        onValueChange = { catalogQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(color = palette.arabicInk, fontSize = 12.5.sp),
                        cursorBrush = SolidColor(palette.accentText),
                        decorationBox = { inner ->
                            if (catalogQuery.isEmpty()) {
                                Text("Search language or translator…", color = palette.dimInk, fontSize = 12.sp)
                            }
                            inner()
                        },
                        modifier = Modifier.weight(1f),
                    )
                    if (catalogQuery.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .jellyClickable(scaleOnPress = true, clipShape = CircleShape) {
                                    catalogQuery = ""
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            AlQuranIcons.Close(tint = palette.dimInk, size = 13.dp)
                        }
                    }
                }
                if (catalogLoading && translationCatalog.isEmpty()) {
                    Text("Loading catalog…", color = palette.dimInk, fontSize = 12.sp, modifier = Modifier.padding(vertical = 4.dp))
                } else {
                    val downloadedIds = remember(downloadedEditions) { downloadedEditions.map { it.id }.toSet() }
                    val q = catalogQuery.trim().lowercase()
                    val source = remember(translationCatalog, downloadedEditions) {
                        if (translationCatalog.isNotEmpty()) translationCatalog else downloadedEditions
                    }
                    val matching = remember(source, q) {
                        source.filter { ed ->
                            q.isEmpty() ||
                                ed.englishName.lowercase().contains(q) ||
                                ed.name.lowercase().contains(q) ||
                                ed.language.lowercase().contains(q) ||
                                ed.languageLabel.lowercase().contains(q) ||
                                ed.id.lowercase().contains(q)
                        }
                    }
                    val offlineGroup = remember(matching, downloadedIds) {
                        matching.filter { it.builtIn || it.id in downloadedIds }
                    }
                    val groupedByLang = remember(matching, downloadedIds) {
                        matching
                            .filterNot { it.builtIn || it.id in downloadedIds }
                            .groupBy { it.languageLabel }
                            .toSortedMap()
                    }
                    var expandedLangs by remember { mutableStateOf(setOf<String>()) }

                    @Composable
                    fun TranslationRow(ed: TranslationEdition, isDl: Boolean) {
                        val isBusy = downloadingEditionId == ed.id
                        val fillProgress = remember(ed.id) { androidx.compose.animation.core.Animatable(0f) }
                        LaunchedEffect(isBusy, isDl) {
                            if (isBusy) {
                                fillProgress.snapTo(0.06f)
                                fillProgress.animateTo(0.88f, tween(durationMillis = 2600))
                            } else if (isDl) {
                                fillProgress.animateTo(1f, tween(durationMillis = 180))
                            } else {
                                fillProgress.snapTo(0f)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .jellyClickable(enabled = !isDl && downloadingEditionId == null) {
                                    onDownloadEdition(ed)
                                }
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.chipBg)
                                .border(1.dp, if (isDl || isBusy) palette.accent else palette.divider, RoundedCornerShape(10.dp)),
                        ) {
                            // Left-to-right pill fill progress behind row text
                            val drawFraction = if (isDl) 1f else if (isBusy) fillProgress.value else 0f
                            if (drawFraction > 0.005f) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .drawBehind {
                                            drawRect(
                                                color = palette.accentSoft,
                                                size = androidx.compose.ui.geometry.Size(size.width * drawFraction, size.height),
                                            )
                                        },
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = ed.englishName,
                                        color = if (isDl || isBusy) palette.accentText else palette.englishInk,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${ed.languageLabel} · ${ed.id}",
                                        color = palette.dimInk,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                when {
                                    isBusy -> Text(
                                        "${(fillProgress.value * 100).toInt()}%",
                                        color = palette.accentText,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    ed.builtIn -> Text("Built-in", color = palette.accentText, fontSize = 10.5.sp)
                                    isDl -> Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .jellyClickable { onDeleteEdition(ed.id) }
                                            .clip(CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        AlQuranIcons.Delete(tint = palette.dimInk, size = 16.dp)
                                    }
                                    else -> Text("Get", color = palette.accentText, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }

                    if (offlineGroup.isNotEmpty()) {
                        Text(
                            text = "OFFLINE",
                            color = palette.dimInk,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.padding(top = 2.dp, start = 2.dp),
                        )
                        offlineGroup.forEach { ed -> TranslationRow(ed, isDl = true) }
                    }

                    groupedByLang.forEach { (lang, list) ->
                        val isOpen = q.isNotEmpty() || lang in expandedLangs
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .jellyClickable {
                                        expandedLangs = if (lang in expandedLangs) expandedLangs - lang else expandedLangs + lang
                                    }
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.chipBg)
                                    .border(1.dp, palette.divider, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "$lang (${list.size})",
                                    color = palette.arabicInk,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                                AlQuranIcons.ChevronVertical(expanded = isOpen, tint = palette.dimInk, size = 14.dp)
                            }
                            if (isOpen) {
                                Column(
                                    modifier = Modifier.padding(start = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    list.forEach { ed -> TranslationRow(ed, isDl = false) }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Feedback card (always visible at bottom of Settings)
        val context = LocalContext.current
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(palette.chipBg)
                .border(1.dp, palette.divider, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Assalamuعlaikum وrahmatullahi وbarakatuh\n\n" +
                    "All good is from Allah, any defect in this app is certainly from me.\n\n" +
                    "For any discrepancy escalation or improvement suggestion please share your valuable words.\n\n" +
                    "Jazakallahu Khair",
                color = palette.englishInk,
                fontSize = 12.5.sp,
                lineHeight = 18.5.sp,
                textAlign = TextAlign.Center,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(palette.accentSoft)
                        .border(1.dp, palette.glassBorder, CircleShape)
                        .jellyClickable {
                            val mailUri = Uri.parse(
                                "mailto:jaheenatwork@gmail.com?subject=" + Uri.encode("Al-Quran App Feedback"),
                            )
                            val sendTo = Intent(Intent.ACTION_SENDTO, mailUri)
                            runCatching { context.startActivity(sendTo) }
                                .onFailure {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, mailUri)) }
                                }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    AlQuranIcons.Mail(tint = palette.accentText, size = 18.dp)
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(palette.accentSoft)
                        .border(1.dp, palette.glassBorder, CircleShape)
                        .jellyClickable {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/jaheen")))
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    AlQuranIcons.Telegram(tint = palette.accentText, size = 18.dp)
                }
            }
        }
        Text(
            text = "Run setup again",
            color = palette.dimInk,
            fontSize = 11.5.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .jellyClickable(onClick = onRunSetupAgain)
                .padding(vertical = 8.dp),
        )
    }
}


/** Custom icon matching user sketch: horizontal center line with arrows pointing outward (expand) or inward (collapse). */
@Composable
private fun ExpandCollapseIconButton(
    palette: SpacePalette,
    expand: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(palette.chipBg)
            .border(1.dp, palette.divider, CircleShape)
            .jellyClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        AlQuranIcons.ExpandCollapse(expand = expand, tint = palette.englishInk, size = 14.dp)
    }
}

@Composable
internal fun ExpandableSection(
    palette: SpacePalette,
    title: String,
    summary: String,
    expanded: Boolean,
    solid: Boolean = false,
    onToggle: () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (solid) palette.readerSolid else palette.chipBg)
            .border(1.dp, if (solid) palette.glassBorder else palette.divider, RoundedCornerShape(14.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .jellyClickable(onClick = onToggle)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(title, color = palette.arabicInk, fontSize = 13.sp)
            AlQuranIcons.ChevronVertical(expanded = expanded, tint = palette.dimInk, size = 16.dp)
        }
        AnimatedVisibility(visible = expanded) {
            Box(modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp)) {
                content()
            }
        }
    }
}
