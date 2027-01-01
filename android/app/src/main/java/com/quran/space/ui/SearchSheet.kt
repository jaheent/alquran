package com.quran.space.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import com.quran.space.ui.components.AlQuranIcons
import com.quran.space.ui.components.jellyClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quran.space.data.Ayah
import com.quran.space.data.Hadith
import com.quran.space.data.HadithRepository
import com.quran.space.data.JournalEntry
import com.quran.space.data.JournalTopic
import com.quran.space.data.SurahMeta
import com.quran.space.data.SearchShortcut
import com.quran.space.data.TranslatedAyahHit
import com.quran.space.data.TranslatedHadithHit
import com.quran.space.data.buildMatchSnippet
import com.quran.space.data.containsArabic
import com.quran.space.data.highlightMatch
import com.quran.space.ui.components.glassSurface
import com.quran.space.ui.theme.SpacePalette


@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SearchSheet(
    palette: SpacePalette,
    backdrop: com.kyant.backdrop.Backdrop,
    glassOpacity: Float,
    glassBlur: Int,
    rimGlow: Boolean,
    query: String,
    shortcutHit: SearchShortcut?,
    excludeQuran: Boolean,
    excludeHadith: Boolean,
    excludePonder: Boolean,
    hadithInstalled: Boolean = true,
    onOpenHadithDownload: () -> Unit = {},
    surahHits: List<SurahMeta>,
    ayahHits: List<Ayah>,
    translatedAyahHits: List<TranslatedAyahHit>,
    hadithHits: List<Hadith>,
    translatedHadithHits: List<TranslatedHadithHit>,
    topicHits: List<JournalTopic>,
    entryHits: List<JournalEntry>,
    onToggleQuran: () -> Unit,
    onToggleHadith: () -> Unit,
    onTogglePonder: () -> Unit,
    onQueryChange: (String) -> Unit,
    onPickShortcut: (SearchShortcut) -> Unit,
    onPickSurah: (Int) -> Unit,
    onPickAyah: (Ayah) -> Unit,
    onPickTranslatedAyah: (TranslatedAyahHit) -> Unit,
    onPickHadith: (Hadith) -> Unit,
    onPickTranslatedHadith: (TranslatedHadithHit) -> Unit,
    onPickTopic: (JournalTopic) -> Unit,
    onPickEntry: (JournalEntry) -> Unit,
    onClose: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 390.dp)
            .glassSurface(palette, RoundedCornerShape(24.dp), opacity = glassOpacity, rimGlow = rimGlow, strong = true, backdrop = backdrop, blurDp = glassBlur)
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Search", color = palette.arabicInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "Close",
                color = palette.dimInk,
                fontSize = 12.sp,
                modifier = Modifier.jellyClickable(onClick = onClose),
            )
        }

        Spacer(Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(palette.chipBg)
                .border(1.dp, palette.glassBorder, RoundedCornerShape(13.dp))
                .padding(start = 13.dp, end = 6.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            "Search Quran, Hadith & Ponder…",
                            color = palette.dimInk,
                            fontSize = 12.5.sp,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(color = palette.arabicInk, fontSize = 13.sp),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (query.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .jellyClickable(scaleOnPress = true, clipShape = CircleShape) {
                                onQueryChange("")
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        AlQuranIcons.Close(tint = palette.dimInk, size = 14.dp)
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Section exclude/include chips
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FilterChip(palette, "Quran", excluded = excludeQuran, onClick = onToggleQuran)
            FilterChip(palette, "Hadith", excluded = excludeHadith, onClick = onToggleHadith)
            FilterChip(palette, "Ponder", excluded = excludePonder, onClick = onTogglePonder)
        }

        if (query.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            if (!hadithInstalled && !excludeHadith) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.chipBg)
                        .border(1.dp, palette.divider, RoundedCornerShape(10.dp))
                        .jellyClickable(onClick = onOpenHadithDownload)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Hadith library not downloaded",
                        color = palette.dimInk,
                        fontSize = 11.5.sp,
                    )
                    Text(
                        text = "Download",
                        color = palette.accentText,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            val noHits = shortcutHit == null &&
                surahHits.isEmpty() &&
                ayahHits.isEmpty() &&
                translatedAyahHits.isEmpty() &&
                hadithHits.isEmpty() &&
                translatedHadithHits.isEmpty() &&
                topicHits.isEmpty() &&
                entryHits.isEmpty()
            if (noHits) {
                Text(
                    "No matches for \"$query\".",
                    color = palette.dimInk,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(4.dp),
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    shortcutHit?.let { sc ->
                        item(key = "shortcut") {
                            val (label, right, body) = when (sc) {
                                is SearchShortcut.AyahRef -> Triple("Jump · Ayah", "${sc.surah}:${sc.ayah}", "Open Surah ${sc.surah}, Ayah ${sc.ayah}")
                                is SearchShortcut.SurahRef -> Triple("Jump · Surah", "#${sc.surah}", "Open Surah ${sc.surah}")
                                is SearchShortcut.JuzRef -> Triple("Jump · Juz", "Juz ${sc.juz}", "Open Juz ${sc.juz}")
                                is SearchShortcut.HadithRef -> Triple(
                                    "Jump · Hadith",
                                    "#${com.quran.space.data.formatHadithNumber(sc.number)}",
                                    "Open ${HadithRepository.collectionNameEn(sc.collection)} #${com.quran.space.data.formatHadithNumber(sc.number)}",
                                )
                            }
                            SearchResultRow(
                                palette = palette,
                                topLeft = label,
                                topRight = right,
                                body = body,
                                onClick = { onPickShortcut(sc) },
                            )
                        }
                    }
                    items(surahHits, key = { "surah_${it.number}" }) { s ->
                        SearchResultRow(
                            palette = palette,
                            topLeft = "Quran · Surah ${s.number} · ${s.revelationLabel}",
                            topRight = "${s.ayahCount} ayahs",
                            body = "${s.nameEn} — ${s.nameAr}",
                            query = query,
                            onClick = { onPickSurah(s.number) },
                        )
                    }
                    items(ayahHits, key = { "ayah_${it.key}" }) { a ->
                        SearchResultRow(
                            palette = palette,
                            topLeft = "Quran · Ayah ${a.key}",
                            topRight = a.surahNameEn,
                            body = if (containsArabic(query)) a.arabicUthmani else a.englishSahih,
                            query = query,
                            onClick = { onPickAyah(a) },
                        )
                    }
                    items(translatedAyahHits, key = { "tr_ayah_${it.editionId}_${it.key}" }) { th ->
                        SearchResultRow(
                            palette = palette,
                            topLeft = "Quran · Ayah ${th.key}",
                            topRight = th.languageLabel,
                            body = th.text,
                            query = query,
                            onClick = { onPickTranslatedAyah(th) },
                        )
                    }
                    items(hadithHits, key = { "hadith_${it.collection}_${it.hadithNumber}" }) { h ->
                        SearchResultRow(
                            palette = palette,
                            topLeft = "Hadith · ${h.collectionNameEn} #${h.numberLabel}",
                            topRight = "Book ${h.bookNumber}",
                            body = if (containsArabic(query)) h.textAr else h.textEn,
                            query = query,
                            onClick = { onPickHadith(h) },
                        )
                    }
                    items(translatedHadithHits, key = { "tr_hadith_${it.editionId}_${it.hadithNumber}" }) { th ->
                        SearchResultRow(
                            palette = palette,
                            topLeft = "Hadith · ${HadithRepository.collectionNameEn(th.collection)} #${com.quran.space.data.formatHadithNumber(th.hadithNumber)}",
                            topRight = th.languageLabel,
                            body = th.text,
                            query = query,
                            onClick = { onPickTranslatedHadith(th) },
                        )
                    }
                    items(topicHits, key = { "topic_${it.id}" }) { t ->
                        SearchResultRow(
                            palette = palette,
                            topLeft = "Ponder · Topic",
                            topRight = "Open",
                            body = t.name,
                            query = query,
                            onClick = { onPickTopic(t) },
                        )
                    }
                    items(entryHits, key = { "entry_${it.id}" }) { e ->
                        SearchResultRow(
                            palette = palette,
                            topLeft = "Ponder · ${e.ref}",
                            topRight = e.date,
                            body = e.title,
                            query = query,
                            onClick = { onPickEntry(e) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterChip(
    palette: SpacePalette,
    label: String,
    excluded: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (excluded) Color.Transparent else palette.accentSoft)
            .border(1.dp, if (excluded) palette.divider else palette.accent, CircleShape)
            .jellyClickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 5.dp),
    ) {
        Text(
            text = label,
            color = if (excluded) palette.dimInk else palette.accentText,
            fontSize = 11.sp,
            textDecoration = if (excluded) TextDecoration.LineThrough else TextDecoration.None,
        )
    }
}

@Composable
private fun SearchResultRow(
    palette: SpacePalette,
    topLeft: String,
    topRight: String,
    body: String,
    query: String = "",
    onClick: () -> Unit,
) {
    val snippet = remember(body, query) { buildMatchSnippet(body, query) }
    val highlighted = remember(snippet, query) { highlightMatch(snippet, query) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .jellyClickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(topLeft, color = palette.accentText, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
            Text(topRight, color = palette.dimInk, fontSize = 10.5.sp)
        }
        Text(highlighted, color = palette.englishInk, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

