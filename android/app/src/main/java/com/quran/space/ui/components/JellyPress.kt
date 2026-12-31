package com.quran.space.ui.components

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Global toggle for tactile press feedback (controlled in Settings -> Appearance). */
val LocalJellyPressEnabled = staticCompositionLocalOf { true }

private const val MIN_SQUASH_HOLD_MS = 72L

private fun targetPressScale(size: IntSize): Float =
    if (size.height > 0 && size.width > size.height * 1.8f) 0.962f else 0.885f

/**
 * Tactile Rim press feedback driven by Animatable:
 * aspect-aware scale (0.962f wide pills/cards, 0.885f circles) with a minimum
 * visible squash window so quick taps feel just as responsive as long presses.
 */
fun Modifier.jellyPressScale(pressed: Boolean): Modifier = composed {
    val enabled = LocalJellyPressEnabled.current
    val scale = remember { Animatable(1f) }
    var measuredSize by remember { mutableStateOf(IntSize.Zero) }
    var downAtMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(pressed, enabled) {
        if (!enabled) {
            scale.snapTo(1f)
            return@LaunchedEffect
        }
        if (pressed) {
            downAtMs = SystemClock.uptimeMillis()
            scale.animateTo(
                targetPressScale(measuredSize),
                spring(dampingRatio = 0.72f, stiffness = 2200f),
            )
        } else {
            val elapsed = SystemClock.uptimeMillis() - downAtMs
            val waitMs = (MIN_SQUASH_HOLD_MS - elapsed).coerceAtLeast(0L)
            if (waitMs > 0L) {
                scale.animateTo(
                    targetPressScale(measuredSize),
                    spring(dampingRatio = 0.72f, stiffness = 2400f),
                )
                delay(waitMs)
            }
            scale.animateTo(1f, spring(dampingRatio = 0.46f, stiffness = 460f))
        }
    }

    this
        .onSizeChanged { measuredSize = it }
        .graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        }
}

/**
 * Full-surface clickable with subtle radial touch glow and instant click dispatch.
 * Scale press (`scaleOnPress = true`) guarantees a visible squash + jelly rebound
 * even on quick taps instead of cancelling immediately on finger-up.
 */
fun Modifier.jellyClickable(
    enabled: Boolean = true,
    scaleOnPress: Boolean = false,
    clipShape: Shape? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val jellyEnabled = LocalJellyPressEnabled.current && scaleOnPress
    val scale = remember { Animatable(1f) }
    val glowAlpha = remember { Animatable(0f) }
    var touchOrigin by remember { mutableStateOf(Offset.Unspecified) }
    var measuredSize by remember { mutableStateOf(IntSize.Zero) }
    val scope = rememberCoroutineScope()

    this
        .onSizeChanged { measuredSize = it }
        .graphicsLayer {
            if (jellyEnabled && enabled) {
                scaleX = scale.value
                scaleY = scale.value
            }
        }
        .then(if (clipShape != null) Modifier.clip(clipShape) else Modifier)
        .drawWithContent {
            drawContent()
            if (enabled && glowAlpha.value > 0.01f) {
                val center = if (touchOrigin != Offset.Unspecified) touchOrigin else Offset(size.width / 2f, size.height / 2f)
                val radius = maxOf(size.width, size.height) * 0.65f
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.14f * glowAlpha.value), Color.Transparent),
                        center = center,
                        radius = radius,
                    ),
                )
            }
        }
        .pointerInput(enabled, jellyEnabled, onClick) {
            if (!enabled) return@pointerInput
            var scaleJob: Job? = null
            var glowJob: Job? = null
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val downAtMs = SystemClock.uptimeMillis()
                touchOrigin = down.position
                glowJob?.cancel()
                glowJob = scope.launch {
                    glowAlpha.animateTo(1f, spring(dampingRatio = 1f, stiffness = 1800f))
                }
                if (jellyEnabled) {
                    val target = targetPressScale(measuredSize)
                    scaleJob?.cancel()
                    scaleJob = scope.launch {
                        scale.animateTo(target, spring(dampingRatio = 0.72f, stiffness = 2200f))
                    }
                }
                val up = waitForUpOrCancellation()
                val elapsed = SystemClock.uptimeMillis() - downAtMs
                val waitMs = (MIN_SQUASH_HOLD_MS - elapsed).coerceAtLeast(0L)
                glowJob?.cancel()
                glowJob = scope.launch {
                    if (waitMs > 0L) delay(waitMs)
                    glowAlpha.animateTo(0f, spring(dampingRatio = 1f, stiffness = 360f))
                }
                if (jellyEnabled) {
                    val target = targetPressScale(measuredSize)
                    scaleJob?.cancel()
                    scaleJob = scope.launch {
                        if (waitMs > 0L) {
                            scale.animateTo(target, spring(dampingRatio = 0.72f, stiffness = 2400f))
                            delay(waitMs)
                        }
                        scale.animateTo(1f, spring(dampingRatio = 0.46f, stiffness = 460f))
                    }
                }
                if (up != null) {
                    up.consume()
                    onClick()
                }
            }
        }
}
