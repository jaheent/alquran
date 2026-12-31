package com.quran.space.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.quran.space.ui.theme.SpacePalette

/** Provided at root so floating glass surfaces sample the live drifting Space sky (and content below sheets). */
val LocalGlassBackdrop = staticCompositionLocalOf<Backdrop?> { null }
val LocalGlassBlurPx = staticCompositionLocalOf { 16 }

/**
 * Liquid glass surface powered by io.github.kyant0:backdrop (Android 13+ AGSL refraction + RenderEffect blur).
 * Falls back cleanly to cached translucent glass on older Android or when backdrop is null.
 */
fun Modifier.glassSurface(
    palette: SpacePalette,
    shape: Shape,
    opacity: Float = 0.90f,
    rimGlow: Boolean = true,
    strong: Boolean = false,
    backdrop: Backdrop? = null,
    blurDp: Int = 16,
): Modifier {
    val alpha = if (strong) (opacity + 0.05f).coerceAtMost(0.95f) else opacity.coerceIn(0.35f, 0.90f)
    val fill = (if (strong) palette.glassStrongRgb else palette.glassRgb).copy(alpha = alpha)
    val rimAlpha = if (rimGlow) 0.28f else 0f
    val borderBrushColorTop = palette.rimColor.copy(alpha = rimAlpha)
    val borderColorBottom = palette.glassBorder.copy(alpha = 0.10f)

    if (backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurDp > 0) {
        return this
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    vibrancy()
                    blur(blurDp.dp.toPx())
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        lens(
                            refractionHeight = 10.dp.toPx(),
                            refractionAmount = 18.dp.toPx(),
                            depthEffect = true,
                            chromaticAberration = false,
                        )
                    }
                },
                onDrawSurface = {
                    drawRect(fill)
                },
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(borderBrushColorTop, palette.glassBorder, borderColorBottom),
                ),
                shape = shape,
            )
    }

    return this
        .clip(shape)
        .background(fill, shape)
        .border(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(borderBrushColorTop, palette.glassBorder, borderColorBottom),
            ),
            shape = shape,
        )
        .drawWithCache {
            val rimBrush = if (rimGlow) {
                Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        palette.rimColor.copy(alpha = 0.40f),
                        Color.Transparent,
                    ),
                )
            } else null
            val start = Offset(size.width * 0.14f, 1f)
            val end = Offset(size.width * 0.86f, 1f)

            onDrawWithContent {
                drawContent()
                if (rimBrush != null) {
                    drawLine(brush = rimBrush, start = start, end = end, strokeWidth = 1f)
                }
            }
        }
}

/**
 * Thin opaque Vellum plane with zero blur overhead: soft vertical gradient fill,
 * crisp 1px top-edge silver highlight, and no heavy borders.
 */
fun Modifier.vellumSurface(
    palette: SpacePalette,
    shape: Shape,
    strong: Boolean = false,
): Modifier {
    val isLight = palette.mode == com.quran.space.ui.theme.ThemeMode.LIGHT
    val topColor = if (isLight) {
        Color(0xFFFBFCFB).copy(alpha = if (strong) 0.98f else 0.94f)
    } else {
        Color(0xFF121916).copy(alpha = if (strong) 0.98f else 0.92f)
    }
    val bottomColor = if (isLight) {
        Color(0xFFF4F6F4).copy(alpha = if (strong) 0.92f else 0.86f)
    } else {
        Color(0xFF0E1411).copy(alpha = if (strong) 0.94f else 0.86f)
    }
    val edgeTop = if (isLight) Color.White else palette.emblemInk.copy(alpha = 0.14f)
    val edgeBottom = palette.divider

    return this
        .clip(shape)
        .background(
            brush = Brush.verticalGradient(colors = listOf(topColor, bottomColor)),
            shape = shape,
        )
        .border(
            width = 1.dp,
            brush = Brush.verticalGradient(colors = listOf(edgeTop, edgeBottom)),
            shape = shape,
        )
}

/** Lighter list-row vellum modifier with zero per-frame shader overhead for 120Hz LazyColumn scrolling. */
fun Modifier.fastGlassRow(
    palette: SpacePalette,
    shape: Shape,
    opacity: Float,
    rimGlow: Boolean,
): Modifier = vellumSurface(palette = palette, shape = shape, strong = false)

/** Solid non-transparent reading surface for distraction-free Quran & Ponder reading. */
fun Modifier.solidReadingSurface(
    palette: SpacePalette,
    shape: Shape,
): Modifier = this
    .clip(shape)
    .background(palette.readerSolid, shape)
    .border(width = 1.dp, color = palette.glassBorder, shape = shape)
