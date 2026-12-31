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

private sealed interface Route {
    data object Home : Route
    data object QuranList : Route
    data class SurahReader(
        val surahNumber: Int,
        val restoreLastPosition: Boolean = false,
        val initialAyah: Int? = null,
        val followRecitation: Boolean = false,
    ) : Route
    data object HadithCollections : Route
    data class HadithBooks(val collection: String) : Route
    data class HadithReader(val collection: String, val bookNumber: Int, val initialHadith: Double? = null) : Route
    data object Recitation : Route
    data object Topics : Route
    data class Entries(val topicId: String) : Route
    data class Entry(val entryId: String, val topicId: String) : Route
}

private fun Route.depth(): Int = when (this) {
    Route.Home -> 0
    Route.QuranList, Route.HadithCollections, Route.Recitation, Route.Topics -> 1
    is Route.SurahReader, is Route.HadithBooks, is Route.Entries -> 2
    is Route.HadithReader, is Route.Entry -> 3
}

private enum class ActiveSheet { NONE, SEARCH, SETTINGS, TRANSLATION_PICKER, HADITH_TRANSLATION_PICKER, RECITER_PICKER }

@Composable
fun QuranSpaceApp(
    quranRepository: QuranRepository,
    hadithRepository: HadithRepository,
    hadithTranslationManager: HadithTranslationManager,
    recitationRepository: RecitationRepository,
    recitationController: RecitationController,
    journalRepository: JournalRepository,
    madaniPack: MadaniPackManager,
    translationManager: TranslationManager,
) {
    var themeMode by remember {
        val saved = journalRepository.getThemeMode()
        mutableStateOf(ThemeMode.entries.firstOrNull { it.name == saved } ?: ThemeMode.DARK)
    }
    var accentPreset by remember {
        val saved = journalRepository.getAccent()
        mutableStateOf(AccentPreset.entries.firstOrNull { it.name == saved } ?: AccentPreset.SILVER)
    }
    val glassOpacity = 0.90f
    val glassBlur = 0
    val rimGlow = true
    val spaceBackdrop = rememberLayerBackdrop()
    var arabicSize by remember { mutableIntStateOf(journalRepository.getArabicSize()) }
    var translationMode by remember { mutableStateOf(journalRepository.getTranslationMode()) }
    var translationSize by remember { mutableIntStateOf(journalRepository.getTranslationSize()) }
    var activeTranslations by remember { mutableStateOf(journalRepository.getActiveTranslations()) }
    var downloadedEditions by remember { mutableStateOf(translationManager.getDownloadedEditions()) }
    var translationCatalog by remember { mutableStateOf<List<TranslationEdition>>(emptyList()) }
    var catalogLoading by remember { mutableStateOf(false) }
    var downloadingEditionId by remember { mutableStateOf<String?>(null) }
    var openTranslationsOnSettings by remember { mutableStateOf(false) }
    var showOnboarding by remember { mutableStateOf(!journalRepository.isOnboardingDone() && !madaniPack.isComplete()) }
    val backHoldMs = 250
    var mushafPaper by remember {
        val saved = journalRepository.getMushafPaper()
        mutableStateOf(MushafPaper.entries.firstOrNull { it.name == saved } ?: MushafPaper.AUTO)
    }
    var arabicFont by remember {
        val saved = journalRepository.getArabicFont()
        mutableStateOf(ArabicFont.entries.firstOrNull { it.name == saved } ?: ArabicFont.SCHEHERAZADE)
    }
    var fontScope by remember {
        val saved = journalRepository.getFontScope()
        mutableStateOf(FontScope.entries.firstOrNull { it.name == saved } ?: FontScope.BOTH)
    }
    val quranFontFamily = remember(arabicFont) { arabicFont.toFontFamily() }
    var tajweedEnabled by remember { mutableStateOf(journalRepository.getTajweedEnabled()) }
    var madaniEnabled by remember { mutableStateOf(journalRepository.getMadaniEnabled()) }
    var madaniCount by remember { mutableIntStateOf(0) }
    var madaniDownloading by remember { mutableStateOf(false) }
    var madaniError by remember { mutableStateOf<String?>(null) }
    var showMadaniPrompt by remember { mutableStateOf(false) }
    val appScope = rememberCoroutineScope()
    val contextForSpec = LocalContext.current
    val reducedMotion = remember(contextForSpec) {
        val am = contextForSpec.getSystemService(android.content.Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
        val isLowRam = am?.isLowRamDevice == true
        val animScale = runCatching {
            android.provider.Settings.Global.getFloat(
                contextForSpec.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            )
        }.getOrDefault(1f)
        isLowRam || animScale == 0f
    }
    var readEntries by remember { mutableStateOf(journalRepository.getReadEntryIds()) }

    var surahs by remember { mutableStateOf<List<SurahMeta>>(emptyList()) }
    var hadithCollections by remember { mutableStateOf<List<HadithCollection>>(emptyList()) }
    var hadithLanguageCode by remember { mutableStateOf(journalRepository.getHadithLanguage()) }
    var hadithCatalog by remember { mutableStateOf<List<HadithTranslationEdition>>(emptyList()) }
    var hadithCatalogLoading by remember { mutableStateOf(false) }
    var hadithDownloadingId by remember { mutableStateOf<String?>(null) }
    var hadithDownloadedIds by remember {
        mutableStateOf(hadithTranslationManager.getDownloadedEditions().map { it.id }.toSet())
    }
    var hadithEditionRefreshKey by remember { mutableIntStateOf(0) }
    val recitationState by recitationController.state.collectAsState()
    var reciterCatalog by remember { mutableStateOf(recitationRepository.featuredReciters()) }
    var reciterCatalogLoading by remember { mutableStateOf(false) }
    var downloadedRecitationSurahs by remember(recitationState.reciter.id) {
        mutableStateOf(recitationRepository.downloadedSurahs(recitationState.reciter.id))
    }
    var downloadingRecitationSurah by remember { mutableStateOf<Int?>(null) }
    var sharedPages by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var lastReadSurah by remember { mutableIntStateOf(journalRepository.getLastReadSurah()) }
    var journal by remember { mutableStateOf(JournalData(emptyList(), emptyList())) }
    var isReady by remember { mutableStateOf(false) }
    var route by remember { mutableStateOf<Route>(Route.Home) }
    var activeSheet by remember { mutableStateOf(ActiveSheet.NONE) }
    var openedFromSearch by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var excludeQuran by remember { mutableStateOf(false) }
    var excludeHadith by remember { mutableStateOf(false) }
    var excludePonder by remember { mutableStateOf(false) }
    var ayahResults by remember { mutableStateOf<List<Ayah>>(emptyList()) }
    var translatedAyahResults by remember { mutableStateOf<List<TranslatedAyahHit>>(emptyList()) }
    var hadithResults by remember { mutableStateOf<List<Hadith>>(emptyList()) }
    var translatedHadithResults by remember { mutableStateOf<List<TranslatedHadithHit>>(emptyList()) }
    var shortcutHit by remember { mutableStateOf<SearchShortcut?>(null) }
    var loadedAyahs by remember { mutableStateOf<Map<String, Ayah>>(emptyMap()) }
    var bottomBarVisible by remember { mutableStateOf(true) }
    var isPagerSwiping by remember { mutableStateOf(false) }

    LaunchedEffect(route, activeSheet) {
        bottomBarVisible = true
    }

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (activeSheet == ActiveSheet.NONE && route !is Route.Home) {
                    if (available.y < -8f && bottomBarVisible) {
                        bottomBarVisible = false
                    } else if (available.y > 8f && !bottomBarVisible) {
                        bottomBarVisible = true
                    }
                }
                return Offset.Zero
            }
        }
    }

    val palette = paletteFor(themeMode, accentPreset)
    val view = LocalView.current
    androidx.compose.runtime.SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        val isLight = themeMode == ThemeMode.LIGHT
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = isLight
            isAppearanceLightNavigationBars = isLight
        }
    }

    LaunchedEffect(Unit) {
        val start = System.currentTimeMillis()
        quranRepository.warmUp()
        surahs = quranRepository.getAllSurahsWithJuz()
        hadithCollections = hadithRepository.getCollections()
        sharedPages = quranRepository.getSharedPages()
        journal = journalRepository.loadJournal()
        madaniCount = madaniPack.countDownloaded()
        if (madaniCount == MadaniPackManager.TOTAL_PAGES && !journalRepository.isMadaniPromptDone()) {
            madaniEnabled = true
            journalRepository.setMadaniEnabled(true)
            journalRepository.setMadaniPromptDone(true)
        } else if (madaniCount < MadaniPackManager.TOTAL_PAGES && !journalRepository.isMadaniPromptDone() && !showOnboarding) {
            showMadaniPrompt = true
        }
        val elapsed = System.currentTimeMillis() - start
        val minDisplayMs = if (reducedMotion) 250L else 950L
        if (elapsed < minDisplayMs) delay(minDisplayMs - elapsed)
        isReady = true
        // Warm installed translation packs, catalog, Arabic fonts, and opening Surah/Madani pages in background
        val screenWidthPx = view.resources.displayMetrics.widthPixels
        appScope.launch {
            if (translationCatalog.size <= 1) {
                runCatching { translationCatalog = translationManager.loadCatalog() }
            }
            runCatching { translationManager.warmCache() }
            runCatching { hadithTranslationManager.warmCache() }
            runCatching {
                quranRepository.getSurahArabicAyahs(1)
                if (lastReadSurah > 1) quranRepository.getSurahArabicAyahs(lastReadSurah)
            }
            if (madaniCount == MadaniPackManager.TOTAL_PAGES) {
                runCatching {
                    val s1Shared = 1 in sharedPages
                    madaniPack.renderPageBitmap(1, 1, s1Shared, screenWidthPx)
                    madaniPack.renderPageBitmap(2, 2, 2 in sharedPages, screenWidthPx)
                }
            }
        }
        // Cache all Arabic FontFamily handles once so switching fonts never stalls composition
        ArabicFont.entries.forEach { it.toFontFamily() }
    }

    LaunchedEffect(route, journal) {
        val r = route
        if (r is Route.Entry) {
            val entry = journal.entries.firstOrNull { it.id == r.entryId }
            loadedAyahs = if (entry != null && entry.ayahKeys.isNotEmpty()) {
                quranRepository.getAyahsByKeys(entry.ayahKeys)
            } else {
                emptyMap()
            }
        }
    }

    // Smart shortcut parser (2:255, s 36, juz 30, b 1, m 196)
    LaunchedEffect(searchQuery) {
        shortcutHit = parseSearchShortcut(searchQuery)
    }

    // Debounced FTS5 ayah search + installed translation pack search on Dispatchers.IO
    LaunchedEffect(searchQuery, excludeQuran) {
        val trimmed = searchQuery.trim()
        if (trimmed.isEmpty() || excludeQuran) {
            ayahResults = emptyList()
            translatedAyahResults = emptyList()
            return@LaunchedEffect
        }
        delay(120)
        ayahResults = quranRepository.search(trimmed)
        translatedAyahResults = translationManager.searchInstalled(trimmed, limit = 8)
    }

    // Debounced FTS5 hadith search + installed translation pack search on Dispatchers.IO
    LaunchedEffect(searchQuery, excludeHadith) {
        val trimmed = searchQuery.trim()
        if (trimmed.isEmpty() || excludeHadith) {
            hadithResults = emptyList()
            translatedHadithResults = emptyList()
            return@LaunchedEffect
        }
        delay(120)
        hadithResults = hadithRepository.search(trimmed, limit = 10)
        translatedHadithResults = hadithTranslationManager.searchInstalled(trimmed, limit = 8)
    }

    val surahSearchHits = remember(searchQuery, surahs, excludeQuran) {
        val raw = searchQuery.trim()
        val needle = raw.lowercase()
        val normAr = normalizeArabic(raw)
        if (needle.isEmpty() || excludeQuran) emptyList()
        else surahs.filter { s ->
            s.number.toString() == needle ||
                s.nameEn.lowercase().contains(needle) ||
                s.nameAr.contains(raw) ||
                normalizeArabic(s.nameAr).contains(normAr) ||
                s.revelationLabel.lowercase().contains(needle) ||
                "juz ${s.juzStart}".contains(needle)
        }.take(5)
    }

    val topicSearchHits = remember(searchQuery, journal, excludePonder) {
        val raw = searchQuery.trim()
        val needle = raw.lowercase()
        val normAr = normalizeArabic(raw)
        val isAr = containsArabic(raw)
        if (needle.isEmpty() || excludePonder) emptyList()
        else journal.topics.filter { t ->
            t.name.lowercase().contains(needle) ||
                t.description.lowercase().contains(needle) ||
                (isAr && (normalizeArabic(t.name).contains(normAr) || normalizeArabic(t.description).contains(normAr)))
        }
    }

    val entrySearchHits = remember(searchQuery, journal, excludePonder) {
        val raw = searchQuery.trim()
        val needle = raw.lowercase()
        val normAr = normalizeArabic(raw)
        val isAr = containsArabic(raw)
        if (needle.isEmpty() || excludePonder) emptyList()
        else journal.entries.filter { e ->
            e.title.lowercase().contains(needle) ||
                e.subtitle.lowercase().contains(needle) ||
                e.ref.lowercase().contains(needle) ||
                e.date.contains(needle) ||
                e.tags.any { it.lowercase().contains(needle) } ||
                e.sections.any {
                    it.label.lowercase().contains(needle) ||
                        it.body.lowercase().contains(needle) ||
                        (isAr && (normalizeArabic(it.label).contains(normAr) || normalizeArabic(it.body).contains(normAr)))
                }
        }.take(6)
    }

    fun openEntry(entry: JournalEntry, fromSearch: Boolean = false) {
        readEntries = journalRepository.markEntryRead(entry.id)
        openedFromSearch = fromSearch
        activeSheet = ActiveSheet.NONE
        route = Route.Entry(entry.id, entry.topicId)
    }

    fun openSurah(surahNum: Int, ayahNum: Int? = null, fromSearch: Boolean = false) {
        openedFromSearch = fromSearch
        activeSheet = ActiveSheet.NONE
        route = Route.SurahReader(surahNum, initialAyah = ayahNum)
    }

    fun navigateBack() {
        if (activeSheet != ActiveSheet.NONE) {
            activeSheet = ActiveSheet.NONE
            return
        }
        val shouldReopenSearch = openedFromSearch
        openedFromSearch = false
        route = when (val r = route) {
            Route.Home -> Route.Home
            Route.QuranList -> Route.Home
            is Route.SurahReader -> if (r.followRecitation) Route.Recitation else Route.QuranList
            Route.HadithCollections -> Route.Home
            is Route.HadithBooks -> Route.HadithCollections
            is Route.HadithReader -> Route.HadithBooks(r.collection)
            Route.Recitation -> Route.Home
            Route.Topics -> Route.Home
            is Route.Entries -> Route.Topics
            is Route.Entry -> Route.Entries(r.topicId)
        }
        if (shouldReopenSearch) {
            activeSheet = ActiveSheet.SEARCH
        }
    }

    fun navigateHome() {
        openedFromSearch = false
        activeSheet = ActiveSheet.NONE
        route = Route.Home
    }

    BackHandler(enabled = route !is Route.Home || activeSheet != ActiveSheet.NONE) {
        navigateBack()
    }

    CompositionLocalProvider(LocalJellyPressEnabled provides true) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Space stays dark across every theme mode; pause animation while swiping so GPU prioritizes 120Hz pager frames
        SpaceCanvas(
            palette = palette,
            reducedMotion = reducedMotion || isPagerSwiping,
            modifier = Modifier.layerBackdrop(spaceBackdrop),
        )

        // Opening emblem animation over live Space sky while DB loads
        androidx.compose.animation.AnimatedVisibility(
            visible = !isReady,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(420)),
        ) {
            val emblemScale by animateFloatAsState(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.68f, stiffness = 220f),
                label = "emblem_scale",
            )
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                ThemedAppEmblem(
                    palette = palette,
                    modifier = Modifier
                        .size(168.dp)
                        .scale(emblemScale),
                )
            }
        }

        // First-launch Salam setup & one-time Madani download
        if (isReady && showOnboarding) {
            var onboardingChoseTextMode by remember { mutableStateOf(false) }
            OnboardingScreen(
                palette = palette,
                themeMode = themeMode,
                mushafPaper = mushafPaper,
                arabicFont = arabicFont,
                arabicSize = arabicSize,
                translationSize = translationSize,
                tajweedEnabled = tajweedEnabled,
                translationCatalog = translationCatalog,
                catalogLoading = catalogLoading,
                downloadedEditions = downloadedEditions,
                activeTranslations = activeTranslations,
                madaniPack = madaniPack,
                sharedPages = sharedPages,
                onSelectTheme = { m ->
                    themeMode = m
                    journalRepository.setThemeMode(m.name)
                },
                onSelectPaper = { p ->
                    mushafPaper = p
                    journalRepository.setMushafPaper(p.name)
                },
                onSelectFont = { f ->
                    onboardingChoseTextMode = true
                    arabicFont = f
                    journalRepository.setArabicFont(f.name)
                    if (madaniEnabled) {
                        madaniEnabled = false
                        journalRepository.setMadaniEnabled(false)
                    }
                },
                onArabicSizeChange = { v ->
                    arabicSize = v
                    journalRepository.setArabicSize(v)
                },
                onTranslationSizeChange = { v ->
                    translationSize = v
                    journalRepository.setTranslationSize(v)
                },
                onTajweedChange = { v ->
                    tajweedEnabled = v
                    journalRepository.setTajweedEnabled(v)
                    if (v) {
                        onboardingChoseTextMode = true
                        arabicFont = ArabicFont.SCHEHERAZADE
                        journalRepository.setArabicFont(ArabicFont.SCHEHERAZADE.name)
                        if (madaniEnabled) {
                            madaniEnabled = false
                            journalRepository.setMadaniEnabled(false)
                        }
                    }
                },
                onLoadCatalog = {
                    if (!catalogLoading && translationCatalog.size <= 1) {
                        catalogLoading = true
                        appScope.launch {
                            translationCatalog = translationManager.loadCatalog()
                            catalogLoading = false
                        }
                    }
                },
                onDownloadTranslation = { ed ->
                    val ok = translationManager.downloadEdition(ed)
                    if (ok) {
                        downloadedEditions = translationManager.getDownloadedEditions()
                        val nextActive = activeTranslations + ed.id
                        activeTranslations = nextActive
                        journalRepository.setActiveTranslations(nextActive)
                    }
                    ok
                },
                onMadaniComplete = {
                    madaniCount = MadaniPackManager.TOTAL_PAGES
                    showMadaniPrompt = false
                    journalRepository.setMadaniPromptDone(true)
                    if (!onboardingChoseTextMode && !tajweedEnabled) {
                        madaniEnabled = true
                        journalRepository.setMadaniEnabled(true)
                    }
                    appScope.launch {
                        val widthPx = view.resources.displayMetrics.widthPixels
                        runCatching {
                            madaniPack.renderPageBitmap(1, 1, 1 in sharedPages, widthPx)
                            madaniPack.renderPageBitmap(2, 2, 2 in sharedPages, widthPx)
                        }
                    }
                },
                onFinish = {
                    journalRepository.setOnboardingDone(true)
                    showOnboarding = false
                },
            )
        }

        // Screen content (fades in smoothly after emblem finishes)
        androidx.compose.animation.AnimatedVisibility(
            visible = isReady && !showOnboarding,
            enter = fadeIn(tween(420)),
            exit = fadeOut(tween(180)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(nestedScrollConnection)
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp),
            ) {
            val transitionDensity = LocalDensity.current
            val forwardLiftPx = remember(transitionDensity) { with(transitionDensity) { 14.dp.roundToPx() } }
            val backDropPx = remember(transitionDensity) { with(transitionDensity) { (-8).dp.roundToPx() } }
            val silkEasing = remember { androidx.compose.animation.core.CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }
            AnimatedContent(
                targetState = route,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(150)).togetherWith(fadeOut(tween(120)))
                    } else {
                        val forward = targetState.depth() >= initialState.depth()
                        val liftPx = if (forward) forwardLiftPx else backDropPx
                        (fadeIn(tween(230, easing = silkEasing)) +
                            slideInVertically(tween(260, easing = silkEasing)) { liftPx } +
                            scaleIn(initialScale = 0.988f, animationSpec = tween(260, easing = silkEasing)))
                            .togetherWith(fadeOut(tween(120)))
                    }
                },
                label = "route_transition",
            ) { current ->
                when (current) {
                    Route.Home -> HomeScreen(
                        palette = palette,
                        backdrop = spaceBackdrop,
                        arabicFontFamily = quranFontFamily,
                        glassOpacity = glassOpacity,
                        glassBlur = glassBlur,
                        rimGlow = rimGlow,
                        surahCount = surahs.size,
                        topicCount = journal.entries.size,
                        onOpenQuran = { route = Route.QuranList },
                        onOpenHadith = { route = Route.HadithCollections },
                        onOpenRecitation = { route = Route.Recitation },
                        onOpenPonder = { route = Route.Topics },
                    )

                    Route.Recitation -> RecitationScreen(
                        palette = palette,
                        arabicFontFamily = quranFontFamily,
                        surahs = surahs,
                        state = recitationState,
                        downloadedSurahs = downloadedRecitationSurahs,
                        downloadingSurah = downloadingRecitationSurah,
                        onOpenReciterPicker = { activeSheet = ActiveSheet.RECITER_PICKER },
                        onSetMode = { m -> recitationController.setMode(m) },
                        onPlaySurah = { sNum -> recitationController.playSurah(sNum, surahs) },
                        onTogglePlayPause = { recitationController.togglePlayPause() },
                        onSeekTo = { ms -> recitationController.seekTo(ms) },
                        onSkipPrev = { recitationController.skipPrev() },
                        onSkipNext = { recitationController.skipNext() },
                        onCycleSpeed = { recitationController.cycleSpeed() },
                        onCycleRepeat = { recitationController.cycleRepeat() },
                        onDownloadActiveSurah = { sNum ->
                            val rec = recitationState.reciter
                            if (downloadingRecitationSurah == null) {
                                downloadingRecitationSurah = sNum
                                appScope.launch {
                                    recitationRepository.downloadSurah(rec, sNum)
                                    downloadingRecitationSurah = null
                                    downloadedRecitationSurahs = recitationRepository.downloadedSurahs(rec.id)
                                }
                            }
                        },
                        onFollowSurah = { sNum ->
                            val targetMode = if (recitationState.reciter.supportsAyahByAyah) {
                                RecitationMode.AYAH_BY_AYAH
                            } else {
                                RecitationMode.FULL_SURAH
                            }
                            if (recitationState.surahNumber != sNum || !recitationState.isPlaying || recitationState.mode != targetMode) {
                                recitationController.playSurah(sNum, surahs, modeOverride = targetMode)
                            }
                            route = Route.SurahReader(sNum, followRecitation = true)
                        },
                    )

                    Route.HadithCollections -> HadithCollectionsScreen(
                        palette = palette,
                        arabicFontFamily = quranFontFamily,
                        collections = hadithCollections,
                        onPickCollection = { colId -> route = Route.HadithBooks(colId) },
                    )

                    is Route.HadithBooks -> HadithBooksScreen(
                        palette = palette,
                        arabicFontFamily = quranFontFamily,
                        collectionId = current.collection,
                        collectionMeta = hadithCollections.firstOrNull { it.id == current.collection },
                        hadithRepository = hadithRepository,
                        onPickBook = { bookNum -> route = Route.HadithReader(current.collection, bookNum) },
                    )

                    is Route.HadithReader -> HadithReaderScreen(
                        palette = palette,
                        arabicFontFamily = quranFontFamily,
                        arabicSize = arabicSize,
                        translationSize = translationSize,
                        collectionId = current.collection,
                        bookNumber = current.bookNumber,
                        initialHadith = current.initialHadith,
                        hadithRepository = hadithRepository,
                        hadithTranslationManager = hadithTranslationManager,
                        activeLanguageCode = hadithLanguageCode,
                        activeEditionRefreshKey = hadithEditionRefreshKey,
                        highlightHadithNumber = current.initialHadith,
                    )

                    Route.QuranList -> QuranSurahListScreen(
                        palette = palette,
                        glassOpacity = glassOpacity,
                        rimGlow = rimGlow,
                        surahs = surahs,
                        onPickSurah = ::openSurah,
                    )

                    is Route.SurahReader -> SurahReaderScreen(
                        palette = palette,
                        mushafPaper = mushafPaper,
                        arabicFontFamily = quranFontFamily,
                        surahs = surahs,
                        sharedPages = sharedPages,
                        initialSurah = current.surahNumber,
                        initialAyah = current.initialAyah,
                        followRecitation = current.followRecitation,
                        followAyah = if (current.followRecitation && recitationState.surahNumber == current.surahNumber) {
                            recitationState.currentAyah
                        } else {
                            null
                        },
                        restoreLastPosition = current.restoreLastPosition,
                        savedItem = journalRepository.getLastReadItem(),
                        savedOffset = journalRepository.getLastReadOffset(),
                        onPersistLastRead = { s, item, off ->
                            journalRepository.saveLastRead(s, item, off)
                            lastReadSurah = s
                        },
                        arabicSize = arabicSize,
                        translationMode = translationMode,
                        translationSize = translationSize,
                        activeTranslations = activeTranslations,
                        downloadedEditions = downloadedEditions,
                        translationManager = translationManager,
                        tajweedEnabled = tajweedEnabled,
                        useMadani = madaniEnabled && madaniCount == MadaniPackManager.TOTAL_PAGES,
                        madaniPack = madaniPack,
                        quranRepository = quranRepository,
                        onSwipingChanged = { isPagerSwiping = it },
                    )

                    Route.Topics -> EntriesScreen(
                        palette = palette,
                        glassOpacity = glassOpacity,
                        rimGlow = rimGlow,
                        topicName = "Ponder",
                        entries = journal.entries,
                        onPickEntry = ::openEntry,
                    )

                    is Route.Entries -> {
                        val topic = journal.topics.firstOrNull { it.id == current.topicId }
                        val list = journal.entries.filter { it.topicId == current.topicId }
                        EntriesScreen(
                            palette = palette,
                            glassOpacity = glassOpacity,
                            rimGlow = rimGlow,
                            topicName = topic?.name ?: "Entries",
                            entries = list,
                            onPickEntry = ::openEntry,
                        )
                    }

                    is Route.Entry -> {
                        val entry = journal.entries.firstOrNull { it.id == current.entryId }
                        if (entry != null) {
                            EntryReaderScreen(
                                palette = palette,
                                entry = entry,
                                ayahMap = loadedAyahs,
                                arabicSize = arabicSize,
                                translationSize = translationSize,
                                arabicFontFamily = if (fontScope == FontScope.BOTH) quranFontFamily else null,
                            )
                        }
                    }
                }
            }
        }
        }

        // One-time first-launch Madani 1441H download prompt (No falls back to Scheherazade)
        androidx.compose.animation.AnimatedVisibility(
            visible = isReady && !showOnboarding && showMadaniPrompt,
            enter = fadeIn(tween(240)),
            exit = fadeOut(tween(180)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassSurface(
                            palette = palette,
                            shape = RoundedCornerShape(24.dp),
                            opacity = glassOpacity,
                            rimGlow = rimGlow,
                            strong = true,
                            backdrop = spaceBackdrop,
                            blurDp = glassBlur,
                        )
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "One time download needed",
                        color = palette.arabicInk,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (madaniDownloading) {
                        val fraction = (madaniCount.toFloat() / MadaniPackManager.TOTAL_PAGES.toFloat()).coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(CircleShape)
                                    .background(palette.chipBg),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction)
                                        .height(8.dp)
                                        .clip(CircleShape)
                                        .background(palette.accent),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "$madaniCount / ${MadaniPackManager.TOTAL_PAGES}",
                                    color = palette.accentText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = "${(fraction * 100).toInt()}%",
                                    color = palette.dimInk,
                                    fontSize = 12.sp,
                                )
                            }
                        }
                    } else {
                        if (madaniError != null) {
                            Text(text = madaniError!!, color = palette.accentText, fontSize = 12.sp)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.chipBg)
                                    .border(1.dp, palette.divider, RoundedCornerShape(12.dp))
                                    .jellyClickable {
                                        journalRepository.setMadaniPromptDone(true)
                                        journalRepository.setMadaniEnabled(false)
                                        madaniEnabled = false
                                        showMadaniPrompt = false
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("Cancel", color = palette.englishInk, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.accentSoft)
                                    .border(1.dp, palette.accent, RoundedCornerShape(12.dp))
                                    .jellyClickable {
                                        journalRepository.setMadaniPromptDone(true)
                                        if (!madaniDownloading) {
                                            madaniDownloading = true
                                            madaniError = null
                                            appScope.launch {
                                                val ok = madaniPack.downloadAll(sharedPages) { done, _ -> madaniCount = done }
                                                madaniDownloading = false
                                                if (ok) {
                                                    madaniCount = MadaniPackManager.TOTAL_PAGES
                                                    madaniEnabled = true
                                                    journalRepository.setMadaniEnabled(true)
                                                    showMadaniPrompt = false
                                                } else {
                                                    madaniError = "Incomplete ($madaniCount/${MadaniPackManager.TOTAL_PAGES})"
                                                }
                                            }
                                        }
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("Download", color = palette.accentText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }

        // Dim backdrop for Search / Settings sheets
        AnimatedVisibility(
            visible = activeSheet != ActiveSheet.NONE,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.28f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { activeSheet = ActiveSheet.NONE },
            )
        }

        // Bottom dock (sheets + floating bar) lifts cleanly above the keyboard via imePadding()
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = activeSheet == ActiveSheet.SEARCH,
                    enter = fadeIn(tween(180)) + slideInVertically(
                        spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                    ) { it / 4 },
                    exit = fadeOut(tween(140)) + slideOutVertically { it / 4 },
                ) {
                    SearchSheet(
                        palette = palette,
                        backdrop = spaceBackdrop,
                        glassOpacity = glassOpacity,
                        glassBlur = glassBlur,
                        rimGlow = rimGlow,
                        query = searchQuery,
                        shortcutHit = shortcutHit,
                        excludeQuran = excludeQuran,
                        excludeHadith = excludeHadith,
                        excludePonder = excludePonder,
                        surahHits = surahSearchHits,
                        ayahHits = ayahResults,
                        translatedAyahHits = translatedAyahResults,
                        hadithHits = hadithResults,
                        translatedHadithHits = translatedHadithResults,
                        topicHits = topicSearchHits,
                        entryHits = entrySearchHits,
                        onToggleQuran = { excludeQuran = !excludeQuran },
                        onToggleHadith = { excludeHadith = !excludeHadith },
                        onTogglePonder = { excludePonder = !excludePonder },
                        onQueryChange = { searchQuery = it },
                        onPickShortcut = { sc ->
                            when (sc) {
                                is SearchShortcut.AyahRef -> openSurah(sc.surah, sc.ayah, fromSearch = true)
                                is SearchShortcut.SurahRef -> openSurah(sc.surah, fromSearch = true)
                                is SearchShortcut.JuzRef -> {
                                    val target = surahs.firstOrNull { sc.juz in it.juzStart..it.juzEnd }?.number ?: 1
                                    openSurah(target, fromSearch = true)
                                }
                                is SearchShortcut.HadithRef -> {
                                    appScope.launch {
                                        val found = hadithRepository.getHadith(sc.collection, sc.number)
                                        if (found != null) {
                                            openedFromSearch = true
                                            activeSheet = ActiveSheet.NONE
                                            route = Route.HadithReader(found.collection, found.bookNumber, found.hadithNumber)
                                        }
                                    }
                                }
                            }
                        },
                        onPickSurah = { openSurah(it, fromSearch = true) },
                        onPickAyah = { openSurah(it.surah, it.ayah, fromSearch = true) },
                        onPickTranslatedAyah = { openSurah(it.surah, it.ayah, fromSearch = true) },
                        onPickHadith = { h ->
                            openedFromSearch = true
                            activeSheet = ActiveSheet.NONE
                            route = Route.HadithReader(h.collection, h.bookNumber, h.hadithNumber)
                        },
                        onPickTranslatedHadith = { th ->
                            appScope.launch {
                                val found = hadithRepository.getHadith(th.collection, th.hadithNumber)
                                if (found != null) {
                                    openedFromSearch = true
                                    activeSheet = ActiveSheet.NONE
                                    route = Route.HadithReader(found.collection, found.bookNumber, found.hadithNumber)
                                }
                            }
                        },
                        onPickTopic = { t ->
                            openedFromSearch = true
                            activeSheet = ActiveSheet.NONE
                            route = Route.Entries(t.id)
                        },
                        onPickEntry = { e -> openEntry(e, fromSearch = true) },
                        onClose = { activeSheet = ActiveSheet.NONE },
                    )
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = activeSheet == ActiveSheet.RECITER_PICKER,
                    enter = fadeIn(tween(180)) + slideInVertically(
                        spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                    ) { it / 4 },
                    exit = fadeOut(tween(140)) + slideOutVertically { it / 4 },
                ) {
                    ReciterPickerSheet(
                        palette = palette,
                        backdrop = spaceBackdrop,
                        glassOpacity = glassOpacity,
                        glassBlur = glassBlur,
                        rimGlow = rimGlow,
                        catalog = reciterCatalog,
                        catalogLoading = reciterCatalogLoading,
                        selectedReciterId = recitationState.reciter.id,
                        onLoadCatalog = {
                            if (!reciterCatalogLoading) {
                                reciterCatalogLoading = true
                                appScope.launch {
                                    reciterCatalog = recitationRepository.loadCatalog()
                                    reciterCatalogLoading = false
                                }
                            }
                        },
                        onPickReciter = { rec ->
                            recitationController.selectReciter(rec)
                            val activeSurah = recitationState.surahNumber
                            if (activeSurah != null) {
                                recitationController.playSurah(activeSurah, surahs)
                            }
                        },
                        onClose = { activeSheet = ActiveSheet.NONE },
                    )
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = activeSheet == ActiveSheet.HADITH_TRANSLATION_PICKER && route is Route.HadithReader,
                    enter = fadeIn(tween(180)) + slideInVertically(
                        spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                    ) { it / 4 },
                    exit = fadeOut(tween(140)) + slideOutVertically { it / 4 },
                ) {
                    val hr = route as? Route.HadithReader
                    if (hr != null) {
                        HadithTranslationSheet(
                            palette = palette,
                            backdrop = spaceBackdrop,
                            glassOpacity = glassOpacity,
                            glassBlur = glassBlur,
                            rimGlow = rimGlow,
                            collectionId = hr.collection,
                            activeLanguageCode = hadithLanguageCode,
                            catalog = hadithCatalog,
                            catalogLoading = hadithCatalogLoading,
                            downloadedIds = hadithDownloadedIds,
                            downloadingId = hadithDownloadingId,
                            onSelectLanguage = { code ->
                                hadithLanguageCode = code
                                journalRepository.setHadithLanguage(code)
                                hadithEditionRefreshKey++
                            },
                            onDownloadEdition = { ed ->
                                hadithDownloadingId = ed.id
                                appScope.launch {
                                    val ok = hadithTranslationManager.downloadEdition(ed)
                                    hadithDownloadingId = null
                                    if (ok) {
                                        hadithDownloadedIds = hadithTranslationManager.getDownloadedEditions().map { it.id }.toSet()
                                        hadithLanguageCode = ed.languageCode
                                        journalRepository.setHadithLanguage(ed.languageCode)
                                        hadithEditionRefreshKey++
                                        appScope.launch { hadithTranslationManager.warmCache() }
                                    }
                                }
                            },
                            onDeleteEdition = { id ->
                                appScope.launch {
                                    hadithTranslationManager.deleteEdition(id)
                                    hadithDownloadedIds = hadithTranslationManager.getDownloadedEditions().map { it.id }.toSet()
                                    if (hadithTranslationManager.findDownloadedForLanguage(hr.collection, hadithLanguageCode) == null) {
                                        hadithLanguageCode = "en"
                                        journalRepository.setHadithLanguage("en")
                                    }
                                    hadithEditionRefreshKey++
                                }
                            },
                            onLoadCatalog = {
                                if (!hadithCatalogLoading) {
                                    hadithCatalogLoading = true
                                    appScope.launch {
                                        hadithCatalog = hadithTranslationManager.loadCatalog()
                                        hadithCatalogLoading = false
                                    }
                                }
                            },
                            onClose = { activeSheet = ActiveSheet.NONE },
                        )
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = activeSheet == ActiveSheet.TRANSLATION_PICKER,
                    enter = fadeIn(tween(180)) + slideInVertically(
                        spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                    ) { it / 4 },
                    exit = fadeOut(tween(140)) + slideOutVertically { it / 4 },
                ) {
                    TranslationPickerSheet(
                        palette = palette,
                        backdrop = spaceBackdrop,
                        glassOpacity = glassOpacity,
                        glassBlur = glassBlur,
                        rimGlow = rimGlow,
                        downloaded = downloadedEditions,
                        activeIds = activeTranslations,
                        onToggle = { id ->
                            val next = if (id in activeTranslations) {
                                if (activeTranslations.size > 1) activeTranslations - id else activeTranslations
                            } else {
                                activeTranslations + id
                            }
                            activeTranslations = next
                            journalRepository.setActiveTranslations(next)
                        },
                        onOpenTranslations = {
                            openTranslationsOnSettings = true
                            activeSheet = ActiveSheet.SETTINGS
                            if (translationCatalog.size <= 1 && !catalogLoading) {
                                catalogLoading = true
                                appScope.launch {
                                    translationCatalog = translationManager.loadCatalog()
                                    catalogLoading = false
                                }
                            }
                        },
                        onClose = { activeSheet = ActiveSheet.NONE },
                    )
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = activeSheet == ActiveSheet.SETTINGS,
                    enter = fadeIn(tween(180)) + slideInVertically(
                        spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                    ) { it / 4 },
                    exit = fadeOut(tween(140)) + slideOutVertically { it / 4 },
                ) {
                    SettingsSheet(
                        palette = palette,
                        backdrop = spaceBackdrop,
                        themeMode = themeMode,
                        accentPreset = accentPreset,
                        glassOpacity = glassOpacity,
                        glassBlur = glassBlur,
                        rimGlow = rimGlow,
                        arabicSize = arabicSize,
                        translationSize = translationSize,
                        backHoldMs = backHoldMs,
                        mushafPaper = mushafPaper,
                        arabicFont = arabicFont,
                        fontScope = fontScope,
                        tajweedEnabled = tajweedEnabled,
                        madaniEnabled = madaniEnabled,
                        madaniCount = madaniCount,
                        madaniDownloading = madaniDownloading,
                        madaniError = madaniError,
                        translationCatalog = translationCatalog,
                        catalogLoading = catalogLoading,
                        downloadedEditions = downloadedEditions,
                        downloadingEditionId = downloadingEditionId,
                        initialTranslationsOpen = openTranslationsOnSettings,
                        onConsumedInitialTranslations = { openTranslationsOnSettings = false },
                        onLoadCatalog = {
                            if (translationCatalog.size <= 1 && !catalogLoading) {
                                catalogLoading = true
                                appScope.launch {
                                    translationCatalog = translationManager.loadCatalog()
                                    catalogLoading = false
                                }
                            }
                        },
                        onDownloadEdition = { ed ->
                            if (downloadingEditionId == null) {
                                downloadingEditionId = ed.id
                                appScope.launch {
                                    val ok = translationManager.downloadEdition(ed)
                                    downloadingEditionId = null
                                    if (ok) {
                                        downloadedEditions = translationManager.getDownloadedEditions()
                                        appScope.launch { translationManager.warmCache() }
                                    }
                                }
                            }
                        },
                        onDeleteEdition = { id ->
                            appScope.launch {
                                translationManager.deleteEdition(id)
                                downloadedEditions = translationManager.getDownloadedEditions()
                                val next = (activeTranslations - id).ifEmpty { setOf(TranslationManager.BUILTIN_SAHIH_ID) }
                                activeTranslations = next
                                journalRepository.setActiveTranslations(next)
                            }
                        },
                        reducedMotion = reducedMotion,
                        onSelectMode = { m ->
                            themeMode = m
                            journalRepository.setThemeMode(m.name)
                        },
                        onSelectAccent = { a ->
                            accentPreset = a
                            journalRepository.setAccent(a.name)
                        },
                        onOpacityChange = {},
                        onBlurChange = {},
                        onRimGlowChange = {},
                        onArabicSizeChange = { v ->
                            arabicSize = v
                            journalRepository.setArabicSize(v)
                        },
                        onTranslationSizeChange = { v ->
                            translationSize = v
                            journalRepository.setTranslationSize(v)
                        },
                        onBackHoldMsChange = {},
                        onMushafPaperChange = { p ->
                            mushafPaper = p
                            journalRepository.setMushafPaper(p.name)
                        },
                        onArabicFontChange = { f ->
                            arabicFont = f
                            journalRepository.setArabicFont(f.name)
                            if (madaniEnabled) {
                                madaniEnabled = false
                                journalRepository.setMadaniEnabled(false)
                            }
                        },
                        onFontScopeChange = { sc ->
                            fontScope = sc
                            journalRepository.setFontScope(sc.name)
                        },
                        onTajweedChange = { v ->
                            tajweedEnabled = v
                            journalRepository.setTajweedEnabled(v)
                            if (v) {
                                // Color coding uses Unicode tajweed text: default switch to Scheherazade
                                arabicFont = ArabicFont.SCHEHERAZADE
                                journalRepository.setArabicFont(ArabicFont.SCHEHERAZADE.name)
                                if (madaniEnabled) {
                                    madaniEnabled = false
                                    journalRepository.setMadaniEnabled(false)
                                }
                            }
                        },
                        onMadaniToggle = { v ->
                            madaniEnabled = v
                            journalRepository.setMadaniEnabled(v)
                        },
                        onMadaniDownload = {
                            if (!madaniDownloading) {
                                madaniDownloading = true
                                madaniError = null
                                appScope.launch {
                                    val ok = madaniPack.downloadAll(sharedPages) { done, _ ->
                                        madaniCount = done
                                    }
                                    madaniDownloading = false
                                    if (ok) {
                                        madaniCount = MadaniPackManager.TOTAL_PAGES
                                        madaniEnabled = true
                                        journalRepository.setMadaniEnabled(true)
                                    } else {
                                        madaniError = "Incomplete — tap to resume ($madaniCount/${MadaniPackManager.TOTAL_PAGES})"
                                    }
                                }
                            }
                        },
                        onMadaniDelete = {
                            appScope.launch {
                                madaniPack.deletePack()
                                madaniCount = 0
                                madaniEnabled = false
                                madaniError = null
                                journalRepository.setMadaniEnabled(false)
                            }
                        },
                        onReducedMotionChange = {},
                        onRunSetupAgain = {
                            activeSheet = ActiveSheet.NONE
                            journalRepository.setOnboardingDone(false)
                            showOnboarding = true
                        },
                        onClose = { activeSheet = ActiveSheet.NONE },
                    )
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = isReady && !showOnboarding && recitationState.surahNumber != null && route !is Route.Recitation && activeSheet == ActiveSheet.NONE,
                enter = fadeIn(tween(180)) + slideInVertically { it / 2 },
                exit = fadeOut(tween(140)) + slideOutVertically { it / 2 },
            ) {
                RecitationMiniPlayer(
                    palette = palette,
                    backdrop = spaceBackdrop,
                    glassOpacity = glassOpacity,
                    glassBlur = if (isPagerSwiping) 0 else glassBlur,
                    rimGlow = rimGlow,
                    state = recitationState,
                    onOpenPlayer = { route = Route.Recitation },
                    onTogglePlayPause = { recitationController.togglePlayPause() },
                    onClose = { recitationController.stopAndClear() },
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            AnimatedVisibility(
                visible = isReady && !showOnboarding && (bottomBarVisible || activeSheet != ActiveSheet.NONE || route is Route.Home),
                enter = fadeIn(tween(180)) + slideInVertically(
                    spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                ) { it },
                exit = fadeOut(tween(150)) + slideOutVertically(tween(200)) { it },
            ) {
                BottomMainBar(
                    palette = palette,
                    backdrop = spaceBackdrop,
                    glassOpacity = glassOpacity,
                    glassBlur = if (isPagerSwiping) 0 else glassBlur,
                    rimGlow = rimGlow,
                    showBack = route !is Route.Home,
                    showBook = lastReadSurah > 0 && route is Route.QuranList,
                    showRecitation = route is Route.SurahReader,
                    recitationPlaying = recitationState.isPlaying,
                    showTranslationToggle = route is Route.SurahReader || route is Route.HadithReader,
                    translationMode = if (route is Route.HadithReader) hadithLanguageCode != "en" else translationMode,
                    backHoldMs = backHoldMs,
                    settingsOpen = activeSheet == ActiveSheet.SETTINGS,
                    onBackClick = ::navigateBack,
                    onBackLongClick = ::navigateHome,
                    onBookClick = {
                        if (lastReadSurah > 0) {
                            route = Route.SurahReader(lastReadSurah, restoreLastPosition = true)
                        }
                    },
                    onRecitationClick = {
                        val currentSurah = (route as? Route.SurahReader)?.surahNumber
                        if (currentSurah != null && recitationState.surahNumber == null) {
                            recitationController.playSurah(currentSurah, surahs)
                        }
                        route = Route.Recitation
                    },
                    onToggleTranslation = {
                        if (route is Route.HadithReader) {
                            activeSheet = if (activeSheet == ActiveSheet.HADITH_TRANSLATION_PICKER) {
                                ActiveSheet.NONE
                            } else {
                                ActiveSheet.HADITH_TRANSLATION_PICKER
                            }
                        } else {
                            val next = !translationMode
                            translationMode = next
                            journalRepository.setTranslationMode(next)
                        }
                    },
                    onLongPressTranslation = {
                        if (route is Route.HadithReader) {
                            activeSheet = if (activeSheet == ActiveSheet.HADITH_TRANSLATION_PICKER) {
                                ActiveSheet.NONE
                            } else {
                                ActiveSheet.HADITH_TRANSLATION_PICKER
                            }
                        } else {
                            activeSheet = if (activeSheet == ActiveSheet.TRANSLATION_PICKER) {
                                ActiveSheet.NONE
                            } else {
                                ActiveSheet.TRANSLATION_PICKER
                            }
                        }
                    },
                    onSearchClick = {
                        activeSheet = if (activeSheet == ActiveSheet.SEARCH) ActiveSheet.NONE else ActiveSheet.SEARCH
                    },
                    onSettingsClick = {
                        activeSheet = if (activeSheet == ActiveSheet.SETTINGS) ActiveSheet.NONE else ActiveSheet.SETTINGS
                    },
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                )
            }
        }
    }
    }
}

@Composable
internal fun ThemedAppEmblem(
    palette: SpacePalette,
    modifier: Modifier = Modifier,
) {
    Image(
        painter = painterResource(id = R.drawable.ic_launcher_foreground),
        contentDescription = "Al-Quran",
        colorFilter = ColorFilter.tint(palette.emblemInk),
        modifier = modifier,
    )
}

@Composable
private fun HomeScreen(
    palette: SpacePalette,
    backdrop: com.kyant.backdrop.Backdrop,
    arabicFontFamily: androidx.compose.ui.text.font.FontFamily,
    glassOpacity: Float,
    glassBlur: Int,
    rimGlow: Boolean,
    surahCount: Int,
    topicCount: Int,
    onOpenQuran: () -> Unit,
    onOpenHadith: () -> Unit,
    onOpenRecitation: () -> Unit,
    onOpenPonder: () -> Unit,
) {
    val silver = palette.emblemInk
    Box(modifier = Modifier.fillMaxSize()) {
        // App emblem pinned at top center
        ThemedAppEmblem(
            palette = palette,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 8.dp)
                .size(128.dp),
        )
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
            content = {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                        color = silver.copy(alpha = 0.78f),
                        fontFamily = arabicFontFamily,
                        fontSize = 24.sp,
                        modifier = Modifier.padding(bottom = 34.dp),
                    )
                }
                HomePill(
                    palette = palette,
                    arabicFontFamily = arabicFontFamily,
                    silver = silver,
                    title = "Quran",
                    arabicLabel = "القرآن",
                    meta = if (surahCount > 0) "$surahCount surahs" else "",
                    onClick = onOpenQuran,
                )
                Spacer(Modifier.height(16.dp))
                HomePill(
                    palette = palette,
                    arabicFontFamily = arabicFontFamily,
                    silver = silver,
                    title = "Hadith",
                    arabicLabel = "الحديث",
                    meta = "",
                    onClick = onOpenHadith,
                )
                Spacer(Modifier.height(16.dp))
                HomePill(
                    palette = palette,
                    arabicFontFamily = arabicFontFamily,
                    silver = silver,
                    title = "Recitation",
                    arabicLabel = "التلاوة",
                    meta = "",
                    onClick = onOpenRecitation,
                )
                Spacer(Modifier.height(16.dp))
                HomePill(
                    palette = palette,
                    arabicFontFamily = arabicFontFamily,
                    silver = silver,
                    title = "Ponder",
                    arabicLabel = "تدبّر",
                    meta = if (topicCount > 0) "$topicCount ${if (topicCount == 1) "ponder" else "ponders"}" else "",
                    onClick = onOpenPonder,
                )
            },
        )
    }
}

@Composable
private fun HomePill(
    palette: SpacePalette,
    arabicFontFamily: androidx.compose.ui.text.font.FontFamily,
    silver: Color,
    title: String,
    arabicLabel: String,
    meta: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .jellyClickable(onClick = onClick)
            .fillMaxWidth()
            .height(76.dp)
            .vellumSurface(palette, RoundedCornerShape(18.dp), strong = true)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                color = palette.arabicInk,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
            )
            if (meta.isNotEmpty()) {
                Text(text = meta, color = palette.dimInk, fontSize = 12.sp)
            }
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Text(
                text = arabicLabel,
                color = silver.copy(alpha = 0.88f),
                fontFamily = arabicFontFamily,
                fontSize = 22.sp,
            )
        }
    }
}

@Composable
private fun SpaceHeaderBadge(text: String, palette: SpacePalette, centered: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 14.dp),
        horizontalArrangement = if (centered) Arrangement.Center else Arrangement.End,
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(palette.chipBg)
                .border(1.dp, palette.divider, CircleShape)
                .padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
            Text(
                text = text,
                color = palette.arabicInk,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun QuranSurahListScreen(
    palette: SpacePalette,
    glassOpacity: Float,
    rimGlow: Boolean,
    surahs: List<SurahMeta>,
    onPickSurah: (Int) -> Unit,
) {
    val grouped = remember(surahs) { surahs.groupBy { it.juzStart }.toSortedMap() }
    val listState = rememberLazyListState()

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(top = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            grouped.forEach { (juz, list) ->
            item(key = "juz_$juz", contentType = "juz_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (juz == 1) 2.dp else 12.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "JUZ $juz",
                        color = palette.spaceLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                    )
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = palette.spaceLine,
                    )
                }
            }

            items(list, key = { "surah_${it.number}" }, contentType = { "surah_row" }) { surah ->
                Row(
                    modifier = Modifier
                        .jellyClickable { onPickSurah(surah.number) }
                        .fillMaxWidth()
                        .fastGlassRow(palette, RoundedCornerShape(16.dp), opacity = glassOpacity, rimGlow = rimGlow)
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(palette.chipBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = surah.number.toString(),
                            color = palette.dimInk,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = surah.nameEn,
                            color = palette.arabicInk,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = "${surah.revelationLabel} · ${surah.ayahCount} ayahs · ${surah.juzSpanLabel}",
                            color = palette.dimInk,
                            fontSize = 11.sp,
                        )
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = surah.nameAr,
                            color = palette.arabicInk,
                            fontSize = 19.sp,
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(92.dp)) }
        }
        DraggableScrollbar(
            listState = listState,
            thumbColor = palette.accent,
            activeThumbColor = palette.accentText,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(top = 14.dp, bottom = 84.dp, end = 0.dp),
        )
    }
}

@Composable
private fun SurahReaderScreen(
    palette: SpacePalette,
    mushafPaper: MushafPaper,
    arabicFontFamily: androidx.compose.ui.text.font.FontFamily,
    surahs: List<SurahMeta>,
    sharedPages: Set<Int>,
    initialSurah: Int,
    initialAyah: Int? = null,
    followRecitation: Boolean = false,
    followAyah: Int? = null,
    restoreLastPosition: Boolean,
    savedItem: Int,
    savedOffset: Int,
    onPersistLastRead: (surah: Int, itemIndex: Int, scrollOffset: Int) -> Unit,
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
    onSwipingChanged: (Boolean) -> Unit = {},
) {
    if (surahs.isEmpty()) return
    val effectiveUseMadani = useMadani && !translationMode && !followRecitation
    val readerFontFamily = remember(translationMode, followRecitation, arabicFontFamily) {
        if (translationMode || followRecitation) ArabicFont.SCHEHERAZADE.toFontFamily() else arabicFontFamily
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
    val initialPage = remember(initialSurah, surahs) {
        (surahs.indexOfFirst { it.number == initialSurah }).coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { surahs.size })
    val activeMeta = surahs.getOrNull(pagerState.currentPage) ?: return

    LaunchedEffect(pagerState.isScrollInProgress) {
        onSwipingChanged(pagerState.isScrollInProgress)
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { onSwipingChanged(false) }
    }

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

        // Reverse layout so swipe LTR (right) goes to NEXT surah, swipe RTL (left) goes to PREVIOUS surah
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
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

                LaunchedEffect(meta.number, effectiveUseMadani, translationMode, activeTranslations) {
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
                    // Scroll to searched ayah, resume saved position, or start at top
                    if (initialAyah != null && meta.number == initialSurah && !effectiveUseMadani && ayahs.isNotEmpty()) {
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
                                            Image(
                                                bitmap = rendered.asImageBitmap(),
                                                contentDescription = "Madani 1441H page $pageNum",
                                                contentScale = ContentScale.FillWidth,
                                                colorFilter = ColorFilter.tint(paper.ink),
                                                modifier = Modifier.fillMaxWidth(),
                                            )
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
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (isHighlightedAyah) {
                                            Modifier.clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                            ) { highlightedAyah = null }
                                        } else {
                                            Modifier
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
}

@Composable
private fun EntriesScreen(
    palette: SpacePalette,
    glassOpacity: Float,
    rimGlow: Boolean,
    topicName: String,
    entries: List<JournalEntry>,
    onPickEntry: (JournalEntry) -> Unit,
) {
    val listState = rememberLazyListState()
    Column(modifier = Modifier.fillMaxSize()) {
        SpaceHeaderBadge(topicName, palette)
        Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(entries, key = { it.id }) { entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .jellyClickable { onPickEntry(entry) }
                        .glassSurface(palette, RoundedCornerShape(16.dp), opacity = glassOpacity, rimGlow = rimGlow)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = entry.title,
                        color = palette.arabicInk,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 19.sp,
                        modifier = Modifier.weight(1f).padding(end = 12.dp),
                    )
                    Text(text = entry.date, color = palette.dimInk, fontSize = 11.sp)
                }
            }
        }
        DraggableScrollbar(
            listState = listState,
            thumbColor = palette.accent,
            activeThumbColor = palette.accentText,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(top = 8.dp, bottom = 84.dp),
        )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EntryReaderScreen(
    palette: SpacePalette,
    entry: JournalEntry,
    ayahMap: Map<String, Ayah>,
    arabicSize: Int,
    translationSize: Int,
    arabicFontFamily: androidx.compose.ui.text.font.FontFamily?,
) {
    var footnotesOpen by remember(entry.id) { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    // Auto-scroll to bottom on expand, gently back up on collapse
    LaunchedEffect(footnotesOpen) {
        if (footnotesOpen) {
            delay(120)
            scrollState.animateScrollTo(scrollState.maxValue)
        } else if (scrollState.value > 0) {
            scrollState.animateScrollTo((scrollState.value - 220).coerceAtLeast(0))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState),
    ) {
        SpaceHeaderBadge(entry.ref, palette)

        Text(
            text = entry.title,
            color = palette.arabicInk,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 24.sp,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = entry.subtitle,
            color = palette.dimInk,
            fontSize = 12.sp,
            lineHeight = 18.sp,
        )

        if (entry.tags.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                entry.tags.forEach { tag ->
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.chipBg)
                            .border(1.dp, palette.divider, CircleShape)
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                    ) {
                        Text(text = tag, color = palette.englishInk, fontSize = 10.sp)
                    }
                }
            }
        }

        // Single opaque unified reading card for ayahs + prose
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp)
                .solidReadingSurface(palette, RoundedCornerShape(22.dp))
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            entry.ayahKeys.forEachIndexed { idx, key ->
                val ayah = ayahMap[key]
                if (ayah != null) {
                    val ar = if (
                        entry.stripBismillahFirst &&
                        idx == 0 &&
                        ayah.arabicUthmani.startsWith(QuranRepository.BISMILLAH_PREFIX)
                    ) {
                        ayah.arabicUthmani.removePrefix(QuranRepository.BISMILLAH_PREFIX).trim()
                    } else {
                        ayah.arabicUthmani
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = key,
                            color = palette.accentText,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.5.sp,
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = ar,
                                color = palette.arabicInk,
                                fontFamily = arabicFontFamily,
                                fontSize = (if (ar.length > 90) arabicSize - 4 else arabicSize - 1).coerceAtLeast(16).sp,
                                lineHeight = (if (ar.length > 90) arabicSize * 1.65f else arabicSize * 1.95f).sp,
                                textAlign = TextAlign.Right,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Text(
                            text = ayah.englishSahih,
                            color = palette.englishInk,
                            fontSize = translationSize.sp,
                            lineHeight = (translationSize * 1.62f).sp,
                        )
                        Spacer(Modifier.height(4.dp))
                        HorizontalDivider(color = palette.divider)
                    }
                }
            }

            // Embedded offline interactive visual sits above prose always
            if (entry.visualAsset.isNotBlank()) {
                PonderVisualCard(
                    assetPath = entry.visualAsset,
                    palette = palette,
                )
            }

            entry.sections.forEach { section ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = section.label.uppercase(),
                        color = palette.accentText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp,
                    )
                    Text(
                        text = section.body,
                        color = palette.englishInk,
                        fontSize = translationSize.sp,
                        lineHeight = (translationSize * 1.62f).sp,
                    )
                }
            }
        }

        // Separate solid Footnotes & Sources accordion (collapsed by default)
        Spacer(Modifier.height(12.dp))
        ExpandableSection(
            palette = palette,
            title = "Footnotes & Sources",
            summary = "",
            expanded = footnotesOpen,
            solid = true,
            onToggle = {
                footnotesOpen = !footnotesOpen
                scope.launch { /* handled by LaunchedEffect */ }
            },
        ) {
            if (entry.footnotes.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    entry.footnotes.forEach { note ->
                        Text(
                            text = note,
                            color = palette.dimInk,
                            fontSize = 11.5.sp,
                            lineHeight = 17.sp,
                        )
                    }
                }
            } else {
                val refs = if (entry.ayahKeys.isNotEmpty()) {
                    entry.ayahKeys.joinToString(", ")
                } else {
                    "Corpus query (DuckDB morphology)"
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("[1] Ayahs: $refs", color = palette.dimInk, fontSize = 11.5.sp, lineHeight = 17.sp)
                    Text(
                        "[2] Text: Uthmani Hafs & Sahih International (quran_core.db)",
                        color = palette.dimInk,
                        fontSize = 11.5.sp,
                        lineHeight = 17.sp,
                    )
                    Text(
                        "[3] Entry date: ${entry.date} · ${entry.sections.size} note block(s)",
                        color = palette.dimInk,
                        fontSize = 11.5.sp,
                        lineHeight = 17.sp,
                    )
                }
            }
        }
        Spacer(Modifier.height(96.dp))
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun PonderVisualCard(
    assetPath: String,
    palette: SpacePalette,
) {
    var contentHeightDp by remember(assetPath) { mutableIntStateOf(520) }
    val themeName = if (palette.mode == ThemeMode.LIGHT) "light" else "dark"
    val bgColorInt = AndroidColor.parseColor(if (palette.mode == ThemeMode.LIGHT) "#F4F6F4" else "#0A0F0D")
    val applyThemeJs = "document.documentElement.dataset.theme='$themeName';"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.readerSolid)
            .border(1.dp, palette.divider, RoundedCornerShape(16.dp)),
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .height(contentHeightDp.dp),
            factory = { ctx ->
                WebView(ctx).apply {
                    setBackgroundColor(bgColorInt)
                    isVerticalScrollBarEnabled = false
                    isHorizontalScrollBarEnabled = false
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = false
                    settings.allowFileAccess = true
                    settings.loadWithOverviewMode = false
                    settings.useWideViewPort = false
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            view?.evaluateJavascript(
                                "document.documentElement.dataset.theme=window.__qsTheme||'$themeName';",
                                null,
                            )
                            view?.postDelayed({
                                view.evaluateJavascript("document.documentElement.scrollHeight") { raw ->
                                    val h = raw?.trim('"')?.toFloatOrNull()?.toInt()
                                    if (h != null && h > 100) {
                                        contentHeightDp = (h + 8).coerceIn(360, 900)
                                    }
                                }
                            }, 200)
                        }
                    }
                    loadUrl("file:///android_asset/$assetPath")
                }
            },
            update = { webView ->
                webView.setBackgroundColor(bgColorInt)
                val target = "file:///android_asset/$assetPath"
                if (webView.url != target) {
                    webView.loadUrl(target)
                }
                webView.evaluateJavascript("window.__qsTheme='$themeName';$applyThemeJs", null)
            },
        )
    }
}

@Composable
private fun BottomMainBar(
    palette: SpacePalette,
    backdrop: com.kyant.backdrop.Backdrop,
    glassOpacity: Float,
    glassBlur: Int,
    rimGlow: Boolean,
    showBack: Boolean,
    showBook: Boolean,
    showRecitation: Boolean = false,
    recitationPlaying: Boolean = false,
    showTranslationToggle: Boolean,
    translationMode: Boolean,
    backHoldMs: Int,
    settingsOpen: Boolean,
    onBackClick: () -> Unit,
    onBackLongClick: () -> Unit,
    onBookClick: () -> Unit,
    onRecitationClick: () -> Unit = {},
    onToggleTranslation: () -> Unit,
    onLongPressTranslation: () -> Unit,
    onSearchClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val bouncyDp = spring<androidx.compose.ui.unit.Dp>(dampingRatio = 0.58f, stiffness = 380f)
    val bouncyFloat = spring<Float>(dampingRatio = 0.58f, stiffness = 380f)
    val backSize by animateDpAsState(if (showBack) 46.dp else 0.dp, bouncyDp, label = "back_w")
    val backGap by animateDpAsState(if (showBack) 10.dp else 0.dp, bouncyDp, label = "back_gap")
    val backScale by animateFloatAsState(if (showBack) 1f else 0.35f, bouncyFloat, label = "back_scale")
    val backAlpha by animateFloatAsState(if (showBack) 1f else 0f, tween(180), label = "back_alpha")
    val bookSize by animateDpAsState(if (showBook) 46.dp else 0.dp, bouncyDp, label = "book_w")
    val bookGap by animateDpAsState(if (showBook) 10.dp else 0.dp, bouncyDp, label = "book_gap")
    val bookScale by animateFloatAsState(if (showBook) 1f else 0.35f, bouncyFloat, label = "book_scale")
    val bookAlpha by animateFloatAsState(if (showBook) 1f else 0f, tween(180), label = "book_alpha")
    val recSize by animateDpAsState(if (showRecitation) 46.dp else 0.dp, bouncyDp, label = "rec_w")
    val recGap by animateDpAsState(if (showRecitation) 10.dp else 0.dp, bouncyDp, label = "rec_gap")
    val recScale by animateFloatAsState(if (showRecitation) 1f else 0.35f, bouncyFloat, label = "rec_scale")
    val recAlpha by animateFloatAsState(if (showRecitation) 1f else 0f, tween(180), label = "rec_alpha")
    val showTrBubble = !showBook && showTranslationToggle
    val trSize by animateDpAsState(if (showTrBubble) 46.dp else 0.dp, bouncyDp, label = "tr_w")
    val trGap by animateDpAsState(if (showTrBubble) 10.dp else 0.dp, bouncyDp, label = "tr_gap")
    val trScale by animateFloatAsState(if (showTrBubble) 1f else 0.35f, bouncyFloat, label = "tr_scale")
    val trAlpha by animateFloatAsState(if (showTrBubble) 1f else 0f, tween(180), label = "tr_alpha")
    var backPressed by remember { mutableStateOf(false) }
    var aaPressed by remember { mutableStateOf(false) }

    // Borderless independent floating glass bubbles
    Row(
        modifier = modifier.fillMaxWidth().height(50.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (backSize > 1.dp) {
            Box(
                modifier = Modifier
                    .size(width = backSize, height = 46.dp)
                    .scale(backScale)
                    .alpha(backAlpha)
                    .jellyPressScale(backPressed)
                    .glassSurface(palette, CircleShape, opacity = glassOpacity, rimGlow = rimGlow, strong = true, backdrop = backdrop, blurDp = glassBlur)
                    .pointerInput(showBack, backHoldMs) {
                        if (!showBack) return@pointerInput
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            backPressed = true
                            val up = withTimeoutOrNull(backHoldMs.toLong()) {
                                waitForUpOrCancellation()
                            }
                            if (up == null) {
                                // Hold threshold reached: haptic tick + jump straight to Home
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                scope.launch {
                                    delay(75L)
                                    onBackLongClick()
                                }
                                waitForUpOrCancellation()
                                backPressed = false
                            } else {
                                backPressed = false
                                scope.launch {
                                    delay(75L)
                                    onBackClick()
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                AlQuranIcons.Back(tint = palette.arabicInk, size = 19.dp)
            }
            Spacer(Modifier.width(backGap))
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .height(46.dp)
                .jellyClickable(scaleOnPress = true, clipShape = CircleShape, onClick = onSearchClick)
                .glassSurface(palette, CircleShape, opacity = glassOpacity, rimGlow = rimGlow, strong = true, backdrop = backdrop, blurDp = glassBlur),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            AlQuranIcons.Search(tint = palette.dimInk, size = 16.dp)
            Spacer(Modifier.width(8.dp))
            Text(text = "Search", color = palette.dimInk, fontSize = 13.5.sp)
        }

        if (bookSize > 1.dp) {
            Spacer(Modifier.width(bookGap))
            Box(
                modifier = Modifier
                    .size(width = bookSize, height = 46.dp)
                    .scale(bookScale)
                    .alpha(bookAlpha)
                    .jellyClickable(scaleOnPress = true, clipShape = CircleShape, onClick = onBookClick)
                    .glassSurface(palette, CircleShape, opacity = glassOpacity, rimGlow = rimGlow, strong = true, backdrop = backdrop, blurDp = glassBlur),
                contentAlignment = Alignment.Center,
            ) {
                AlQuranIcons.MushafBook(tint = palette.accentText, size = 18.dp)
            }
        }
        if (recSize > 1.dp) {
            Spacer(Modifier.width(recGap))
            Box(
                modifier = Modifier
                    .size(width = recSize, height = 46.dp)
                    .scale(recScale)
                    .alpha(recAlpha)
                    .jellyClickable(scaleOnPress = true, clipShape = CircleShape, onClick = onRecitationClick)
                    .glassSurface(palette, CircleShape, opacity = glassOpacity, rimGlow = rimGlow, strong = true, backdrop = backdrop, blurDp = glassBlur)
                    .then(if (recitationPlaying) Modifier.border(1.dp, palette.accent, CircleShape) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                if (recitationPlaying) {
                    AlQuranIcons.Pause(tint = palette.accentText, size = 16.dp)
                } else {
                    AlQuranIcons.Play(tint = palette.emblemInk, size = 16.dp)
                }
            }
        }
        if (trSize > 1.dp) {
            Spacer(Modifier.width(trGap))
            Box(
                modifier = Modifier
                    .size(width = trSize, height = 46.dp)
                    .scale(trScale)
                    .alpha(trAlpha)
                    .jellyPressScale(aaPressed)
                    .glassSurface(palette, CircleShape, opacity = glassOpacity, rimGlow = rimGlow, strong = true, backdrop = backdrop, blurDp = glassBlur)
                    .then(if (translationMode) Modifier.border(1.dp, palette.accent, CircleShape) else Modifier)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            aaPressed = true
                            val up = withTimeoutOrNull(320L) {
                                waitForUpOrCancellation()
                            }
                            if (up == null) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onLongPressTranslation()
                                waitForUpOrCancellation()
                                aaPressed = false
                            } else {
                                aaPressed = false
                                onToggleTranslation()
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                AlQuranIcons.ReadMode(
                    active = translationMode,
                    tint = if (translationMode) palette.accentText else palette.englishInk,
                    size = 18.dp,
                )
            }
        }

        Spacer(Modifier.width(10.dp))

        Box(
            modifier = Modifier
                .size(46.dp)
                .jellyClickable(scaleOnPress = true, clipShape = CircleShape, onClick = onSettingsClick)
                .glassSurface(palette, CircleShape, opacity = glassOpacity, rimGlow = rimGlow, strong = true, backdrop = backdrop, blurDp = glassBlur)
                .then(if (settingsOpen) Modifier.border(1.dp, palette.accent, CircleShape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            AlQuranIcons.Settings(
                tint = if (settingsOpen) palette.accentText else palette.englishInk,
                size = 18.dp,
            )
        }
    }
}


/** Compact multi-select checklist of downloaded translations opened via long-pressing the Aa toggle. */
@Composable
private fun TranslationPickerSheet(
    palette: SpacePalette,
    backdrop: com.kyant.backdrop.Backdrop,
    glassOpacity: Float,
    glassBlur: Int,
    rimGlow: Boolean,
    downloaded: List<TranslationEdition>,
    activeIds: Set<String>,
    onToggle: (String) -> Unit,
    onOpenTranslations: () -> Unit,
    onClose: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .heightIn(max = 420.dp)
            .glassSurface(palette, RoundedCornerShape(24.dp), opacity = glassOpacity, rimGlow = rimGlow, strong = true, backdrop = backdrop, blurDp = glassBlur)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Active Translations",
                color = palette.arabicInk,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "Done",
                color = palette.accentText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(CircleShape)
                    .jellyClickable(onClick = onClose)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        downloaded.forEach { ed ->
            val checked = ed.id in activeIds
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (checked) palette.accentSoft else palette.chipBg)
                    .border(1.dp, if (checked) palette.accent else palette.divider, RoundedCornerShape(12.dp))
                    .jellyClickable { onToggle(ed.id) }
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = ed.englishName,
                        color = if (checked) palette.accentText else palette.englishInk,
                        fontSize = 12.5.sp,
                        fontWeight = if (checked) FontWeight.Medium else FontWeight.Normal,
                    )
                    Text(
                        text = if (ed.builtIn) "Built-in offline" else ed.language.uppercase(),
                        color = palette.dimInk,
                        fontSize = 10.5.sp,
                    )
                }
                if (checked) {
                    AlQuranIcons.Check(tint = palette.accentText, size = 16.dp)
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.chipBg)
                .border(1.dp, palette.divider, RoundedCornerShape(12.dp))
                .jellyClickable(onClick = onOpenTranslations)
                .padding(vertical = 9.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "+ More Translations",
                color = palette.accentText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

