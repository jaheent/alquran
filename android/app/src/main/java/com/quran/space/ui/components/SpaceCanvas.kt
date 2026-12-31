package com.quran.space.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.quran.space.ui.theme.SpacePalette
import com.quran.space.ui.theme.ThemeMode

/**
 * Calm static Sacred Geometry Lattice background.
 * Pure cached vector strokes faded radially via a single brush —
 * zero offscreen buffers, zero bitmaps, zero per-frame animation cost.
 */
@Composable
fun SpaceCanvas(
    palette: SpacePalette,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val isLight = palette.mode == ThemeMode.LIGHT
    val baseColor = palette.skyMid
    val lineColor = palette.emblemInk.copy(alpha = if (isLight) 0.11f else 0.095f)

    Spacer(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val w = size.width
                val h = size.height
                val dim = minOf(w, h)
                val unit = dim / 400f
                val cx = w * 0.5f
                val cy = h * 0.44f
                val maskRadius = dim * 0.52f

                val strokeBrush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to lineColor,
                        0.55f to lineColor.copy(alpha = lineColor.alpha * 0.5f),
                        1.0f to Color.Transparent,
                    ),
                    center = Offset(cx, cy),
                    radius = maskRadius,
                )

                val outerSide = 236f * unit
                val innerSide = 144f * unit
                val outerRectTopLeft = Offset(cx - outerSide * 0.5f, cy - outerSide * 0.5f)
                val innerRectTopLeft = Offset(cx - innerSide * 0.5f, cy - innerSide * 0.5f)
                val outerSize = Size(outerSide, outerSide)
                val innerSize = Size(innerSide, innerSide)

                val strokeOuter = Stroke(width = 0.9f * unit.coerceAtLeast(1f))
                val strokeCircleOuter = Stroke(width = 0.8f * unit.coerceAtLeast(1f))
                val strokeCircleInner = Stroke(width = 0.7f * unit.coerceAtLeast(1f))
                val strokeInner = Stroke(width = 0.65f * unit.coerceAtLeast(1f))
                val diag = 142f * unit

                onDrawBehind {
                    drawRect(color = baseColor)

                    // 8-point octagonal star squares
                    drawRect(brush = strokeBrush, topLeft = outerRectTopLeft, size = outerSize, style = strokeOuter)
                    withTransform({ rotate(degrees = 45f, pivot = Offset(cx, cy)) }) {
                        drawRect(brush = strokeBrush, topLeft = outerRectTopLeft, size = outerSize, style = strokeOuter)
                    }

                    // Concentric framing rings
                    drawCircle(brush = strokeBrush, radius = 167f * unit, center = Offset(cx, cy), style = strokeCircleOuter)
                    drawCircle(brush = strokeBrush, radius = 118f * unit, center = Offset(cx, cy), style = strokeCircleInner)

                    // Inner 8-point star squares
                    drawRect(brush = strokeBrush, topLeft = innerRectTopLeft, size = innerSize, style = strokeInner)
                    withTransform({ rotate(degrees = 45f, pivot = Offset(cx, cy)) }) {
                        drawRect(brush = strokeBrush, topLeft = innerRectTopLeft, size = innerSize, style = strokeInner)
                    }

                    // Subtle axis crosshairs & 45° diagonals
                    val axisHalf = 200f * unit
                    drawLine(brush = strokeBrush, start = Offset(cx, cy - axisHalf), end = Offset(cx, cy + axisHalf), strokeWidth = 0.55f * unit.coerceAtLeast(1f))
                    drawLine(brush = strokeBrush, start = Offset(cx - axisHalf, cy), end = Offset(cx + axisHalf, cy), strokeWidth = 0.55f * unit.coerceAtLeast(1f))
                    drawLine(brush = strokeBrush, start = Offset(cx - diag, cy - diag), end = Offset(cx + diag, cy + diag), strokeWidth = 0.45f * unit.coerceAtLeast(1f))
                    drawLine(brush = strokeBrush, start = Offset(cx + diag, cy - diag), end = Offset(cx - diag, cy + diag), strokeWidth = 0.45f * unit.coerceAtLeast(1f))
                }
            },
    )
}
