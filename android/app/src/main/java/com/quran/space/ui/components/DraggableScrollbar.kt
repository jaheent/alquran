package com.quran.space.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Compact draggable vertical scrollbar for LazyColumn.
 * Hides automatically when all items fit inside the viewport.
 */
@Composable
fun DraggableScrollbar(
    listState: LazyListState,
    thumbColor: Color,
    activeThumbColor: Color = thumbColor,
    trackColor: Color = Color.Transparent,
    modifier: Modifier = Modifier,
) {
    val canScroll = listState.canScrollForward || listState.canScrollBackward
    if (!canScroll) return

    val scope = rememberCoroutineScope()
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val thumbWidth by animateDpAsState(
        targetValue = if (isDragging) 6.dp else 3.5.dp,
        animationSpec = tween(140),
        label = "sb_w",
    )
    val thumbAlpha by animateFloatAsState(
        targetValue = if (isDragging) 0.96f else if (listState.isScrollInProgress) 0.80f else 0.36f,
        animationSpec = tween(if (isDragging || listState.isScrollInProgress) 120 else 280),
        label = "sb_a",
    )

    fun jumpToFraction(rawFraction: Float) {
        val f = rawFraction.coerceIn(0f, 1f)
        dragFraction = f
        val layoutInfo = listState.layoutInfo
        val total = layoutInfo.totalItemsCount
        val visible = layoutInfo.visibleItemsInfo.size
        if (total <= 1) return
        val maxIndex = (total - visible).coerceAtLeast(1)
        val targetIndex = (f * maxIndex).roundToInt().coerceIn(0, total - 1)
        scope.launch {
            listState.scrollToItem(targetIndex)
        }
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(24.dp)
            .pointerInput(listState) {
                detectTapGestures { offset ->
                    if (size.height > 0) jumpToFraction(offset.y / size.height.toFloat())
                }
            }
            .pointerInput(listState) {
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        if (size.height > 0) jumpToFraction(offset.y / size.height.toFloat())
                    },
                    onDragEnd = { isDragging = false },
                    onDragCancel = { isDragging = false },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        if (size.height > 0) jumpToFraction(change.position.y / size.height.toFloat())
                    },
                )
            },
        contentAlignment = Alignment.CenterEnd,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            val visibleItems = info.visibleItemsInfo
            if (total <= 0 || visibleItems.isEmpty()) return@Canvas

            val trackH = size.height
            val trackW = thumbWidth.toPx()
            val xLeft = size.width - trackW - 2.dp.toPx()
            val corner = CornerRadius(trackW / 2f, trackW / 2f)

            if (trackColor != Color.Transparent) {
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(xLeft, 0f),
                    size = Size(trackW, trackH),
                    cornerRadius = corner,
                )
            }

            val visibleCount = visibleItems.size.toFloat()
            val thumbH = ((visibleCount / total.toFloat()) * trackH).coerceIn(36.dp.toPx(), trackH * 0.45f)
            val scrollableRange = (trackH - thumbH).coerceAtLeast(1f)

            val firstIdx = listState.firstVisibleItemIndex.toFloat()
            val firstSize = visibleItems.firstOrNull()?.size?.coerceAtLeast(1)?.toFloat() ?: 1f
            val subOffset = (listState.firstVisibleItemScrollOffset / firstSize).coerceIn(0f, 1f)
            val maxIndex = (total - visibleCount).coerceAtLeast(1f)
            val scrollFraction = if (isDragging) dragFraction else ((firstIdx + subOffset) / maxIndex).coerceIn(0f, 1f)

            val topY = scrollFraction * scrollableRange
            drawRoundRect(
                color = (if (isDragging) activeThumbColor else thumbColor).copy(alpha = thumbAlpha),
                topLeft = Offset(xLeft, topY),
                size = Size(trackW, thumbH),
                cornerRadius = corner,
            )
        }
    }
}
