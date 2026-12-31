package com.quran.space.ui.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.quran.space.R

enum class TransitionFeel(
    val label: String,
    val fadeMs: Int,
    val enterScale: Float,
) {
    CALM("Calm", 340, 0.96f),
    SOFT_JELLY("Soft", 300, 0.90f),
    LIQUID_BOUNCE("Liquid", 280, 0.84f);

    fun scaleSpec(): FiniteAnimationSpec<Float> = when (this) {
        CALM -> tween(durationMillis = 360, easing = FastOutSlowInEasing)
        SOFT_JELLY -> spring(dampingRatio = 0.62f, stiffness = 340f)
        LIQUID_BOUNCE -> spring(dampingRatio = 0.42f, stiffness = 320f)
    }
}

enum class ArabicFont(val label: String, val fontRes: Int) {
    SCHEHERAZADE("Scheherazade", R.font.scheherazade_new),
    MISR("Misr", R.font.amiri_quran),
    KFGQPC("Uthmani", R.font.kfgqpc_uthmani),
    AMIRI("Amiri", R.font.amiri_regular),
}

fun ArabicFont.toFontFamily(): FontFamily = FontFamily(Font(fontRes))

enum class FontScope(val label: String) {
    BOTH("Both"),
    MUSHAF_ONLY("Mushaf"),
}

enum class ThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    BLACK("Black"),
}

enum class AccentPreset(val label: String, val swatchDark: Color, val swatchLight: Color) {
    BLUE("Blue", Color(0xFF9EC5FE), Color(0xFF2563EB)),
    EMERALD("Emerald", Color(0xFF6EE7B7), Color(0xFF059669)),
    GOLD("Gold", Color(0xFFE2C275), Color(0xFFB45309)),
    SILVER("Silver", Color(0xFFE5E7EB), Color(0xFF475569)),
}

data class SpacePalette(
    val mode: ThemeMode,
    val accentPreset: AccentPreset,
    // Space sky stays dark across every theme mode
    val skyTop: Color,
    val skyMid: Color,
    val skyBottom: Color,
    val starColors: List<Color>,
    val dustColors: List<Color>,
    val wispColors: List<Color>,
    val spaceLabel: Color,
    val spaceLine: Color,
    // Card/Glass/Text flip with ThemeMode
    val glassRgb: Color,
    val glassStrongRgb: Color,
    val readerSolid: Color,
    val glassBorder: Color,
    val rimColor: Color,
    val accent: Color,
    val accentSoft: Color,
    val accentText: Color,
    val arabicInk: Color,
    val englishInk: Color,
    val dimInk: Color,
    val emblemInk: Color,
    val divider: Color,
    val chipBg: Color,
)

fun paletteFor(mode: ThemeMode, accentPreset: AccentPreset): SpacePalette {
    // Locked Quranic color system: Sundus & Fiddah (76:21 · 55:64 · 24:35)
    // BLACK falls back cleanly to DARK so existing saved prefs never break.
    val isLight = mode == ThemeMode.LIGHT

    val accent = if (isLight) Color(0xFF2F6B55) else Color(0xFF68A889)
    val accentSoft = accent.copy(alpha = if (isLight) 0.12f else 0.16f)
    val accentText = if (isLight) Color(0xFF2A5244) else Color(0xFFC7D6CF)

    return SpacePalette(
        mode = if (isLight) ThemeMode.LIGHT else ThemeMode.DARK,
        accentPreset = accentPreset,
        // Light: Durriyy (24:35 pearly glass) | Dark: Mudhammah (55:64 deep green-black)
        skyTop = if (isLight) Color(0xFFF4F6F4) else Color(0xFF0A0F0D),
        skyMid = if (isLight) Color(0xFFF4F6F4) else Color(0xFF0A0F0D),
        skyBottom = if (isLight) Color(0xFFF4F6F4) else Color(0xFF0A0F0D),
        starColors = if (isLight) {
            listOf(Color(0xFF2A5244), Color(0xFF4F615A), Color(0xFF2F6B55))
        } else {
            listOf(Color(0xFFEDF2F0), Color(0xFFC7D6CF), Color(0xFF68A889))
        },
        dustColors = if (isLight) {
            listOf(Color(0x1C2A5244), Color(0x104F615A), Color(0x0A2F6B55))
        } else {
            listOf(Color(0x18C7D6CF), Color(0x1099ABA3), Color(0x0868A889))
        },
        wispColors = listOf(Color.Transparent, Color.Transparent, Color.Transparent),
        spaceLabel = if (isLight) Color(0xFF2A5244).copy(alpha = 0.85f) else Color(0xFFC7D6CF).copy(alpha = 0.80f),
        spaceLine = if (isLight) Color(0x17121D19) else Color(0x1CC7D6CF),
        glassRgb = if (isLight) Color(0xFFFBFCFB) else Color(0xFF0E1411),
        glassStrongRgb = if (isLight) Color(0xFFFFFFFF) else Color(0xFF0C120F),
        readerSolid = if (isLight) Color(0xFFF4F6F4) else Color(0xFF0A0F0D),
        glassBorder = if (isLight) Color(0x17121D19) else Color(0x24C7D6CF),
        rimColor = if (isLight) Color.White else Color(0xFFC7D6CF),
        accent = accent,
        accentSoft = accentSoft,
        accentText = accentText,
        arabicInk = if (isLight) Color(0xFF121D19) else Color(0xFFEDF2F0),
        englishInk = if (isLight) Color(0xFF2D3E37) else Color(0xFFD6E0DC),
        dimInk = if (isLight) Color(0xFF4F615A) else Color(0xFF99ABA3),
        emblemInk = if (isLight) Color(0xFF2A5244) else Color(0xFFC7D6CF),
        divider = if (isLight) Color(0x17121D19) else Color(0x1CC7D6CF),
        chipBg = if (isLight) Color(0xFFE7ECE9) else Color(0xFF1A2420),
    )
}

enum class MushafPaper(val label: String) {
    AUTO("App"),
    LIGHT("Light"),
    SEPIA("Sepia"),
    SAGE("Sage"),
    DARK("Dark"),
    BLACK("Black"),
}

data class MushafColors(
    val background: Color,
    val ink: Color,
    val metaInk: Color,
    val divider: Color,
    val badgeBg: Color,
    val badgeInk: Color,
    val border: Color,
)

fun mushafColorsFor(paper: MushafPaper, fallbackPalette: SpacePalette): MushafColors = when (paper) {
    MushafPaper.AUTO -> MushafColors(
        background = fallbackPalette.readerSolid,
        ink = fallbackPalette.arabicInk,
        metaInk = fallbackPalette.dimInk,
        divider = fallbackPalette.divider,
        badgeBg = fallbackPalette.accentSoft,
        badgeInk = fallbackPalette.accentText,
        border = fallbackPalette.glassBorder,
    )
    MushafPaper.LIGHT -> MushafColors(
        background = Color(0xFFF7F7F5),
        ink = Color(0xFF14171A),
        metaInk = Color(0xFF5A626A),
        divider = Color(0x1A14171A),
        badgeBg = Color(0x1214171A),
        badgeInk = Color(0xFF2C343C),
        border = Color(0x1F000000),
    )
    MushafPaper.SEPIA -> MushafColors(
        background = Color(0xFFF4ECD8),
        ink = Color(0xFF2E2417),
        metaInk = Color(0xFF6B5A44),
        divider = Color(0x222E2417),
        badgeBg = Color(0x1A8C6D3F),
        badgeInk = Color(0xFF5C4321),
        border = Color(0x268C6D3F),
    )
    MushafPaper.SAGE -> MushafColors(
        background = Color(0xFFE9F0EA),
        ink = Color(0xFF18291E),
        metaInk = Color(0xFF4F6657),
        divider = Color(0x1F18291E),
        badgeBg = Color(0x1A2D6A4F),
        badgeInk = Color(0xFF1B4332),
        border = Color(0x242D6A4F),
    )
    MushafPaper.DARK -> MushafColors(
        background = Color(0xFF121418),
        ink = Color(0xFFE6EAF0),
        metaInk = Color(0xFF939CA8),
        divider = Color(0x1AFFFFFF),
        badgeBg = Color(0x1AFFFFFF),
        badgeInk = Color(0xFFD5DCE6),
        border = Color(0x1FFFFFFF),
    )
    MushafPaper.BLACK -> MushafColors(
        background = Color(0xFF000000),
        ink = Color(0xFFD4D8DE),
        metaInk = Color(0xFF7D8590),
        divider = Color(0x1AFFFFFF),
        badgeBg = Color(0x14FFFFFF),
        badgeInk = Color(0xFFB8C0CC),
        border = Color(0x24FFFFFF),
    )
}
