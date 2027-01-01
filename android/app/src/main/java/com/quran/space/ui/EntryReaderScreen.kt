package com.quran.space.ui

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quran.space.data.Ayah
import com.quran.space.data.JournalEntry
import com.quran.space.data.JournalTable
import com.quran.space.ui.components.solidReadingSurface
import com.quran.space.ui.theme.SpacePalette
import com.quran.space.ui.theme.ThemeMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EntryReaderScreen(
    palette: SpacePalette,
    entry: JournalEntry,
    ayahMap: Map<String, Ayah>,
    arabicSize: Int,
    translationSize: Int,
    arabicFontFamily: androidx.compose.ui.text.font.FontFamily?,
    visualUrl: String? = null,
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
            // Standalone Ponder: display strictly excerpts approved in ponders/*.md (never pull full ayahs from quran_core.db)
            entry.excerpts.forEach { ex ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (ex.ref.isNotBlank()) {
                        Text(
                            text = ex.ref,
                            color = palette.accentText,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.5.sp,
                        )
                    }
                    if (ex.ar.isNotBlank()) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = ex.ar,
                                color = palette.arabicInk,
                                fontFamily = arabicFontFamily,
                                fontSize = (if (ex.ar.length > 90) arabicSize - 4 else arabicSize - 1).coerceAtLeast(16).sp,
                                lineHeight = (if (ex.ar.length > 90) arabicSize * 1.65f else arabicSize * 1.95f).sp,
                                textAlign = TextAlign.Right,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    if (ex.en.isNotBlank()) {
                        Text(
                            text = ex.en,
                            color = palette.englishInk,
                            fontSize = translationSize.sp,
                            lineHeight = (translationSize * 1.62f).sp,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    HorizontalDivider(color = palette.divider)
                }
            }

            // Embedded offline interactive visual sits above prose always
            if (entry.visualAsset.isNotBlank()) {
                PonderVisualCard(
                    assetPath = entry.visualAsset,
                    palette = palette,
                    resolvedUrl = visualUrl,
                )
            }

            entry.sections.forEach { section ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = section.label.uppercase(),
                        color = palette.accentText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp,
                    )
                    if (section.body.isNotBlank()) {
                        Text(
                            text = section.body,
                            color = palette.englishInk,
                            fontSize = translationSize.sp,
                            lineHeight = (translationSize * 1.62f).sp,
                        )
                    }
                    if (section.table != null) {
                        PonderTableCard(
                            table = section.table,
                            palette = palette,
                            arabicFontFamily = arabicFontFamily,
                        )
                    }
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
                    "Root & word study"
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("[1] Ayahs: $refs", color = palette.dimInk, fontSize = 11.5.sp, lineHeight = 17.sp)
                    Text(
                        "[2] Text: Uthmani Hafs & Sahih International",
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

@Composable
private fun PonderTableCard(
    table: JournalTable,
    palette: SpacePalette,
    arabicFontFamily: androidx.compose.ui.text.font.FontFamily?,
) {
    val hScroll = rememberScrollState()
    val colWidths = remember(table) {
        table.headers.mapIndexed { idx, h ->
            val maxLen = maxOf(h.length, table.rows.maxOfOrNull { it.getOrNull(idx)?.length ?: 0 } ?: 0)
            when {
                idx == 0 && maxLen <= 10 -> 64.dp
                maxLen <= 18 -> 124.dp
                else -> 168.dp
            }
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, palette.divider, RoundedCornerShape(12.dp))
            .horizontalScroll(hScroll),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .background(palette.chipBg)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                table.headers.forEachIndexed { idx, header ->
                    Text(
                        text = header,
                        color = palette.accentText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .width(colWidths[idx])
                            .padding(end = 8.dp),
                    )
                }
            }
            HorizontalDivider(color = palette.divider)
            table.rows.forEachIndexed { rIdx, row ->
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                ) {
                    table.headers.indices.forEach { cIdx ->
                        val cell = row.getOrNull(cIdx).orEmpty()
                        val hasArabic = cell.any { it in '\u0600'..'\u06FF' }
                        Text(
                            text = cell,
                            color = if (cIdx == 0) palette.accentText else palette.arabicInk,
                            fontFamily = if (hasArabic) arabicFontFamily else null,
                            fontSize = if (hasArabic) 14.sp else 11.5.sp,
                            fontWeight = if (cIdx == 0) FontWeight.SemiBold else FontWeight.Normal,
                            lineHeight = if (hasArabic) 22.sp else 16.sp,
                            modifier = Modifier
                                .width(colWidths[cIdx])
                                .padding(end = 8.dp),
                        )
                    }
                }
                if (rIdx < table.rows.lastIndex) {
                    HorizontalDivider(color = palette.divider.copy(alpha = 0.6f))
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun PonderVisualCard(
    assetPath: String,
    palette: SpacePalette,
    resolvedUrl: String? = null,
) {
    val context = LocalContext.current
    val targetUrl = remember(assetPath, resolvedUrl) {
        when {
            !resolvedUrl.isNullOrBlank() -> resolvedUrl
            assetPath.startsWith("visuals/") &&
                !assetPath.contains("..") &&
                runCatching { context.assets.open(assetPath).use { true } }.getOrDefault(false) ->
                "file:///android_asset/$assetPath"
            else -> null
        }
    }
    if (targetUrl == null) return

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
                    loadUrl(targetUrl)
                }
            },
            update = { webView ->
                webView.setBackgroundColor(bgColorInt)
                if (webView.url != targetUrl) {
                    webView.loadUrl(targetUrl)
                }
                webView.evaluateJavascript("window.__qsTheme='$themeName';$applyThemeJs", null)
            },
        )
    }
}

