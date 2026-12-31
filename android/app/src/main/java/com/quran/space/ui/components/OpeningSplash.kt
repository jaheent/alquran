package com.quran.space.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

// Locked Sundus & Fiddah splash tokens (76:21 · 55:64 · 24:35)
private val SplashDarkBg = Color(0xFF0A0F0D)
private val SplashDarkInk = Color(0xFFC7D6CF)
private val SplashLightBg = Color(0xFFF4F6F4)
private val SplashLightInk = Color(0xFF2A5244)
private val CalmEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Calm opening reveal for the 9C Kufic القرآن emblem.
 * Runs right-to-left (~1.85s total) then crossfades smoothly into the app.
 */
@Composable
fun OpeningSplash(
    onFinished: () -> Unit,
    isLight: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val bgColor = if (isLight) SplashLightBg else SplashDarkBg
    val inkColor = if (isLight) SplashLightInk else SplashDarkInk
    val timeline = remember { Animatable(0f) }

    val paths = remember {
        object {
            val alif = Path().apply {
                moveTo(366f, 196f)
                lineTo(366f, 342f)
            }
            val lamQaf = Path().apply {
                moveTo(322f, 196f)
                lineTo(322f, 322f)
                cubicTo(322f, 334f, 314f, 342f, 302f, 342f)
                lineTo(254f, 342f)
                cubicTo(242f, 342f, 234f, 334f, 234f, 322f)
                lineTo(234f, 280f)
                cubicTo(234f, 268f, 242f, 260f, 254f, 260f)
                lineTo(280f, 260f)
                cubicTo(292f, 260f, 298f, 266f, 298f, 278f)
                lineTo(298f, 300f)
            }
            val ra = Path().apply {
                moveTo(212f, 302f)
                lineTo(212f, 352f)
                cubicTo(212f, 364f, 204f, 372f, 192f, 372f)
                lineTo(170f, 372f)
            }
            val alif2 = Path().apply {
                moveTo(176f, 196f)
                lineTo(176f, 274f)
            }
            val madda = Path().apply {
                moveTo(156f, 170f)
                lineTo(196f, 170f)
            }
            val noon = Path().apply {
                moveTo(138f, 260f)
                lineTo(138f, 324f)
                cubicTo(138f, 336f, 146f, 344f, 158f, 344f)
            }
            val measure = PathMeasure()
            val scratch = Path()
        }
    }

    LaunchedEffect(Unit) {
        timeline.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1850, easing = { it }),
        )
        delay(60)
        onFinished()
    }

    val t = timeline.value
    val exitProgress = segment(t, 0.80f, 1.00f)
    val screenAlpha = 1f - exitProgress

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = screenAlpha }
            .background(bgColor),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier.size(188.dp),
        ) {
            val s = size.width / 512f
            withTransform({ scale(scaleX = s, scaleY = s, pivot = Offset.Zero) }) {
                drawTrimmedStroke(paths.alif, paths.measure, paths.scratch, segment(t, 0.14f, 0.34f), 21f, 1f, inkColor)
                drawTrimmedStroke(paths.lamQaf, paths.measure, paths.scratch, segment(t, 0.21f, 0.56f), 21f, 1f, inkColor)
                drawTrimmedStroke(paths.ra, paths.measure, paths.scratch, segment(t, 0.36f, 0.54f), 21f, 1f, inkColor)
                drawTrimmedStroke(paths.alif2, paths.measure, paths.scratch, segment(t, 0.41f, 0.58f), 21f, 1f, inkColor)
                drawTrimmedStroke(paths.madda, paths.measure, paths.scratch, segment(t, 0.50f, 0.64f), 11f, 1f, inkColor)
                drawTrimmedStroke(paths.noon, paths.measure, paths.scratch, segment(t, 0.46f, 0.64f), 21f, 1f, inkColor)

                drawDiamondNuqta(280f, 225f, segment(t, 0.51f, 0.70f), inkColor)
                drawDiamondNuqta(250f, 225f, segment(t, 0.55f, 0.74f), inkColor)
                drawDiamondNuqta(158f, 303f, segment(t, 0.59f, 0.78f), inkColor)
            }
        }
    }
}

private fun segment(t: Float, start: Float, end: Float): Float {
    if (t <= start) return 0f
    if (t >= end) return 1f
    return CalmEasing.transform((t - start) / (end - start))
}

private fun DrawScope.drawTrimmedStroke(
    source: Path,
    measure: PathMeasure,
    scratch: Path,
    progress: Float,
    width: Float,
    alpha: Float,
    ink: Color,
) {
    if (progress <= 0f) return
    val fadeIn = (progress * 8f).coerceAtMost(1f)
    measure.setPath(source, false)
    scratch.reset()
    measure.getSegment(0f, measure.length * progress, scratch, true)
    drawPath(
        path = scratch,
        color = ink.copy(alpha = alpha * fadeIn),
        style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

private fun DrawScope.drawDiamondNuqta(cx: Float, cy: Float, progress: Float, ink: Color) {
    if (progress <= 0f) return
    val half = 9f * (0.7f + 0.3f * progress)
    rotate(degrees = 45f, pivot = Offset(cx, cy)) {
        drawRoundRect(
            color = ink.copy(alpha = progress),
            topLeft = Offset(cx - half, cy - half),
            size = Size(half * 2f, half * 2f),
            cornerRadius = CornerRadius(4.5f * (0.7f + 0.3f * progress)),
        )
    }
}
