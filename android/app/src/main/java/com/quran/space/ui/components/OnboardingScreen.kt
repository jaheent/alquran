package com.quran.space.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quran.space.data.MadaniPackManager
import com.quran.space.data.TranslationEdition
import com.quran.space.ui.ThemedAppEmblem
import com.quran.space.ui.theme.ArabicFont
import com.quran.space.ui.theme.MushafPaper
import com.quran.space.ui.theme.SpacePalette
import com.quran.space.ui.theme.ThemeMode
import com.quran.space.ui.theme.mushafColorsFor
import com.quran.space.ui.theme.toFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val SAMPLE_AYAH_AR = "فَإِنَّ مَعَ ٱلْعُسْرِ يُسْرًا"
private const val SAMPLE_AYAH_EN = "For indeed, with hardship comes ease."
private const val SAMPLE_TAJWEED = "فَإِ[n[نّ]َ مَعَ ٱلْعُسْرِ يُسْرًا"

/**
 * Calm first-launch setup flow (8 unhurried single-setting screens):
 * 0) Salam  1) Theme  2) Mushaf Paper  3) Arabic Font
 * 4) Text Sizes  5) Tajweed  6) Translations (Skip)  7) One-time Madani Download (Spiral)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    palette: SpacePalette,
    themeMode: ThemeMode,
    mushafPaper: MushafPaper,
    arabicFont: ArabicFont,
    arabicSize: Int,
    translationSize: Int,
    tajweedEnabled: Boolean,
    translationCatalog: List<TranslationEdition>,
    catalogLoading: Boolean,
    downloadedEditions: List<TranslationEdition>,
    activeTranslations: Set<String>,
    madaniPack: MadaniPackManager,
    sharedPages: Set<Int>,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectPaper: (MushafPaper) -> Unit,
    onSelectFont: (ArabicFont) -> Unit,
    onArabicSizeChange: (Int) -> Unit,
    onTranslationSizeChange: (Int) -> Unit,
    onTajweedChange: (Boolean) -> Unit,
    onLoadCatalog: () -> Unit,
    onDownloadTranslation: suspend (TranslationEdition) -> Boolean,
    onMadaniComplete: () -> Unit,
    onFinish: () -> Unit,
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var selectedToDownload by remember { mutableStateOf<Set<String>>(emptySet()) }
    var catalogQuery by remember { mutableStateOf("") }
    var madaniDone by remember { mutableIntStateOf(madaniPack.countDownloaded()) }
    var downloadPhase by remember { mutableStateOf("idle") } // idle | running | error | done
    var downloadNote by remember { mutableStateOf("") }
    var downloadError by remember { mutableStateOf<String?>(null) }
    var activeTranslationId by remember { mutableStateOf<String?>(null) }
    var completedTranslationIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val scope = rememberCoroutineScope()
    val previewFontFamily = remember(arabicFont) { arabicFont.toFontFamily() }
    val paperColors = mushafColorsFor(mushafPaper, palette)
    val isDarkPaper = mushafPaper == MushafPaper.DARK || mushafPaper == MushafPaper.BLACK ||
        (mushafPaper == MushafPaper.AUTO && palette.mode != ThemeMode.LIGHT)

    fun startDownloads() {
        if (downloadPhase == "running") return
        downloadPhase = "running"
        downloadError = null
        scope.launch {
            if (!madaniPack.isComplete()) {
                downloadNote = "Madani 1441H Mushaf"
                val ok = madaniPack.downloadAll(sharedPages) { done, _ ->
                    madaniDone = done
                }
                if (!ok) {
                    downloadPhase = "error"
                    downloadError = "Download paused at $madaniDone / ${MadaniPackManager.TOTAL_PAGES}. Check connection and retry."
                    return@launch
                }
                madaniDone = MadaniPackManager.TOTAL_PAGES
                onMadaniComplete()
            } else {
                madaniDone = MadaniPackManager.TOTAL_PAGES
                onMadaniComplete()
            }

            // Optional selected translations (with per-pill fill progress)
            val chosen = translationCatalog.filter {
                it.id in selectedToDownload && !it.builtIn && it.id !in completedTranslationIds
            }
            val failed = mutableListOf<String>()
            for ((idx, ed) in chosen.withIndex()) {
                activeTranslationId = ed.id
                val label = ed.englishName.ifBlank { ed.name }
                downloadNote = "Translation ${idx + 1}/${chosen.size} · $label"
                val ok = onDownloadTranslation(ed)
                if (ok) {
                    completedTranslationIds = completedTranslationIds + ed.id
                } else {
                    failed += label
                }
                activeTranslationId = null
            }

            if (failed.isNotEmpty()) {
                downloadPhase = "error"
                downloadError = "Failed: ${failed.joinToString(", ")}. Check connection and retry."
                return@launch
            }

            downloadNote = "Ready"
            downloadPhase = "done"
            delay(650L)
            onFinish()
        }
    }

    BackHandler(enabled = step in 1..7) {
        when {
            step == 4 -> step = 2
            step in 1..6 -> step -= 1
            step == 7 && downloadPhase == "error" -> step = 6
        }
    }

    LaunchedEffect(step) {
        if (step == 6 && translationCatalog.size <= 1 && !catalogLoading) {
            onLoadCatalog()
        }
        if (step == 7 && downloadPhase == "idle") {
            startDownloads()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Subtle step indicator dots at top (hidden on Salam)
        if (step > 0) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (i in 1..7) {
                    val active = i == step
                    val past = i < step
                    Box(
                        modifier = Modifier
                            .size(width = if (active) 18.dp else 5.dp, height = 5.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    active -> palette.accent
                                    past -> palette.emblemInk.copy(alpha = 0.55f)
                                    else -> palette.divider
                                },
                            ),
                    )
                }
            }
        }

        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                (fadeIn(tween(240)) + slideInHorizontally(tween(260)) { it / 8 * dir }) togetherWith
                    (fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { -it / 8 * dir })
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            label = "onboarding_step",
        ) { s ->
            when (s) {
                // 0. Salam
                0 -> StepShell(
                    palette = palette,
                    primaryLabel = "Begin",
                    onPrimary = { step = 1 },
                    showBack = false,
                    onBack = {},
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        ThemedAppEmblem(
                            palette = palette,
                            modifier = Modifier.size(116.dp),
                        )
                        Text(
                            text = "Assalamuعlaikum وrahmatullahi وbarakatuh",
                            color = palette.arabicInk,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            lineHeight = 28.sp,
                        )
                        Text(
                            text = "Let us set a calm reading space before preparing your offline mushaf.",
                            color = palette.dimInk,
                            fontSize = 13.5.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 20.sp,
                        )
                    }
                }

                // 1. Theme (Light / Dark — Sundus & Fiddah)
                1 -> StepShell(
                    palette = palette,
                    title = "Theme",
                    subtitle = "Sundus & Fiddah · switch anytime in Settings.",
                    primaryLabel = "Next",
                    onPrimary = { step = 2 },
                    showBack = true,
                    onBack = { step = 0 },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        listOf(
                            Triple(ThemeMode.LIGHT, "Light", "Durriyy · 24:35"),
                            Triple(ThemeMode.DARK, "Dark", "Mudhammah · 55:64"),
                        ).forEach { (mode, label, sub) ->
                            val selected = (mode == ThemeMode.LIGHT) == (themeMode == ThemeMode.LIGHT)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .vellumSurface(palette, RoundedCornerShape(18.dp), strong = selected)
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) palette.accent else palette.divider,
                                        shape = RoundedCornerShape(18.dp),
                                    )
                                    .clickable { onSelectTheme(mode) }
                                    .padding(vertical = 22.dp, horizontal = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                AlQuranIcons.ThemeToggle(
                                    isLight = mode == ThemeMode.LIGHT,
                                    tint = if (selected) palette.accent else palette.emblemInk,
                                    size = 22.dp,
                                )
                                Text(label, color = palette.arabicInk, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                                Text(sub, color = palette.dimInk, fontSize = 11.sp, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }

                // 2. Mushaf Paper
                2 -> StepShell(
                    palette = palette,
                    title = "Mushaf Paper",
                    subtitle = "Choose the reading surface for surahs.",
                    primaryLabel = "Next",
                    onPrimary = { step = 4 },
                    showBack = true,
                    onBack = { step = 1 },
                ) {
                    AyahPreviewCard(
                        paperColors = paperColors,
                        fontFamily = previewFontFamily,
                        arabicSize = arabicSize,
                        translationSize = translationSize,
                        tajweed = false,
                        isDarkPaper = isDarkPaper,
                    )
                    Spacer(Modifier.height(18.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MushafPaper.entries.forEach { option ->
                            val selected = option == mushafPaper
                            val sw = mushafColorsFor(option, palette)
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (selected) palette.accentSoft else palette.chipBg)
                                    .border(1.dp, if (selected) palette.accent else palette.divider, CircleShape)
                                    .clickable { onSelectPaper(option) }
                                    .padding(horizontal = 13.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(13.dp)
                                        .clip(CircleShape)
                                        .background(sw.background)
                                        .border(1.dp, palette.divider, CircleShape),
                                )
                                Text(
                                    text = option.label,
                                    color = if (selected) palette.accentText else palette.englishInk,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }

                // 3. Arabic Font
                3 -> StepShell(
                    palette = palette,
                    title = "Arabic Font",
                    subtitle = "Pick the script that feels easiest on your eyes.",
                    primaryLabel = "Next",
                    onPrimary = { step = 4 },
                    showBack = true,
                    onBack = { step = 2 },
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ArabicFont.entries.forEach { opt ->
                            val selected = opt == arabicFont
                            val fam = remember(opt) { opt.toFontFamily() }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .vellumSurface(palette, RoundedCornerShape(16.dp), strong = selected)
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) palette.accent else palette.divider,
                                        shape = RoundedCornerShape(16.dp),
                                    )
                                    .clickable { onSelectFont(opt) }
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = opt.label,
                                    color = if (selected) palette.accentText else palette.arabicInk,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = "بِسْمِ ٱللَّهِ",
                                        color = palette.arabicInk,
                                        fontFamily = fam,
                                        fontSize = 22.sp,
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Text Sizes
                4 -> StepShell(
                    palette = palette,
                    title = "Text Sizes",
                    subtitle = "Set comfortable defaults for Arabic and translation.",
                    primaryLabel = "Next",
                    onPrimary = { step = 5 },
                    showBack = true,
                    onBack = { step = 2 },
                ) {
                    AyahPreviewCard(
                        paperColors = paperColors,
                        fontFamily = previewFontFamily,
                        arabicSize = arabicSize,
                        translationSize = translationSize,
                        tajweed = false,
                        isDarkPaper = isDarkPaper,
                    )
                    Spacer(Modifier.height(20.dp))
                    val sliderColors = androidx.compose.material3.SliderDefaults.colors(
                        thumbColor = palette.emblemInk,
                        activeTrackColor = palette.accent,
                        inactiveTrackColor = palette.divider,
                    )
                    Text("Arabic Size ($arabicSize)", color = palette.englishInk, fontSize = 12.5.sp)
                    Slider(
                        value = arabicSize.toFloat(),
                        onValueChange = { onArabicSizeChange(it.toInt()) },
                        valueRange = 18f..36f,
                        colors = sliderColors,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Translation Size ($translationSize)", color = palette.englishInk, fontSize = 12.5.sp)
                    Slider(
                        value = translationSize.toFloat(),
                        onValueChange = { onTranslationSizeChange(it.toInt()) },
                        valueRange = 12f..24f,
                        colors = sliderColors,
                    )
                }

                // 5. Tajweed
                5 -> StepShell(
                    palette = palette,
                    title = "Tajweed Colors",
                    subtitle = "Color-coded pronunciation rules (uses Scheherazade).",
                    primaryLabel = "Next",
                    onPrimary = { step = 6 },
                    showBack = true,
                    onBack = { step = 4 },
                ) {
                    AyahPreviewCard(
                        paperColors = paperColors,
                        fontFamily = if (tajweedEnabled) ArabicFont.SCHEHERAZADE.toFontFamily() else previewFontFamily,
                        arabicSize = arabicSize,
                        translationSize = translationSize,
                        tajweed = tajweedEnabled,
                        isDarkPaper = isDarkPaper,
                    )
                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        listOf(false to "Off", true to "On").forEach { (enabled, label) ->
                            val selected = tajweedEnabled == enabled
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) palette.accentSoft else palette.chipBg)
                                    .border(1.dp, if (selected) palette.accent else palette.divider, RoundedCornerShape(14.dp))
                                    .clickable { onTajweedChange(enabled) }
                                    .padding(vertical = 14.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) palette.accentText else palette.englishInk,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }

                // 6. Optional Translations picker (full catalog + search + Skip)
                6 -> StepShell(
                    palette = palette,
                    title = "Translations",
                    subtitle = "Sahih International is already built in. Optionally add more now.",
                    primaryLabel = if (selectedToDownload.isEmpty()) "Continue to Download" else "Download (${selectedToDownload.size} + Mushaf)",
                    onPrimary = { step = 7 },
                    secondaryLabel = "Skip translations",
                    onSecondary = {
                        selectedToDownload = emptySet()
                        step = 7
                    },
                    showBack = true,
                    onBack = { step = 5 },
                    fillContent = true,
                ) {
                    val alreadyIds = downloadedEditions.map { it.id }.toSet() + activeTranslations
                    val q = catalogQuery.trim()
                    val filtered = remember(translationCatalog, alreadyIds, q) {
                        translationCatalog
                            .filter { !it.builtIn && it.id !in alreadyIds }
                            .filter { ed ->
                                q.isEmpty() ||
                                    ed.englishName.contains(q, ignoreCase = true) ||
                                    ed.name.contains(q, ignoreCase = true) ||
                                    ed.language.contains(q, ignoreCase = true) ||
                                    ed.languageLabel.contains(q, ignoreCase = true) ||
                                    ed.id.contains(q, ignoreCase = true)
                            }
                            .sortedWith(compareBy({ it.languageLabel }, { it.englishName }))
                    }

                    // Compact search bar matching Settings style
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.chipBg)
                            .border(1.dp, palette.divider, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AlQuranIcons.Search(tint = palette.dimInk, size = 15.dp)
                        Box(modifier = Modifier.weight(1f)) {
                            if (catalogQuery.isEmpty()) {
                                Text(
                                    "Search language or translator…",
                                    color = palette.dimInk,
                                    fontSize = 13.sp,
                                )
                            }
                            BasicTextField(
                                value = catalogQuery,
                                onValueChange = { catalogQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(color = palette.arabicInk, fontSize = 13.sp),
                                cursorBrush = SolidColor(palette.accent),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (catalogQuery.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .clickable { catalogQuery = "" },
                                contentAlignment = Alignment.Center,
                            ) {
                                AlQuranIcons.Close(tint = palette.dimInk, size = 13.dp)
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    if (catalogLoading && filtered.isEmpty()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text("Loading translation catalog…", color = palette.dimInk, fontSize = 13.sp)
                        }
                    } else if (filtered.isEmpty()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (q.isNotEmpty()) "No translations match \"$q\"." else "You can browse and add translations anytime inside Settings.",
                                color = palette.dimInk,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        Text(
                            text = "${filtered.size} editions available",
                            color = palette.dimInk,
                            fontSize = 11.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(filtered, key = { it.id }) { ed ->
                                val picked = ed.id in selectedToDownload
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(if (picked) palette.accentSoft else palette.chipBg)
                                        .border(1.dp, if (picked) palette.accent else palette.divider, RoundedCornerShape(11.dp))
                                        .clickable {
                                            selectedToDownload = if (picked) selectedToDownload - ed.id else selectedToDownload + ed.id
                                        }
                                        .padding(horizontal = 13.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = ed.englishName.ifBlank { ed.name },
                                            color = palette.arabicInk,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                        )
                                        Text(
                                            text = "${ed.languageLabel} · ${ed.name}",
                                            color = palette.dimInk,
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                        )
                                    }
                                    Text(
                                        text = if (picked) "Added" else "Add",
                                        color = if (picked) palette.accentText else palette.dimInk,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }
                }

                // 7. One-time required download with centered geometric spiral
                7 -> {
                    val fraction = (madaniDone.toFloat() / MadaniPackManager.TOTAL_PAGES.toFloat()).coerceIn(0f, 1f)
                    val animFraction by animateFloatAsState(
                        targetValue = fraction,
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = 120f),
                        label = "spiral_progress",
                    )
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        SpiralProgressIndicator(
                            progress = animFraction,
                            trackColor = palette.divider,
                            strokeColor = palette.accent,
                            coreColor = palette.emblemInk,
                            modifier = Modifier.size(216.dp),
                        )
                        Spacer(Modifier.height(28.dp))
                        Text(
                            text = "${(animFraction * 100).toInt()}%",
                            color = palette.arabicInk,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "$madaniDone / ${MadaniPackManager.TOTAL_PAGES} pages",
                            color = palette.dimInk,
                            fontSize = 13.sp,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = downloadError ?: downloadNote.ifEmpty { "Preparing offline mushaf…" },
                            color = if (downloadError != null) palette.arabicInk else palette.dimInk,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        if (selectedToDownload.isNotEmpty()) {
                            Spacer(Modifier.height(18.dp))
                            val chosenList = remember(translationCatalog, selectedToDownload) {
                                translationCatalog.filter { it.id in selectedToDownload && !it.builtIn }
                            }
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                chosenList.forEach { ed ->
                                    val isBusy = activeTranslationId == ed.id
                                    val isDone = ed.id in completedTranslationIds
                                    val fill = remember(ed.id) { androidx.compose.animation.core.Animatable(0f) }
                                    LaunchedEffect(isBusy, isDone) {
                                        if (isBusy) {
                                            fill.snapTo(0.06f)
                                            fill.animateTo(0.88f, tween(2400))
                                        } else if (isDone) {
                                            fill.animateTo(1f, tween(180))
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(CircleShape)
                                            .background(palette.chipBg)
                                            .border(
                                                1.dp,
                                                if (isBusy || isDone) palette.accent else palette.divider,
                                                CircleShape,
                                            ),
                                    ) {
                                        val frac = if (isDone) 1f else if (isBusy) fill.value else 0f
                                        if (frac > 0.005f) {
                                            Box(
                                                modifier = Modifier
                                                    .matchParentSize()
                                                    .drawBehind {
                                                        drawRect(
                                                            color = palette.accentSoft,
                                                            size = Size(size.width * frac, size.height),
                                                        )
                                                    },
                                            )
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = ed.englishName.ifBlank { ed.name },
                                                color = if (isBusy || isDone) palette.accentText else palette.englishInk,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                            )
                                            Text(
                                                text = when {
                                                    isDone -> "Ready"
                                                    isBusy -> "${(fill.value * 100).toInt()}%"
                                                    else -> "Queued"
                                                },
                                                color = if (isBusy || isDone) palette.accentText else palette.dimInk,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (downloadPhase == "error") {
                            Spacer(Modifier.height(20.dp))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(palette.accentSoft)
                                    .border(1.dp, palette.accent, CircleShape)
                                    .clickable { startDownloads() }
                                    .padding(horizontal = 24.dp, vertical = 11.dp),
                            ) {
                                Text("Retry download", color = palette.accentText, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepShell(
    palette: SpacePalette,
    title: String = "",
    subtitle: String = "",
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
    showBack: Boolean,
    onBack: () -> Unit,
    fillContent: Boolean = false,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 56.dp, bottom = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (title.isNotEmpty()) {
            Text(
                text = title,
                color = palette.arabicInk,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            if (subtitle.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = subtitle,
                    color = palette.dimInk,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = if (fillContent) 16.dp else 0.dp),
            verticalArrangement = if (fillContent) Arrangement.Top else Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            content()
        }

        if (secondaryLabel != null && onSecondary != null) {
            Text(
                text = secondaryLabel,
                color = palette.dimInk,
                fontSize = 12.5.sp,
                modifier = Modifier
                    .clickable(onClick = onSecondary)
                    .padding(vertical = 10.dp, horizontal = 16.dp),
            )
            Spacer(Modifier.height(4.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showBack) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(palette.chipBg)
                        .border(1.dp, palette.divider, CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    AlQuranIcons.Back(tint = palette.arabicInk, size = 18.dp)
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(palette.accentSoft)
                    .border(1.dp, palette.accent, CircleShape)
                    .clickable(onClick = onPrimary),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = primaryLabel,
                    color = palette.accentText,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun AyahPreviewCard(
    paperColors: com.quran.space.ui.theme.MushafColors,
    fontFamily: FontFamily,
    arabicSize: Int,
    translationSize: Int,
    tajweed: Boolean,
    isDarkPaper: Boolean,
) {
    val arText = remember(tajweed, isDarkPaper) {
        if (tajweed) parseTajweed(SAMPLE_TAJWEED, isDarkPaper = isDarkPaper)
        else androidx.compose.ui.text.AnnotatedString(SAMPLE_AYAH_AR)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(paperColors.background)
            .border(1.dp, paperColors.border, RoundedCornerShape(18.dp))
            .padding(horizontal = 20.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Text(
                text = arText,
                color = paperColors.ink,
                fontFamily = fontFamily,
                fontSize = arabicSize.sp,
                lineHeight = (arabicSize * 1.75f).sp,
                textAlign = TextAlign.Right,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Text(
            text = SAMPLE_AYAH_EN,
            color = paperColors.metaInk,
            fontSize = translationSize.sp,
            lineHeight = (translationSize * 1.45f).sp,
        )
    }
}

/**
 * Centered Archimedean geometric spiral growing outward from the center
 * to visualize one-time offline Mushaf download progress (0f..1f).
 */
@Composable
fun SpiralProgressIndicator(
    progress: Float,
    trackColor: Color,
    strokeColor: Color,
    coreColor: Color,
    modifier: Modifier = Modifier,
) {
    val totalSteps = 320
    val unitPoints = remember {
        val turns = 5.5f
        FloatArray((totalSteps + 1) * 2) { idx ->
            val i = idx / 2
            val t = i.toFloat() / totalSteps
            val angle = t * turns * 2f * PI.toFloat() - PI.toFloat() * 0.5f
            val rNorm = 0.08f + 0.92f * t
            if (idx % 2 == 0) cos(angle) * rNorm else sin(angle) * rNorm
        }
    }
    val trackPath = remember { Path() }
    val activePath = remember { Path() }

    Canvas(modifier = modifier) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val maxR = size.minDimension * 0.45f
        val activeSteps = (totalSteps * progress.coerceIn(0f, 1f)).toInt()

        trackPath.reset()
        activePath.reset()

        for (i in 0..totalSteps) {
            val x = cx + unitPoints[i * 2] * maxR
            val y = cy + unitPoints[i * 2 + 1] * maxR
            if (i == 0) trackPath.moveTo(x, y) else trackPath.lineTo(x, y)
            if (i <= activeSteps) {
                if (i == 0) activePath.moveTo(x, y) else activePath.lineTo(x, y)
            }
        }

        drawPath(
            path = trackPath,
            color = trackColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        if (activeSteps > 0) {
            drawPath(
                path = activePath,
                color = strokeColor,
                style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            // Glowing tip bead at leading edge of the spiral
            drawCircle(
                color = coreColor,
                radius = 4.2.dp.toPx(),
                center = Offset(
                    cx + unitPoints[activeSteps * 2] * maxR,
                    cy + unitPoints[activeSteps * 2 + 1] * maxR,
                ),
            )
        }
        drawCircle(color = coreColor.copy(alpha = 0.72f), radius = 3.dp.toPx(), center = Offset(cx, cy))
    }
}
