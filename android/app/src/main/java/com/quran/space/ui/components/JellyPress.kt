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
import androidx.compose.runtime.rememberUpdatedState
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

private fun targetSquash(size: IntSize): Pair<Float, Float> =
    if (size.height > 0 && size.width > size.height * 1.8f) 1.042f to 0.905f else 1.075f to 0.89f

/**
 * Tactile Liquid Glass volume-conserving squash feedback:
 * pressing down widens `scaleX` and shortens `scaleY`, then rebounds with a
 * crisp rubbery spring (`dampingRatio = 0.44f, stiffness = 420f`) even on quick taps.
 */
fun Modifier.jellyPressScale(pressed: Boolean): Modifier = composed {
    val enabled = LocalJellyPressEnabled.current
    val sx = remember { Animatable(1f) }
    val sy = remember { Animatable(1f) }
    var measuredSize by remember { mutableStateOf(IntSize.Zero) }
    var downAtMs by remember { mutableLongStateOf(0L) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(pressed, enabled) {
        if (!enabled) {
            sx.snapTo(1f)
            sy.snapTo(1f)
            return@LaunchedEffect
        }
        val (tx, ty) = targetSquash(measuredSize)
        if (pressed) {
            downAtMs = SystemClock.uptimeMillis()
            val pressSpec = spring<Float>(dampingRatio = 0.72f, stiffness = 2200f)
            scope.launch { sx.animateTo(tx, pressSpec) }
            scope.launch { sy.animateTo(ty, pressSpec) }
        } else {
            val elapsed = SystemClock.uptimeMillis() - downAtMs
            val waitMs = (MIN_SQUASH_HOLD_MS - elapsed).coerceAtLeast(0L)
            if (waitMs > 0L) {
                val holdSpec = spring<Float>(dampingRatio = 0.72f, stiffness = 2400f)
                scope.launch { sx.animateTo(tx, holdSpec) }
                scope.launch { sy.animateTo(ty, holdSpec) }
                delay(waitMs)
            }
            val reboundSpec = spring<Float>(dampingRatio = 0.44f, stiffness = 420f)
            scope.launch { sx.animateTo(1f, reboundSpec) }
            scope.launch { sy.animateTo(1f, reboundSpec) }
        }
    }

    this
        .onSizeChanged { measuredSize = it }
        .graphicsLayer {
            scaleX = sx.value
            scaleY = sy.value
        }
}

/**
 * Full-surface clickable with Apple-style volume-conserving squash & rubbery rebound.
 * Guaranteed visible even on quick taps (`MIN_SQUASH_HOLD_MS`). No radial rim glow.
 */
fun Modifier.jellyClickable(
    enabled: Boolean = true,
    scaleOnPress: Boolean = true,
    clipShape: Shape? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val jellyEnabled = LocalJellyPressEnabled.current && scaleOnPress
    val sx = remember { Animatable(1f) }
    val sy = remember { Animatable(1f) }
    var measuredSize by remember { mutableStateOf(IntSize.Zero) }
    val scope = rememberCoroutineScope()
    val currentOnClick by rememberUpdatedState(onClick)

    this
        .onSizeChanged { measuredSize = it }
        .graphicsLayer {
            if (jellyEnabled && enabled) {
                scaleX = sx.value
                scaleY = sy.value
            }
        }
        .then(if (clipShape != null) Modifier.clip(clipShape) else Modifier)
        .pointerInput(enabled, jellyEnabled) {
            if (!enabled) return@pointerInput
            var scaleJob: Job? = null
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                val downAtMs = SystemClock.uptimeMillis()
                if (jellyEnabled) {
                    val (tx, ty) = targetSquash(measuredSize)
                    scaleJob?.cancel()
                    scaleJob = scope.launch {
                        val pressSpec = spring<Float>(dampingRatio = 0.72f, stiffness = 2200f)
                        launch { sx.animateTo(tx, pressSpec) }
                        launch { sy.animateTo(ty, pressSpec) }
                    }
                }
                val up = waitForUpOrCancellation()
                val elapsed = SystemClock.uptimeMillis() - downAtMs
                val waitMs = (MIN_SQUASH_HOLD_MS - elapsed).coerceAtLeast(0L)
                if (jellyEnabled) {
                    val (tx, ty) = targetSquash(measuredSize)
                    scaleJob?.cancel()
                    scaleJob = scope.launch {
                        if (waitMs > 0L) {
                            val holdSpec = spring<Float>(dampingRatio = 0.72f, stiffness = 2400f)
                            launch { sx.animateTo(tx, holdSpec) }
                            launch { sy.animateTo(ty, holdSpec) }
                            delay(waitMs)
                        }
                        val reboundSpec = spring<Float>(dampingRatio = 0.44f, stiffness = 420f)
                        launch { sx.animateTo(1f, reboundSpec) }
                        launch { sy.animateTo(1f, reboundSpec) }
                    }
                }
                if (up != null) {
                    up.consume()
                    currentOnClick()
                }
            }
        }
}
