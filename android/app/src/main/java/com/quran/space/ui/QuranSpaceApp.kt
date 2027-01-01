package com.quran.space.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.TransformOrigin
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
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import android.app.Activity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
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
import com.quran.space.data.MadaniPackManager
import com.quran.space.data.QuranRepository
import com.quran.space.data.RecitationController
import com.quran.space.data.RecitationMode
import com.quran.space.data.RecitationRepository
import com.quran.space.data.Reciter
import com.quran.space.data.TranslationEdition
import com.quran.space.data.TranslationManager
import com.quran.space.data.SurahMeta
import com.quran.space.data.SearchShortcut
import com.quran.space.data.TranslatedAyahHit
import com.quran.space.data.TranslatedHadithHit
import com.quran.space.data.containsArabic
import com.quran.space.data.normalizeArabic
import com.quran.space.data.parseSearchShortcut
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.quran.space.ui.components.OnboardingScreen
import com.quran.space.ui.components.SpaceCanvas
import com.quran.space.ui.components.glassSurface
import com.quran.space.ui.components.vellumSurface
import com.quran.space.ui.theme.AccentPreset
import com.quran.space.ui.theme.ArabicFont
import com.quran.space.ui.theme.FontScope
import com.quran.space.ui.theme.MushafPaper
import com.quran.space.ui.theme.SpacePalette
import com.quran.space.ui.theme.ThemeMode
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
        val initialPage: Int? = null,
        val followRecitation: Boolean = false,
    ) : Route
    data object HadithCollections : Route
    data class HadithBooks(val collection: String) : Route
    data class HadithReader(
        val collection: String,
        val bookNumber: Int,
        val initialHadith: Double? = null,
    ) : Route
    data object Recitation : Route
    data object Topics : Route
    data class Entries(val topicId: String) : Route
    data class Entry(
        val entryId: String,
        val topicId: String,
    ) : Route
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
    var hadithInstalled by remember { mutableStateOf(hadithRepository.isInstalled()) }
    var hadithDownloading by remember { mutableStateOf(false) }
    var hadithDownloadedBytes by remember { mutableStateOf(0L) }
    var hadithTotalBytes by remember { mutableStateOf(0L) }
    var hadithError by remember { mutableStateOf<String?>(null) }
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
    var downloadingRecitationProgress by remember { mutableStateOf(0f) }
    var downloadingRecitationJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var pendingPlaySurah by remember { mutableStateOf<Int?>(null) }
    var recitationOpenInSettings by remember { mutableStateOf(false) }
    var recDownloadingId by remember { mutableStateOf<String?>(null) }
    var recPausedId by remember { mutableStateOf<String?>(null) }
    var recDownloadJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var recDownloadDone by remember { mutableIntStateOf(0) }
    var recDownloadTotal by remember { mutableIntStateOf(0) }
    var recDownloadError by remember { mutableStateOf<String?>(null) }
    var recDeleteRefresh by remember { mutableIntStateOf(0) }
    var reciterQuery by remember { mutableStateOf("") }
    var sharedPages by remember { mutableStateOf<Set<Int>>(emptySet()) }
    val surahListState = rememberLazyListState()
    var lastReadSurah by remember { mutableIntStateOf(journalRepository.getLastReadSurah()) }
    var bookmarks by remember { mutableStateOf(journalRepository.getBookmarks()) }
    var bookmarkPins by remember { mutableStateOf(journalRepository.getBookmarkPins()) }
    var bookmarksOpen by remember { mutableStateOf(false) }
    var activeReaderSurah by remember { mutableIntStateOf(0) }
    var journal by remember { mutableStateOf(JournalData(emptyList(), emptyList())) }
    var pendingNewEntryIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var pendingNewPopupEntry by remember { mutableStateOf<JournalEntry?>(null) }
    var pendingNewPopupCount by remember { mutableIntStateOf(0) }
    var isReady by remember { mutableStateOf(false) }
    var route by remember { mutableStateOf<Route>(Route.Home) }
    var previousRouteBeforeRecitation by remember { mutableStateOf<Route>(Route.Home) }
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
        // Restore last chosen Qari if saved
        journalRepository.getReciterId()?.let { savedId ->
            recitationRepository.featuredReciters().firstOrNull { it.id == savedId }?.let { rec ->
                recitationController.selectReciter(rec)
            }
        }
        val elapsed = System.currentTimeMillis() - start
        val minDisplayMs = if (reducedMotion) 250L else 950L
        if (elapsed < minDisplayMs) delay(minDisplayMs - elapsed)
        isReady = true
        // Warm installed translation packs, catalog, Arabic fonts, remote Ponder, and opening Surah/Madani pages in background
        val screenWidthPx = view.resources.displayMetrics.widthPixels
        appScope.launch {
            val existingIds = journal.entries.map { it.id }.toSet()
            journalRepository.syncRemoteJournal().onSuccess { updated ->
                val added = updated.entries.filter { it.id !in existingIds }
                journal = updated
                if (existingIds.isNotEmpty() && added.isNotEmpty()) {
                    pendingNewEntryIds = pendingNewEntryIds + added.map { it.id }
                    pendingNewPopupCount = pendingNewEntryIds.size
                    pendingNewPopupEntry = added.first()
                }
            }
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
    LaunchedEffect(searchQuery, excludeHadith, hadithInstalled) {
        val trimmed = searchQuery.trim()
        if (trimmed.isEmpty() || excludeHadith || !hadithInstalled) {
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
            is Route.SurahReader -> Route.QuranList
            Route.HadithCollections -> Route.Home
            is Route.HadithBooks -> Route.HadithCollections
            is Route.HadithReader -> Route.HadithBooks(r.collection)
            Route.Recitation -> previousRouteBeforeRecitation.takeIf { it !is Route.Recitation } ?: Route.Home
            Route.Topics -> Route.Home
            is Route.Entries -> Route.Topics
            is Route.Entry -> Route.Topics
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

    fun startHadithDownload() {
        if (hadithDownloading) return
        hadithDownloading = true
        hadithError = null
        hadithDownloadedBytes = 0L
        hadithTotalBytes = 0L
        appScope.launch {
            val ok = hadithRepository.downloadPack { dl, total ->
                hadithDownloadedBytes = dl
                hadithTotalBytes = total
            }
            hadithDownloading = false
            if (ok) {
                hadithInstalled = true
                hadithCollections = hadithRepository.getCollections()
            } else {
                hadithError = "Download failed. Check connection and retry."
            }
        }
    }

    fun playSurahOrPrompt(sNum: Int) {
        bottomBarVisible = true
        val cur = recitationController.state.value
        val rec = cur.reciter
        val needsSurahDl = cur.mode == RecitationMode.FULL_SURAH &&
            rec.supportsFullSurah &&
            !recitationRepository.isSurahDownloaded(rec.id, sNum)
        if (journalRepository.getReciterId() == null && needsSurahDl) {
            recitationController.clearError()
            pendingPlaySurah = sNum
            activeSheet = ActiveSheet.RECITER_PICKER
        } else if (needsSurahDl) {
            if (downloadingRecitationSurah == null) {
                recitationController.clearError()
                downloadingRecitationSurah = sNum
                downloadingRecitationProgress = 0f
                downloadingRecitationJob = appScope.launch {
                    try {
                        val ok = recitationRepository.downloadSurah(rec, sNum) { d, t ->
                            if (t > 0L) downloadingRecitationProgress = (d.toFloat() / t.toFloat()).coerceIn(0f, 1f)
                        }
                        downloadedRecitationSurahs = recitationRepository.downloadedSurahs(rec.id)
                        if (ok) recitationController.playSurah(sNum, surahs)
                    } catch (_: kotlinx.coroutines.CancellationException) {
                        // Cancelled by user via X button
                    } finally {
                        downloadingRecitationSurah = null
                        downloadingRecitationProgress = 0f
                        downloadingRecitationJob = null
                    }
                }
            }
        } else {
            recitationController.playSurah(sNum, surahs)
        }
    }

    LaunchedEffect(route) {
        if (route is Route.Topics) {
            val existingIds = journal.entries.map { it.id }.toSet()
            journalRepository.syncRemoteJournal().onSuccess { updated ->
                val added = updated.entries.filter { it.id !in existingIds }
                journal = updated
                if (added.isNotEmpty()) {
                    pendingNewEntryIds = pendingNewEntryIds + added.map { it.id }
                }
            }
        }
    }

    BackHandler(enabled = route !is Route.Home || activeSheet != ActiveSheet.NONE) {
        navigateBack()
    }

    CompositionLocalProvider(LocalJellyPressEnabled provides true) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Space stays dark across every theme mode; pause animation while swiping so GPU prioritizes 120Hz pager frames
        SpaceCanvas(
            palette = palette,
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
                    arabicFont = f
                    journalRepository.setArabicFont(f.name)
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
                    if (!tajweedEnabled) {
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
                        val openSpring = spring<Float>(dampingRatio = 0.66f, stiffness = 340f)
                        val slideSpring = spring<androidx.compose.ui.unit.IntOffset>(dampingRatio = 0.68f, stiffness = 340f)
                        if (forward) {
                            (fadeIn(tween(190)) +
                                slideInVertically(slideSpring) { forwardLiftPx } +
                                scaleIn(openSpring, initialScale = 0.90f))
                                .togetherWith(
                                    fadeOut(tween(140)) +
                                        scaleOut(tween(190), targetScale = 0.955f),
                                )
                        } else {
                            (fadeIn(tween(170)) +
                                scaleIn(spring(dampingRatio = 0.70f, stiffness = 360f), initialScale = 0.955f))
                                .togetherWith(
                                    fadeOut(tween(130)) +
                                        slideOutVertically(tween(170)) { forwardLiftPx } +
                                        scaleOut(tween(170), targetScale = 0.91f),
                                )
                        }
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
                        onPlaySurah = ::playSurahOrPrompt,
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
                                downloadingRecitationProgress = 0f
                                downloadingRecitationJob = appScope.launch {
                                    try {
                                        recitationRepository.downloadSurah(rec, sNum) { d, t ->
                                            if (t > 0L) downloadingRecitationProgress = (d.toFloat() / t.toFloat()).coerceIn(0f, 1f)
                                        }
                                        downloadedRecitationSurahs = recitationRepository.downloadedSurahs(rec.id)
                                    } catch (_: kotlinx.coroutines.CancellationException) {
                                        // Cancelled by user via X button
                                    } finally {
                                        downloadingRecitationSurah = null
                                        downloadingRecitationProgress = 0f
                                        downloadingRecitationJob = null
                                    }
                                }
                            }
                        },
                        onFollowSurah = { sNum ->
                            val rec = recitationState.reciter
                            val targetMode = when {
                                recitationState.mode == RecitationMode.FULL_SURAH && rec.supportsFullSurah -> RecitationMode.FULL_SURAH
                                rec.supportsAyahByAyah -> RecitationMode.AYAH_BY_AYAH
                                else -> RecitationMode.FULL_SURAH
                            }
                            if (recitationState.surahNumber != sNum || !recitationState.isPlaying || recitationState.mode != targetMode) {
                                recitationController.playSurah(sNum, surahs, modeOverride = targetMode)
                            }
                            route = Route.SurahReader(sNum, followRecitation = true)
                        },
                        onMinimize = ::navigateBack,
                    )

                    Route.HadithCollections -> HadithCollectionsScreen(
                        palette = palette,
                        arabicFontFamily = quranFontFamily,
                        collections = hadithCollections,
                        hadithInstalled = hadithInstalled,
                        hadithDownloading = hadithDownloading,
                        hadithDownloadedBytes = hadithDownloadedBytes,
                        hadithTotalBytes = hadithTotalBytes,
                        hadithError = hadithError,
                        onDownloadHadith = ::startHadithDownload,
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
                        bookmarkPins = bookmarkPins,
                        onAddBookmarkPin = { pin -> bookmarkPins = journalRepository.addBookmarkPin(pin) },
                        onRemoveBookmarkPin = { id -> bookmarkPins = journalRepository.removeBookmarkPin(id) },
                    )

                    Route.QuranList -> QuranSurahListScreen(
                        palette = palette,
                        glassOpacity = glassOpacity,
                        rimGlow = rimGlow,
                        surahs = surahs,
                        listState = surahListState,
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
                        initialPage = current.initialPage,
                        followRecitation = current.followRecitation,
                        followAyah = if (recitationState.surahNumber == current.surahNumber) {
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
                        onActiveSurahChanged = { s -> activeReaderSurah = s },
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
                        bookmarkedKeys = bookmarks.toSet(),
                        bookmarkPins = bookmarkPins,
                        onAddBookmarkPin = { pin ->
                            bookmarkPins = journalRepository.addBookmarkPin(pin)
                        },
                        onRemoveBookmarkPin = { id ->
                            bookmarkPins = journalRepository.removeBookmarkPin(id)
                        },
                        onToggleBookmark = { s, a, mode ->
                            bookmarks = journalRepository.toggleBookmark(s, a, mode)
                        },
                        onPlayFromAyah = { s, _ ->
                            playSurahOrPrompt(s)
                        },
                        onSwipingChanged = { isPagerSwiping = it },
                    )

                    Route.Topics -> {
                        EntriesScreen(
                            palette = palette,
                            glassOpacity = glassOpacity,
                            rimGlow = rimGlow,
                            topicName = "Ponder",
                            entries = journal.entries,
                            onPickEntry = { entry ->
                                pendingNewEntryIds = pendingNewEntryIds - entry.id
                                if (pendingNewPopupEntry?.id == entry.id) pendingNewPopupEntry = null
                                openEntry(entry)
                            },
                            newEntryIds = pendingNewEntryIds,
                            newPopupText = null,
                            onClickNewPopup = {
                                val target = pendingNewPopupEntry
                                pendingNewPopupEntry = null
                                if (target != null) {
                                    pendingNewEntryIds = pendingNewEntryIds - target.id
                                    openEntry(target)
                                }
                            },
                            reducedMotion = reducedMotion,
                        )
                    }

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
                                visualUrl = remember(entry.visualAsset, journal) {
                                    journalRepository.resolveVisualUrl(entry.visualAsset)
                                },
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
                        hadithInstalled = hadithInstalled,
                        onOpenHadithDownload = {
                            activeSheet = ActiveSheet.NONE
                            route = Route.HadithCollections
                        },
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
                                    if (!hadithInstalled) {
                                        activeSheet = ActiveSheet.NONE
                                        route = Route.HadithCollections
                                    } else {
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
                            journalRepository.setReciterId(rec.id)
                            recitationController.selectReciter(rec)
                            val targetSurah = pendingPlaySurah ?: recitationState.surahNumber
                            pendingPlaySurah = null
                            if (targetSurah != null) {
                                val resolvedMode = recitationController.state.value.mode
                                val needsDl = resolvedMode == RecitationMode.FULL_SURAH &&
                                    rec.supportsFullSurah &&
                                    !recitationRepository.isSurahDownloaded(rec.id, targetSurah)
                                if (needsDl) {
                                    if (downloadingRecitationSurah == null) {
                                        recitationController.clearError()
                                        downloadingRecitationSurah = targetSurah
                                        appScope.launch {
                                            val ok = recitationRepository.downloadSurah(rec, targetSurah)
                                            downloadingRecitationSurah = null
                                            downloadedRecitationSurahs = recitationRepository.downloadedSurahs(rec.id)
                                            if (ok) recitationController.playSurah(targetSurah, surahs)
                                        }
                                    }
                                } else {
                                    recitationController.playSurah(targetSurah, surahs)
                                }
                            }
                        },
                        onClose = {
                            pendingPlaySurah = null
                            activeSheet = ActiveSheet.NONE
                        },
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

                val isLandSettings = androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
                androidx.compose.animation.AnimatedVisibility(
                    visible = activeSheet == ActiveSheet.SETTINGS,
                    enter = fadeIn(tween(180)) +
                        scaleIn(spring(dampingRatio = 0.68f, stiffness = 360f), initialScale = 0.92f) +
                        slideInVertically(spring(dampingRatio = 0.68f, stiffness = 360f)) { it / 6 },
                    exit = fadeOut(tween(140)) +
                        scaleOut(tween(150), targetScale = 0.94f) +
                        slideOutVertically(tween(150)) { it / 6 },
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth().then(
                            if (isLandSettings) Modifier.padding(end = 52.dp) else Modifier
                        ),
                        contentAlignment = if (isLandSettings) Alignment.CenterEnd else Alignment.BottomCenter,
                    ) {
                        Box(
                            modifier = if (isLandSettings) Modifier.fillMaxWidth(0.52f) else Modifier.fillMaxWidth(),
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
                        hadithLibrarySection = {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.chipBg)
                                    .border(1.dp, palette.divider, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text(
                                        text = "Hadith",
                                        color = palette.arabicInk,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = when {
                                            hadithDownloading && hadithTotalBytes > 0L ->
                                                "Downloading… ${((hadithDownloadedBytes.toFloat() / hadithTotalBytes) * 100).toInt()}%"
                                            hadithDownloading -> "Downloading…"
                                            hadithInstalled -> "Bukhari & Muslim · Installed"
                                            hadithError != null -> hadithError!!
                                            else -> HadithRepository.PACK_SIZE_LABEL
                                        },
                                        color = palette.dimInk,
                                        fontSize = 11.sp,
                                    )
                                }
                                if (hadithInstalled) {
                                    Text(
                                        text = "Delete",
                                        color = palette.accentText,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.jellyClickable {
                                            appScope.launch {
                                                hadithRepository.deletePack()
                                                hadithInstalled = false
                                                hadithCollections = emptyList()
                                                hadithResults = emptyList()
                                                translatedHadithResults = emptyList()
                                                if (route is Route.HadithBooks || route is Route.HadithReader) {
                                                    route = Route.HadithCollections
                                                }
                                            }
                                        },
                                    )
                                } else {
                                    Text(
                                        text = if (hadithDownloading) "…" else "Download",
                                        color = palette.accentText,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.jellyClickable(enabled = !hadithDownloading, onClick = ::startHadithDownload),
                                    )
                                }
                            }
                        },
                        onRunSetupAgain = {
                            activeSheet = ActiveSheet.NONE
                            journalRepository.setOnboardingDone(false)
                            showOnboarding = true
                        },
                        recitationSection = {
                            ExpandableSection(
                                palette = palette,
                                title = "Recitation",
                                summary = recitationState.reciter.nameEn.substringBefore(" "),
                                expandedBadge = reciterCatalog.size.takeIf { it > 0 }?.toString(),
                                expanded = recitationOpenInSettings,
                                onToggle = {
                                    recitationOpenInSettings = !recitationOpenInSettings
                                    if (recitationOpenInSettings && reciterCatalog.size <= 6 && !reciterCatalogLoading) {
                                        reciterCatalogLoading = true
                                        appScope.launch {
                                            val all = recitationRepository.loadCatalog().filter { it.supportsFullSurah }
                                            if (all.isNotEmpty()) reciterCatalog = all
                                            reciterCatalogLoading = false
                                        }
                                    }
                                },
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    // Search bar matching Settings → Translations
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
                                            value = reciterQuery,
                                            onValueChange = { reciterQuery = it },
                                            singleLine = true,
                                            textStyle = TextStyle(color = palette.arabicInk, fontSize = 12.5.sp),
                                            cursorBrush = SolidColor(palette.accentText),
                                            decorationBox = { inner ->
                                                if (reciterQuery.isEmpty()) {
                                                    Text("Search qari (${reciterCatalog.size})…", color = palette.dimInk, fontSize = 12.sp)
                                                }
                                                inner()
                                            },
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (reciterQuery.isNotEmpty()) {
                                            Box(
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(CircleShape)
                                                    .jellyClickable(scaleOnPress = true, clipShape = CircleShape) {
                                                        reciterQuery = ""
                                                    },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                AlQuranIcons.Close(tint = palette.dimInk, size = 13.dp)
                                            }
                                        }
                                    }
                                    recDownloadError?.let { err ->
                                        Text(err, color = palette.dimInk, fontSize = 10.5.sp)
                                    }
                                    if (reciterCatalogLoading && reciterCatalog.size <= 6) {
                                        Text("Loading reciters…", color = palette.dimInk, fontSize = 11.sp)
                                    }
                                    val q = reciterQuery.trim().lowercase()
                                    val filteredReciters = remember(reciterCatalog, q) {
                                        if (q.isEmpty()) reciterCatalog
                                        else reciterCatalog.filter { r ->
                                            r.nameEn.lowercase().contains(q) ||
                                                r.nameAr.contains(q) ||
                                                r.style.lowercase().contains(q)
                                        }
                                    }
                                    val gaplessMode = RecitationMode.FULL_SURAH
                                    fun startOrResumeDownload(rec: Reciter) {
                                        recitationController.selectReciter(rec)
                                        recDownloadError = null
                                        recPausedId = null
                                        recDownloadingId = rec.id
                                        recDownloadDone = recitationRepository.downloadedSurahs(rec.id).size
                                        recDownloadTotal = 114
                                        recDownloadJob = appScope.launch {
                                            try {
                                                val ok = recitationRepository.downloadAllOffline(rec, gaplessMode) { d, t ->
                                                    recDownloadDone = d
                                                    recDownloadTotal = t
                                                }
                                                if (!ok) {
                                                    recPausedId = rec.id
                                                    recDownloadError = "Download paused — tap resume."
                                                }
                                            } catch (_: kotlinx.coroutines.CancellationException) {
                                                // Handled by Pause / Stop buttons
                                            } finally {
                                                if (recDownloadingId == rec.id) {
                                                    recDownloadingId = null
                                                    recDownloadJob = null
                                                }
                                                recDeleteRefresh++
                                            }
                                        }
                                    }
                                    if (filteredReciters.isEmpty()) {
                                        Text("No qari matches \"$reciterQuery\".", color = palette.dimInk, fontSize = 11.5.sp)
                                    } else {
                                        androidx.compose.foundation.lazy.LazyColumn(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = 280.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            items(filteredReciters, key = { it.id }) { rec ->
                                        val isSelected = recitationState.reciter.id == rec.id
                                        val isBusy = recDownloadingId == rec.id
                                        val isReadyOffline = remember(rec.id, recDownloadingId, recDeleteRefresh) {
                                            recitationRepository.isReciterReadyOffline(rec, gaplessMode)
                                        }
                                        val savedCount = remember(rec.id, recDownloadingId, recDeleteRefresh) {
                                            recitationRepository.downloadedSurahs(rec.id).size
                                        }
                                        val hasPartialData = !isReadyOffline && savedCount > 0
                                        val isPaused = !isBusy && (recPausedId == rec.id || hasPartialData)
                                        val sizeText = remember(rec.id, isReadyOffline, recDeleteRefresh) {
                                            recitationRepository.sizeLabel(rec, gaplessMode)
                                        }
                                        val frac = when {
                                            isBusy && recDownloadTotal > 0 -> (recDownloadDone.toFloat() / recDownloadTotal.toFloat()).coerceIn(0f, 1f)
                                            isReadyOffline -> 1f
                                            hasPartialData -> (savedCount.toFloat() / 114f).coerceIn(0f, 1f)
                                            else -> 0f
                                        }
                                        val timingNote = if (rec.supportsTimings) " · ayah highlight" else ""
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(palette.chipBg)
                                                .border(
                                                    1.dp,
                                                    if (isSelected || isBusy) palette.accent else palette.divider,
                                                    RoundedCornerShape(10.dp),
                                                )
                                                .clickable(enabled = recDownloadingId == null) {
                                                    recitationController.selectReciter(rec)
                                                    recDownloadError = null
                                                    if (!isReadyOffline) {
                                                        startOrResumeDownload(rec)
                                                    }
                                                },
                                        ) {
                                            if (frac > 0.005f) {
                                                Box(
                                                    modifier = Modifier
                                                        .matchParentSize()
                                                        .drawBehind {
                                                            drawRect(
                                                                color = palette.accentSoft,
                                                                size = androidx.compose.ui.geometry.Size(size.width * frac, size.height),
                                                            )
                                                        },
                                                )
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                    Text(
                                                        text = rec.nameEn,
                                                        color = if (isSelected || isReadyOffline) palette.accentText else palette.arabicInk,
                                                        fontSize = 12.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = when {
                                                            isBusy -> "$recDownloadDone / 114 · $sizeText$timingNote"
                                                            isPaused -> "Paused · $savedCount / 114 · $sizeText"
                                                            isReadyOffline -> "Offline · $sizeText$timingNote"
                                                            else -> "$sizeText$timingNote"
                                                        },
                                                        color = palette.dimInk,
                                                        fontSize = 10.sp,
                                                    )
                                                }
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                ) {
                                                    when {
                                                        isBusy -> {
                                                            Text(
                                                                text = "${(frac * 100).toInt()}%",
                                                                color = palette.accentText,
                                                                fontSize = 10.5.sp,
                                                                fontWeight = FontWeight.Medium,
                                                            )
                                                            // Pause (keeps partial files for resume)
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(26.dp)
                                                                    .clip(CircleShape)
                                                                    .background(palette.chipBg)
                                                                    .border(1.dp, palette.divider, CircleShape)
                                                                    .clickable {
                                                                        recDownloadJob?.cancel()
                                                                        recPausedId = rec.id
                                                                        recDownloadingId = null
                                                                        recDownloadJob = null
                                                                        recDownloadError = null
                                                                        recDeleteRefresh++
                                                                    },
                                                                contentAlignment = Alignment.Center,
                                                            ) {
                                                                AlQuranIcons.Pause(tint = palette.accentText, size = 12.dp)
                                                            }
                                                            // Stop (cancels and deletes partial files)
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(26.dp)
                                                                    .clip(CircleShape)
                                                                    .background(palette.chipBg)
                                                                    .border(1.dp, palette.divider, CircleShape)
                                                                    .clickable {
                                                                        val job = recDownloadJob
                                                                        recDownloadJob = null
                                                                        recDownloadingId = null
                                                                        recPausedId = null
                                                                        recDownloadDone = 0
                                                                        recDownloadError = null
                                                                        appScope.launch {
                                                                            job?.cancel()
                                                                            job?.join()
                                                                            recitationRepository.deleteOfflinePack(rec.id, gaplessMode)
                                                                            recDeleteRefresh++
                                                                        }
                                                                    },
                                                                contentAlignment = Alignment.Center,
                                                            ) {
                                                                AlQuranIcons.Close(tint = palette.dimInk, size = 11.dp)
                                                            }
                                                        }
                                                        isPaused -> {
                                                            // Resume
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(26.dp)
                                                                    .clip(CircleShape)
                                                                    .background(palette.accentSoft)
                                                                    .border(1.dp, palette.accent, CircleShape)
                                                                    .clickable(enabled = recDownloadingId == null) {
                                                                        startOrResumeDownload(rec)
                                                                    },
                                                                contentAlignment = Alignment.Center,
                                                            ) {
                                                                AlQuranIcons.Play(tint = palette.accentText, size = 11.dp)
                                                            }
                                                            // Delete partial files
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(26.dp)
                                                                    .clip(CircleShape)
                                                                    .jellyClickable {
                                                                        recPausedId = null
                                                                        appScope.launch {
                                                                            recitationRepository.deleteOfflinePack(rec.id, gaplessMode)
                                                                            recDeleteRefresh++
                                                                        }
                                                                    },
                                                                contentAlignment = Alignment.Center,
                                                            ) {
                                                                AlQuranIcons.Delete(tint = palette.dimInk, size = 15.dp)
                                                            }
                                                        }
                                                        isReadyOffline -> {
                                                            Text(
                                                                text = if (isSelected) "Selected" else "Ready",
                                                                color = palette.accentText,
                                                                fontSize = 10.5.sp,
                                                                fontWeight = FontWeight.Medium,
                                                            )
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(26.dp)
                                                                    .clip(CircleShape)
                                                                    .jellyClickable {
                                                                        if (isSelected) recitationController.stopAndClear()
                                                                        appScope.launch {
                                                                            recitationRepository.deleteOfflinePack(rec.id, gaplessMode)
                                                                            recDeleteRefresh++
                                                                        }
                                                                    },
                                                                contentAlignment = Alignment.Center,
                                                            ) {
                                                                AlQuranIcons.Delete(tint = palette.dimInk, size = 15.dp)
                                                            }
                                                        }
                                                        else -> {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(26.dp)
                                                                    .clip(CircleShape)
                                                                    .background(palette.chipBg)
                                                                    .border(1.dp, palette.divider, CircleShape)
                                                                    .clickable(enabled = recDownloadingId == null) {
                                                                        startOrResumeDownload(rec)
                                                                    },
                                                                contentAlignment = Alignment.Center,
                                                            ) {
                                                                AlQuranIcons.Download(tint = palette.dimInk, size = 13.dp)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        onClose = { activeSheet = ActiveSheet.NONE },
                    )
                        }
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = false,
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

    var playlistOpen by remember { mutableStateOf(false) }
    val playerBarActive = recitationState.surahNumber != null && route !is Route.Recitation
    val showSwitchPrompt = playerBarActive &&
        !playlistOpen &&
        activeSheet == ActiveSheet.NONE &&
        activeReaderSurah > 0 &&
        activeReaderSurah != recitationState.surahNumber
    val swipedSurahMeta = remember(activeReaderSurah, surahs) {
        surahs.firstOrNull { it.number == activeReaderSurah }
    }

    // Actionable offline-audio notice pill when Play is tapped without a downloaded Qari
    // Tap outside to dismiss; bottom bar stays visible.
    androidx.compose.animation.AnimatedVisibility(
        visible = isReady && !showOnboarding && (recitationState.error != null || downloadingRecitationSurah != null) && activeSheet == ActiveSheet.NONE,
        enter = fadeIn(tween(160)) + slideInVertically(tween(200)) { it / 3 },
        exit = fadeOut(tween(140)),
    ) {
        val dlSurah = downloadingRecitationSurah
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    if (dlSurah == null) recitationController.clearError()
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .navigationBarsPadding()
                    .clip(CircleShape)
                    .background(palette.chipBg)
                    .border(1.dp, palette.accent, CircleShape)
                    .clickable {
                        if (dlSurah == null) {
                            recitationController.clearError()
                            recitationOpenInSettings = true
                            activeSheet = ActiveSheet.SETTINGS
                        }
                    },
            ) {
                if (dlSurah != null && downloadingRecitationProgress > 0.005f) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .drawBehind {
                                drawRect(
                                    color = palette.accentSoft,
                                    size = androidx.compose.ui.geometry.Size(
                                        size.width * downloadingRecitationProgress.coerceIn(0f, 1f),
                                        size.height,
                                    ),
                                )
                            },
                    )
                }
                Row(
                    modifier = Modifier.padding(
                        start = 14.dp,
                        end = if (dlSurah != null) 6.dp else 16.dp,
                        top = 7.dp,
                        bottom = 7.dp,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AlQuranIcons.Download(tint = palette.accent, size = 14.dp)
                    Text(
                        text = if (dlSurah != null) {
                            "Downloading Surah $dlSurah…"
                        } else {
                            recitationState.error ?: "Download Qari offline in Settings"
                        },
                        color = palette.arabicInk,
                        fontSize = 11.5.sp,
                    )
                    if (dlSurah != null) {
                        if (downloadingRecitationProgress > 0.01f) {
                            Text(
                                text = "${(downloadingRecitationProgress * 100).toInt()}%",
                                color = palette.accentText,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(palette.chipBg)
                                .border(1.dp, palette.divider, CircleShape)
                                .jellyClickable(scaleOnPress = true, clipShape = CircleShape) {
                                    downloadingRecitationJob?.cancel()
                                    downloadingRecitationJob = null
                                    downloadingRecitationSurah = null
                                    downloadingRecitationProgress = 0f
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            AlQuranIcons.Close(tint = palette.dimInk, size = 11.dp)
                        }
                    }
                }
            }
        }
    }

    // Upward floating compact surah playlist drawer when Playlist icon is tapped
    androidx.compose.animation.AnimatedVisibility(
        visible = isReady && !showOnboarding && playlistOpen && playerBarActive,
        enter = fadeIn(tween(160)) + slideInVertically(tween(220)) { it / 4 },
        exit = fadeOut(tween(140)) + slideOutVertically(tween(180)) { it / 4 },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 76.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .glassSurface(palette, RoundedCornerShape(18.dp), opacity = 0.94f, rimGlow = true, strong = true, backdrop = spaceBackdrop, blurDp = 0)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Jump to Surah", color = palette.dimInk, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .jellyClickable(onClick = { playlistOpen = false }),
                        contentAlignment = Alignment.Center,
                    ) {
                        AlQuranIcons.Close(tint = palette.dimInk, size = 12.dp)
                    }
                }
                HorizontalDivider(color = palette.divider)
                LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    items(surahs, key = { "pl_${it.number}" }) { s ->
                        val isCur = recitationState.surahNumber == s.number
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isCur) palette.accentSoft else Color.Transparent)
                                .clickable {
                                    playlistOpen = false
                                    recitationController.playSurah(s.number, surahs)
                                    route = Route.SurahReader(s.number, followRecitation = true)
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = s.number.toString(),
                                    color = if (isCur) palette.accent else palette.dimInk,
                                    fontSize = 11.sp,
                                    modifier = Modifier.width(24.dp),
                                )
                                Text(
                                    text = s.nameEn,
                                    color = if (isCur) palette.accentText else palette.arabicInk,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (isCur) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            }
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = s.nameAr,
                                    color = palette.emblemInk,
                                    fontSize = 15.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val isLandscape = androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    // Compact upward-floating Bookmarks drawer
    androidx.compose.animation.AnimatedVisibility(
        visible = isReady && !showOnboarding && bookmarksOpen && activeSheet == ActiveSheet.NONE,
        enter = fadeIn(tween(180)) +
            scaleIn(spring(dampingRatio = 0.68f, stiffness = 360f), initialScale = 0.92f) +
            slideInVertically(spring(dampingRatio = 0.68f, stiffness = 360f)) { it / 6 },
        exit = fadeOut(tween(140)) +
            scaleOut(tween(150), targetScale = 0.94f) +
            slideOutVertically(tween(150)) { it / 6 },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp)
                    .glassSurface(palette, RoundedCornerShape(18.dp), opacity = 0.94f, rimGlow = true, strong = true, backdrop = spaceBackdrop, blurDp = 0)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val visiblePins = remember(bookmarkPins) { bookmarkPins.filter { it.kind != "ponder" } }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Bookmarks (${visiblePins.size + bookmarks.size})", color = palette.dimInk, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Box(
                        modifier = Modifier.size(24.dp).clip(CircleShape).jellyClickable(onClick = { bookmarksOpen = false }),
                        contentAlignment = Alignment.Center,
                    ) { AlQuranIcons.Close(tint = palette.dimInk, size = 12.dp) }
                }
                HorizontalDivider(color = palette.divider)
                if (visiblePins.isEmpty() && bookmarks.isEmpty()) {
                    Text(
                        text = "Long press anywhere to drop a pin",
                        color = palette.dimInk,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 14.dp),
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        items(visiblePins, key = { "pin_${it.id}" }) { pin ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        bookmarksOpen = false
                                        when (pin.kind) {
                                            "quran" -> {
                                                val sNum = pin.targetId.toIntOrNull() ?: 1
                                                when (pin.viewMode) {
                                                    "tr" -> {
                                                        translationMode = true
                                                        journalRepository.setTranslationMode(true)
                                                    }
                                                    "madani" -> {
                                                        translationMode = false
                                                        madaniEnabled = true
                                                        journalRepository.setTranslationMode(false)
                                                        journalRepository.setMadaniEnabled(true)
                                                    }
                                                    "text" -> {
                                                        translationMode = false
                                                        madaniEnabled = false
                                                        journalRepository.setTranslationMode(false)
                                                        journalRepository.setMadaniEnabled(false)
                                                    }
                                                }
                                                route = if (pin.viewMode == "madani") {
                                                    Route.SurahReader(sNum, initialPage = pin.subId.takeIf { it > 0 })
                                                } else {
                                                    Route.SurahReader(sNum, initialAyah = pin.subId.takeIf { it > 0 })
                                                }
                                            }
                                            "hadith" -> {
                                                val p = pin.targetId.split(':')
                                                if (p.size >= 2) {
                                                    val col = p[0]
                                                    val bNum = p[1].toIntOrNull() ?: 1
                                                    val hNum = p.getOrNull(2)?.toDoubleOrNull()
                                                    route = Route.HadithReader(col, bNum, initialHadith = hNum)
                                                }
                                            }
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    AlQuranIcons.NuqtahPin(
                                        fillColor = palette.accent,
                                        ringColor = palette.chipBg,
                                        size = 15.dp,
                                    )
                                    Text(
                                        text = if (pin.kind == "quran" && pin.viewMode == "madani" && pin.subId > 0) {
                                            "${pin.label} · p. ${pin.subId}"
                                        } else {
                                            pin.label
                                        },
                                        color = palette.arabicInk,
                                        fontSize = 12.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    Text(
                                        text = pin.viewMode.replaceFirstChar { it.uppercase() },
                                        color = palette.accentText,
                                        fontSize = 9.5.sp,
                                        maxLines = 1,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(palette.accentSoft)
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .jellyClickable(onClick = { bookmarkPins = journalRepository.removeBookmarkPin(pin.id) }),
                                    contentAlignment = Alignment.Center,
                                ) { AlQuranIcons.Close(tint = palette.dimInk, size = 11.dp) }
                            }
                        }
                        items(bookmarks, key = { "bm_$it" }) { key ->
                            val parts = key.split(':')
                            val sNum = parts.getOrNull(0)?.toIntOrNull() ?: return@items
                            val aNum = parts.getOrNull(1)?.toIntOrNull() ?: return@items
                            val savedMode = parts.getOrNull(2)
                            val meta = surahs.firstOrNull { it.number == sNum }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        bookmarksOpen = false
                                        when (savedMode) {
                                            "tr" -> {
                                                translationMode = true
                                                journalRepository.setTranslationMode(true)
                                            }
                                            "madani" -> {
                                                translationMode = false
                                                madaniEnabled = true
                                                journalRepository.setTranslationMode(false)
                                                journalRepository.setMadaniEnabled(true)
                                            }
                                            "text" -> {
                                                translationMode = false
                                                madaniEnabled = false
                                                journalRepository.setTranslationMode(false)
                                                journalRepository.setMadaniEnabled(false)
                                            }
                                        }
                                        route = Route.SurahReader(sNum, initialAyah = aNum)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    AlQuranIcons.Bookmark(filled = true, tint = palette.accentText, size = 14.dp)
                                    Text(
                                        text = "${meta?.nameEn ?: "Surah $sNum"} · $sNum:$aNum",
                                        color = palette.arabicInk,
                                        fontSize = 12.5.sp,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .jellyClickable(onClick = { bookmarks = journalRepository.removeBookmark(key) }),
                                    contentAlignment = Alignment.Center,
                                ) { AlQuranIcons.Close(tint = palette.dimInk, size = 11.dp) }
                            }
                        }
                    }
                }
            }
        }
    }

    // Bottom navigation & morphed recitation controls (Portrait only; Landscape uses RightSideRail)
            AnimatedVisibility(
                visible = isReady && !showOnboarding && !isLandscape && route !is Route.Recitation && (
                    bottomBarVisible ||
                        activeSheet != ActiveSheet.NONE ||
                        route is Route.Home ||
                        playerBarActive ||
                        recitationState.error != null ||
                        downloadingRecitationSurah != null
                    ),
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
                    showBookmark = !(route is Route.SurahReader && !translationMode),
                    showBook = lastReadSurah > 0 && route is Route.QuranList,
                    onBookmarkClick = {
                        playlistOpen = false
                        bookmarksOpen = !bookmarksOpen
                    },
                    showRecitation = route is Route.SurahReader && !playerBarActive,
                    recitationPlaying = recitationState.isPlaying,
                    playerBarActive = playerBarActive,
                    showSwitchPill = isReady && !showOnboarding && showSwitchPrompt && swipedSurahMeta != null,
                    onSwitchClick = {
                        swipedSurahMeta?.let { target ->
                            recitationController.playSurah(target.number, surahs)
                        }
                    },
                    playerTitle = buildString {
                        recitationState.surahNumber?.let { append("$it · ") }
                        append(recitationState.surahNameEn.ifBlank { "Recitation" })
                        recitationState.currentAyah?.let { append(" (Ayah $it)") }
                    },
                    playerSubtitle = recitationState.reciter.nameEn,
                    repeatMode = recitationState.repeatMode,
                    seekFraction = if (recitationState.durationMs > 0L) {
                        (recitationState.positionMs.toFloat() / recitationState.durationMs.toFloat()).coerceIn(0f, 1f)
                    } else 0f,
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
                        val currentSurah = activeReaderSurah.takeIf { it > 0 }
                            ?: (route as? Route.SurahReader)?.surahNumber
                        if (currentSurah != null) {
                            playSurahOrPrompt(currentSurah)
                        }
                    },
                    onPlayerOpenFull = {
                        playlistOpen = false
                        if (route !is Route.Recitation) previousRouteBeforeRecitation = route
                        route = Route.Recitation
                    },
                    onPlayerPrev = { recitationController.skipPrev() },
                    onPlayerPlayPause = { recitationController.togglePlayPause() },
                    onPlayerNext = { recitationController.skipNext() },
                    onPlayerRepeat = { recitationController.cycleRepeat() },
                    onPlayerPlaylist = { playlistOpen = !playlistOpen },
                    onPlayerClose = {
                        playlistOpen = false
                        recitationController.stopAndClear()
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
        // Landscape Right Thumb Rail (from Portrait Bottom) — narrow, hugged to right edge, clears display cutouts
        val isLandOuter = androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val playerActiveOuter = recitationState.surahNumber != null && route !is Route.Recitation
        if (isReady && !showOnboarding && isLandOuter && route !is Route.Recitation) {
            RightSideRail(
                palette = palette,
                backdrop = spaceBackdrop,
                glassOpacity = glassOpacity,
                rimGlow = rimGlow,
                showBack = route !is Route.Home,
                showRecitation = route is Route.SurahReader && !playerActiveOuter,
                playerBarActive = playerActiveOuter,
                recitationPlaying = recitationState.isPlaying,
                repeatMode = recitationState.repeatMode,
                showTranslationToggle = route is Route.SurahReader || route is Route.HadithReader,
                onBackClick = ::navigateBack,
                onRecitationClick = {
                    val currentSurah = (route as? Route.SurahReader)?.surahNumber
                    if (currentSurah != null) {
                        playSurahOrPrompt(currentSurah)
                    }
                },
                onSearchClick = {
                    activeSheet = if (activeSheet == ActiveSheet.SEARCH) ActiveSheet.NONE else ActiveSheet.SEARCH
                },
                onPlayerOpenFull = {
                    if (route !is Route.Recitation) previousRouteBeforeRecitation = route
                    route = Route.Recitation
                },
                onPlayerPrev = { recitationController.skipPrev() },
                onPlayerPlayPause = { recitationController.togglePlayPause() },
                onPlayerNext = { recitationController.skipNext() },
                onPlayerRepeat = { recitationController.cycleRepeat() },
                onPlayerPlaylist = {
                    if (route !is Route.Recitation) previousRouteBeforeRecitation = route
                    route = Route.Recitation
                },
                onPlayerClose = { recitationController.stopAndClear() },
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
                onSettingsClick = {
                    activeSheet = if (activeSheet == ActiveSheet.SETTINGS) ActiveSheet.NONE else ActiveSheet.SETTINGS
                },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(end = 6.dp, top = 6.dp, bottom = 6.dp),
            )
        }
    }
    }
}

@Composable
private fun RightSideRail(
    palette: SpacePalette,
    backdrop: com.kyant.backdrop.Backdrop,
    glassOpacity: Float,
    rimGlow: Boolean,
    showBack: Boolean,
    showRecitation: Boolean = false,
    playerBarActive: Boolean,
    recitationPlaying: Boolean,
    repeatMode: Int = androidx.media3.common.Player.REPEAT_MODE_OFF,
    showTranslationToggle: Boolean,
    onBackClick: () -> Unit,
    onRecitationClick: () -> Unit = {},
    onSearchClick: () -> Unit,
    onPlayerOpenFull: () -> Unit,
    onPlayerPrev: () -> Unit,
    onPlayerPlayPause: () -> Unit,
    onPlayerNext: () -> Unit,
    onPlayerRepeat: () -> Unit = {},
    onPlayerPlaylist: () -> Unit,
    onPlayerClose: () -> Unit = {},
    onToggleTranslation: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(46.dp)
            .fillMaxHeight()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Independent floating circular bubbles — matching portrait BottomMainBar split
        if (showBack) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .glassSurface(palette, CircleShape, opacity = glassOpacity, rimGlow = rimGlow, strong = true, backdrop = backdrop, blurDp = 0)
                    .jellyClickable(scaleOnPress = true, clipShape = CircleShape, onClick = onBackClick),
                contentAlignment = Alignment.Center,
            ) {
                AlQuranIcons.Back(tint = palette.arabicInk, size = 16.dp)
            }
        } else {
            Spacer(Modifier.height(6.dp))
        }
        if (playerBarActive) {
            Column(
                modifier = Modifier
                    .width(40.dp)
                    .glassSurface(palette, CircleShape, opacity = glassOpacity, rimGlow = rimGlow, strong = true, backdrop = backdrop, blurDp = 0)
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier.size(30.dp).clip(CircleShape).jellyClickable(scaleOnPress = true, clipShape = CircleShape, onClick = onPlayerPrev),
                    contentAlignment = Alignment.Center,
                ) { AlQuranIcons.SkipPrev(tint = palette.englishInk, size = 14.dp) }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(palette.accentSoft)
                        .jellyClickable(scaleOnPress = true, clipShape = CircleShape, onClick = onPlayerPlayPause),
                    contentAlignment = Alignment.Center,
                ) {
                    if (recitationPlaying) AlQuranIcons.Pause(tint = palette.accentText, size = 14.dp)
                    else AlQuranIcons.Play(tint = palette.accentText, size = 14.dp)
                }
                Box(
                    modifier = Modifier.size(30.dp).clip(CircleShape).jellyClickable(scaleOnPress = true, clipShape = CircleShape, onClick = onPlayerNext),
                    contentAlignment = Alignment.Center,
                ) { AlQuranIcons.SkipNext(tint = palette.englishInk, size = 14.dp) }
                Box(
                    modifier = Modifier.size(28.dp).clip(CircleShape).jellyClickable(scaleOnPress = true, clipShape = CircleShape, onClick = onPlayerRepeat),
                    contentAlignment = Alignment.Center,
                ) {
                    val repTint = if (repeatMode == androidx.media3.common.Player.REPEAT_MODE_OFF) palette.dimInk else palette.accent
                    AlQuranIcons.Repeat(
                        tint = repTint,
                        repeatOne = repeatMode == androidx.media3.common.Player.REPEAT_MODE_ONE,
                        size = 13.dp,
                    )
                }
                Box(
                    modifier = Modifier.size(28.dp).clip(CircleShape).jellyClickable(scaleOnPress = true, clipShape = CircleShape, onClick = onPlayerPlaylist),
                    contentAlignment = Alignment.Center,
                ) { AlQuranIcons.Playlist(tint = palette.englishInk, size = 13.dp) }
                Box(
                    modifier = Modifier.size(26.dp).clip(CircleShape).jellyClickable(scaleOnPress = true, clipShape = CircleShape, onClick = onPlayerOpenFull),
                    contentAlignment = Alignment.Center,
                ) { AlQuranIcons.ExpandCollapse(expand = true, tint = palette.dimInk, size = 11.dp) }
                Box(
                    modifier = Modifier.size(26.dp).clip(CircleShape).jellyClickable(scaleOnPress = true, clipShape = CircleShape, onClick = onPlayerClose),
                    contentAlignment = Alignment.Center,
                ) { AlQuranIcons.Close(tint = palette.dimInk, size = 11.dp) }
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .glassSurface(palette, CircleShape, opacity = glassOpacity, rimGlow = rimGlow, strong = true, backdrop = backdrop, blurDp = 0)
                        .jellyClickable(scaleOnPress = true, clipShape = CircleShape, onClick = onSearchClick),
                    contentAlignment = Alignment.Center,
                ) { AlQuranIcons.Search(tint = palette.arabicInk, size = 15.dp) }
                if (showRecitation) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .glassSurface(palette, CircleShape, opacity = glassOpacity, rimGlow = rimGlow, strong = true, backdrop = backdrop, blurDp = 0)
                            .jellyClickable(scaleOnPress = true, clipShape = CircleShape, onClick = onRecitationClick),
                        contentAlignment = Alignment.Center,
                    ) { AlQuranIcons.Play(tint = palette.accentText, size = 15.dp) }
                }
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (showTranslationToggle) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .glassSurface(palette, CircleShape, opacity = glassOpacity, rimGlow = rimGlow, strong = true, backdrop = backdrop, blurDp = 0)
                        .jellyClickable(scaleOnPress = true, clipShape = CircleShape, onClick = onToggleTranslation),
                    contentAlignment = Alignment.Center,
                ) { AlQuranIcons.ReadMode(active = false, tint = palette.englishInk, size = 15.dp) }
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .glassSurface(palette, CircleShape, opacity = glassOpacity, rimGlow = rimGlow, strong = true, backdrop = backdrop, blurDp = 0)
                    .jellyClickable(scaleOnPress = true, clipShape = CircleShape, onClick = onSettingsClick),
                contentAlignment = Alignment.Center,
            ) { AlQuranIcons.Settings(tint = palette.arabicInk, size = 15.dp) }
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
    val isLandscape = androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = if (isLandscape) 8.dp else 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = if (isLandscape) Arrangement.Top else Arrangement.Center,
    ) {
        // App emblem centered at top (smaller in landscape so pills fit comfortably)
        ThemedAppEmblem(
            palette = palette,
            modifier = Modifier
                .padding(bottom = if (isLandscape) 6.dp else 18.dp)
                .size(if (isLandscape) 72.dp else 128.dp),
        )
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Text(
                text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                color = silver.copy(alpha = 0.78f),
                fontFamily = arabicFontFamily,
                fontSize = if (isLandscape) 20.sp else 24.sp,
                modifier = Modifier.padding(bottom = if (isLandscape) 16.dp else 34.dp),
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
        Spacer(Modifier.height(if (isLandscape) 10.dp else 16.dp))
        HomePill(
            palette = palette,
            arabicFontFamily = arabicFontFamily,
            silver = silver,
            title = "Hadith",
            arabicLabel = "الحديث",
            meta = "",
            onClick = onOpenHadith,
        )
        Spacer(Modifier.height(if (isLandscape) 10.dp else 16.dp))
        HomePill(
            palette = palette,
            arabicFontFamily = arabicFontFamily,
            silver = silver,
            title = "Ponder",
            arabicLabel = "تدبّر",
            meta = if (topicCount > 0) "$topicCount ${if (topicCount == 1) "ponder" else "ponders"}" else "",
            onClick = onOpenPonder,
        )
        Spacer(Modifier.height(84.dp))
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
internal fun SpaceHeaderBadge(text: String, palette: SpacePalette, centered: Boolean = false) {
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
    listState: androidx.compose.foundation.lazy.LazyListState = rememberLazyListState(),
    onPickSurah: (Int) -> Unit,
) {
    val grouped = remember(surahs) { surahs.groupBy { it.juzStart }.toSortedMap() }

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
                        .vellumSurface(palette, RoundedCornerShape(16.dp), strong = false)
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
private fun EntriesScreen(
    palette: SpacePalette,
    glassOpacity: Float,
    rimGlow: Boolean,
    topicName: String,
    entries: List<JournalEntry>,
    onPickEntry: (JournalEntry) -> Unit,
    newEntryIds: Set<String> = emptySet(),
    newPopupText: String? = null,
    onClickNewPopup: () -> Unit = {},
    reducedMotion: Boolean = false,
) {
    val listState = rememberLazyListState()
    Column(modifier = Modifier.fillMaxSize()) {
        SpaceHeaderBadge(topicName, palette)
        AnimatedVisibility(
            visible = !newPopupText.isNullOrBlank(),
            enter = if (reducedMotion) fadeIn(tween(150)) else (
                slideInVertically(
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                    initialOffsetY = { -it / 2 },
                ) + scaleIn(initialScale = 0.9f, animationSpec = tween(260)) + fadeIn(tween(220))
            ),
            exit = if (reducedMotion) fadeOut(tween(120)) else (
                slideOutVertically(animationSpec = tween(220), targetOffsetY = { -it / 2 }) +
                    scaleOut(targetScale = 0.94f, animationSpec = tween(180)) + fadeOut(tween(180))
            ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .jellyClickable { onClickNewPopup() }
                    .clip(CircleShape)
                    .background(palette.accentSoft)
                    .border(1.dp, palette.accent.copy(alpha = 0.45f), CircleShape)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(palette.accent),
                )
                Text(
                    text = newPopupText.orEmpty(),
                    color = palette.accentText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "Open",
                    color = palette.accentText.copy(alpha = 0.8f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(entries, key = { it.id }) { entry ->
                val isNew = entry.id in newEntryIds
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
                    if (isNew) {
                        Box(
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .clip(CircleShape)
                                .background(palette.accentSoft)
                                .border(1.dp, palette.accent.copy(alpha = 0.4f), CircleShape)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "NEW",
                                color = palette.accentText,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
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


@Composable
private fun BottomMainBar(
    palette: SpacePalette,
    backdrop: com.kyant.backdrop.Backdrop,
    glassOpacity: Float,
    glassBlur: Int,
    rimGlow: Boolean,
    showBack: Boolean,
    showBookmark: Boolean = false,
    showBook: Boolean,
    onBookmarkClick: () -> Unit = {},
    showRecitation: Boolean = false,
    recitationPlaying: Boolean = false,
    playerBarActive: Boolean = false,
    showSwitchPill: Boolean = false,
    onSwitchClick: () -> Unit = {},
    playerTitle: String = "",
    playerSubtitle: String = "",
    repeatMode: Int = androidx.media3.common.Player.REPEAT_MODE_OFF,
    seekFraction: Float = 0f,
    showTranslationToggle: Boolean,
    translationMode: Boolean,
    backHoldMs: Int,
    settingsOpen: Boolean,
    onBackClick: () -> Unit,
    onBackLongClick: () -> Unit,
    onBookClick: () -> Unit,
    onRecitationClick: () -> Unit = {},
    onPlayerOpenFull: () -> Unit = {},
    onPlayerPrev: () -> Unit = {},
    onPlayerPlayPause: () -> Unit = {},
    onPlayerNext: () -> Unit = {},
    onPlayerRepeat: () -> Unit = {},
    onPlayerPlaylist: () -> Unit = {},
    onPlayerClose: () -> Unit = {},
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

    // Borderless independent floating glass bubbles (Back / ReadMode / Settings stay untouched circular buttons)
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 50.dp),
        verticalAlignment = Alignment.Bottom,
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

        if (playerBarActive) {
            // Double-deck center pill: top = title/qari (tap -> full player), center divider = play progress, bottom = transport
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .glassSurface(palette, RoundedCornerShape(22.dp), opacity = glassOpacity, rimGlow = rimGlow, strong = true, backdrop = backdrop, blurDp = glassBlur),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onPlayerOpenFull)
                        .padding(start = 12.dp, end = 6.dp, top = 7.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                        Text(
                            text = playerTitle,
                            color = palette.arabicInk,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = playerSubtitle,
                            color = palette.dimInk,
                            fontSize = 9.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .jellyClickable(scaleOnPress = true, clipShape = CircleShape, onClick = onPlayerClose),
                        contentAlignment = Alignment.Center,
                    ) {
                        AlQuranIcons.Close(tint = palette.dimInk, size = 12.dp)
                    }
                }
                // Center divider doubles as the play progress hairline (zero corner clipping)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .background(palette.divider)
                        .drawBehind {
                            val frac = seekFraction.coerceIn(0f, 1f)
                            if (frac > 0.002f) {
                                drawRect(
                                    color = palette.accent,
                                    size = androidx.compose.ui.geometry.Size(size.width * frac, size.height),
                                )
                            }
                        },
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    Box(
                        modifier = Modifier.size(30.dp).clip(CircleShape).jellyClickable(scaleOnPress = true, clipShape = CircleShape, onClick = onPlayerPrev),
                        contentAlignment = Alignment.Center,
                    ) {
                        AlQuranIcons.SkipPrev(tint = palette.englishInk, size = 15.dp)
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(palette.accentSoft)
                            .jellyClickable(scaleOnPress = true, clipShape = CircleShape, onClick = onPlayerPlayPause),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (recitationPlaying) {
                            AlQuranIcons.Pause(tint = palette.accentText, size = 15.dp)
                        } else {
                            AlQuranIcons.Play(tint = palette.accentText, size = 15.dp)
                        }
                    }
                    Box(
                        modifier = Modifier.size(30.dp).clip(CircleShape).jellyClickable(scaleOnPress = true, clipShape = CircleShape, onClick = onPlayerNext),
                        contentAlignment = Alignment.Center,
                    ) {
                        AlQuranIcons.SkipNext(tint = palette.englishInk, size = 15.dp)
                    }
                    Box(
                        modifier = Modifier.size(28.dp).clip(CircleShape).jellyClickable(scaleOnPress = true, clipShape = CircleShape, onClick = onPlayerRepeat),
                        contentAlignment = Alignment.Center,
                    ) {
                        val repTint = if (repeatMode == androidx.media3.common.Player.REPEAT_MODE_OFF) palette.dimInk else palette.accent
                        AlQuranIcons.Repeat(
                            tint = repTint,
                            repeatOne = repeatMode == androidx.media3.common.Player.REPEAT_MODE_ONE,
                            size = 14.dp,
                        )
                    }
                    Box(
                        modifier = Modifier.size(28.dp).clip(CircleShape).jellyClickable(scaleOnPress = true, clipShape = CircleShape, onClick = onPlayerPlaylist),
                        contentAlignment = Alignment.Center,
                    ) {
                        AlQuranIcons.Playlist(tint = palette.englishInk, size = 15.dp)
                    }
                }
            }
        } else {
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
        }

        Column(
            modifier = Modifier.padding(start = 10.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AnimatedVisibility(
                visible = showSwitchPill && playerBarActive,
                enter = fadeIn(tween(170)) +
                    slideInHorizontally(spring(dampingRatio = 0.58f, stiffness = 380f)) { -it / 2 } +
                    scaleIn(
                        spring(dampingRatio = 0.58f, stiffness = 380f),
                        initialScale = 0.45f,
                        transformOrigin = TransformOrigin(0f, 0.5f),
                    ),
                exit = fadeOut(tween(140)) +
                    slideOutHorizontally(tween(220)) { -it / 2 } +
                    scaleOut(tween(220), targetScale = 0.45f, transformOrigin = TransformOrigin(0f, 0.5f)),
            ) {
                Row(
                    modifier = Modifier
                        .height(34.dp)
                        .jellyClickable(scaleOnPress = true, clipShape = CircleShape, onClick = onSwitchClick)
                        .glassSurface(palette, CircleShape, opacity = glassOpacity, rimGlow = rimGlow, strong = true, backdrop = backdrop, blurDp = glassBlur)
                        .border(1.4.dp, palette.accent, CircleShape)
                        .padding(horizontal = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    AlQuranIcons.Repeat(tint = palette.accentText, size = 13.dp)
                    Text(
                        text = "Switch",
                        color = palette.accentText,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showBookmark) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .jellyClickable(scaleOnPress = true, clipShape = CircleShape, onClick = onBookmarkClick)
                            .glassSurface(palette, CircleShape, opacity = glassOpacity, rimGlow = rimGlow, strong = true, backdrop = backdrop, blurDp = glassBlur),
                        contentAlignment = Alignment.Center,
                    ) {
                        AlQuranIcons.Bookmark(filled = false, tint = palette.emblemInk, size = 17.dp)
                    }
                    Spacer(Modifier.width(10.dp))
                }
                if (bookSize > 1.dp) {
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
                    Spacer(Modifier.width(bookGap))
                }
                if (recSize > 1.dp) {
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
                    Spacer(Modifier.width(recGap))
                }
                if (trSize > 1.dp) {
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
                    Spacer(Modifier.width(trGap))
                }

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
                        text = if (ed.builtIn) "Included" else ed.language.uppercase(),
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

