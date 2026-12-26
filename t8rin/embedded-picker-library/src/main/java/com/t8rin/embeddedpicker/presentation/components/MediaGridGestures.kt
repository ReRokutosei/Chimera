package com.t8rin.embeddedpicker.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.stopScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.t8rin.embeddedpicker.domain.model.Media
import com.t8rin.embeddedpicker.domain.model.MediaGroup
import com.t8rin.embeddedpicker.domain.model.MediaGroupKey
import com.t8rin.embeddedpicker.utils.DateUtils
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Pinch gesture modifier to step grid column count between 1 and 6.
 * Spread fingers apart -> fewer (larger) columns; pinch together -> more (smaller) columns.
 */
internal fun Modifier.pinchToZoomGrid(
    currentColumns: Int,
    onColumnCountChange: (Int) -> Unit
): Modifier = composed {
    val latestColumns by rememberUpdatedState(currentColumns)
    val latestOnChange by rememberUpdatedState(onColumnCountChange)
    val haptics = LocalHapticFeedback.current

    pointerInput(Unit) {
        awaitPointerEventScope {
            var accumulatedZoom = 1f
            while (true) {
                val event = awaitPointerEvent()
                if (event.changes.count { it.pressed } >= 2) {
                    val zoom = event.calculateZoom()
                    if (zoom != 1f) {
                        accumulatedZoom *= zoom
                        if (accumulatedZoom > 1.24f) {
                            val next = (latestColumns - 1).coerceAtLeast(1)
                            if (next != latestColumns) {
                                latestOnChange(next)
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            accumulatedZoom = 1f
                        } else if (accumulatedZoom < 0.80f) {
                            val next = (latestColumns + 1).coerceAtMost(6)
                            if (next != latestColumns) {
                                latestOnChange(next)
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            accumulatedZoom = 1f
                        }
                        event.changes.forEach { it.consume() }
                    }
                } else {
                    accumulatedZoom = 1f
                }
            }
        }
    }
}

@Composable
internal fun BoxScope.MediaGridFastScroller(
    state: LazyGridState,
    groups: List<MediaGroup>,
    bottomPadding: Dp
) {
    val density = LocalDensity.current
    val thumbHeight = 52.dp
    val thumbHeightPx = with(density) { thumbHeight.toPx() }
    val thumbTouchWidth = 24.dp

    var trackHeightPx by remember { mutableFloatStateOf(1f) }
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var targetItemIndex by remember { mutableIntStateOf(-1) }
    var isVisible by remember { mutableStateOf(false) }
    var labelHeightPx by remember { mutableIntStateOf(0) }

    val totalItems by remember(state) {
        derivedStateOf { state.layoutInfo.totalItemsCount }
    }
    val visibleItemsCount by remember(state) {
        derivedStateOf { state.layoutInfo.visibleItemsInfo.size }
    }
    val canScroll by remember(state) {
        derivedStateOf { state.canScrollForward || state.canScrollBackward }
    }
    val scrollFraction by remember(state) {
        derivedStateOf {
            val total = state.layoutInfo.totalItemsCount
            val visible = state.layoutInfo.visibleItemsInfo.size
            val maxIndex = (total - visible).coerceAtLeast(1)
            (state.firstVisibleItemIndex.toFloat() / maxIndex.toFloat()).coerceIn(0f, 1f)
        }
    }

    LaunchedEffect(state) {
        var lastRequestedIndex = -1
        snapshotFlow { targetItemIndex to isDragging }
            .collect { (index, dragging) ->
                if (index < 0 && dragging) {
                    state.stopScroll()
                } else if (index >= 0 && index != lastRequestedIndex) {
                    state.requestScrollToItem(index)
                    lastRequestedIndex = index
                }
                if (!dragging) lastRequestedIndex = -1
            }
    }

    LaunchedEffect(state.isScrollInProgress, isDragging) {
        if (state.isScrollInProgress || isDragging) {
            isVisible = true
        } else {
            delay(900L)
            isVisible = false
        }
    }

    val showThumb = canScroll && (isVisible || isDragging)
    val thumbAlpha by animateFloatAsState(
        targetValue = if (showThumb) 1f else 0f,
        animationSpec = tween(160),
        label = "FastScrollerAlpha"
    )

    val activeFraction = if (isDragging) dragFraction else scrollFraction
    val usableTrack = (trackHeightPx - thumbHeightPx).coerceAtLeast(0f)
    val thumbOffsetY = (activeFraction * usableTrack).roundToInt()

    val currentUsableTrack by rememberUpdatedState(usableTrack)
    val currentActiveFraction by rememberUpdatedState(activeFraction)
    val currentTotalItems by rememberUpdatedState(totalItems)
    val currentVisibleItems by rememberUpdatedState(visibleItemsCount)

    val dragModifier = Modifier.pointerInput(state) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = true)
            val gestureUsableTrack = currentUsableTrack
            if (gestureUsableTrack <= 0f) return@awaitEachGesture
            down.consume()

            val lastItemIndex = (currentTotalItems - 1).coerceAtLeast(0)
            val maxStartIndex = (currentTotalItems - currentVisibleItems).coerceAtLeast(0)
            val startFraction = currentActiveFraction.coerceIn(0f, 1f)
            var position = startFraction * gestureUsableTrack

            fun scrollToPosition() {
                val target = position.coerceIn(0f, gestureUsableTrack)
                val fraction = target / gestureUsableTrack
                dragFraction = fraction
                targetItemIndex = if (fraction >= 1f) {
                    lastItemIndex
                } else {
                    (fraction * maxStartIndex).roundToInt().coerceAtMost(lastItemIndex)
                }
            }

            try {
                targetItemIndex = -1
                dragFraction = startFraction
                isDragging = true
                drag(down.id) { change ->
                    position += change.positionChange().y
                    scrollToPosition()
                    change.consume()
                }
            } finally {
                isDragging = false
            }
        }
    }

    // Map flat lazy-grid item index -> MediaGroupKey for floating bubble
    val itemIndexToKey = remember(groups) {
        buildList<MediaGroupKey> {
            groups.forEach { group ->
                if (group.key != MediaGroupKey.All) {
                    add(group.key)
                }
                repeat(group.items.size) {
                    add(group.key)
                }
            }
        }
    }
    val activeKey by remember(itemIndexToKey, state, activeFraction, isDragging) {
        derivedStateOf {
            if (itemIndexToKey.isEmpty()) {
                null
            } else if (isDragging) {
                val idx = (activeFraction * itemIndexToKey.lastIndex).roundToInt()
                    .coerceIn(0, itemIndexToKey.lastIndex)
                itemIndexToKey[idx]
            } else {
                val idx = state.firstVisibleItemIndex.coerceIn(0, itemIndexToKey.lastIndex)
                itemIndexToKey[idx]
            }
        }
    }

    if (!canScroll && !isDragging) return

    // Floating bubble label while dragging
    AnimatedVisibility(
        visible = isDragging && activeKey != null && activeKey != MediaGroupKey.All,
        enter = fadeIn(tween(120)) + scaleIn(
            initialScale = 0.9f,
            transformOrigin = TransformOrigin(1f, 0.5f)
        ),
        exit = fadeOut(tween(120)) + scaleOut(
            targetScale = 0.9f,
            transformOrigin = TransformOrigin(1f, 0.5f)
        ),
        modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(end = 28.dp, top = 8.dp)
            .offset {
                val centerY = thumbOffsetY + thumbHeightPx / 2f
                IntOffset(0, (centerY - labelHeightPx / 2f).roundToInt().coerceAtLeast(0))
            }
            .onSizeChanged { labelHeightPx = it.height }
    ) {
        val label = activeKey?.let { DateUtils.formatGroupKey(it) }.orEmpty()
        if (label.isNotEmpty()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }

    // Track only measures height; drag handling attaches strictly to the visible thumb.
    Box(
        modifier = Modifier
            .align(AbsoluteAlignment.TopRight)
            .fillMaxHeight()
            .padding(top = 8.dp, bottom = bottomPadding)
            .width(thumbTouchWidth)
            .onSizeChanged { trackHeightPx = it.height.toFloat() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(thumbHeight)
                .offset { IntOffset(0, thumbOffsetY) }
                .then(if (showThumb) dragModifier else Modifier)
        ) {
            Box(
                modifier = Modifier
                    .align(AbsoluteAlignment.CenterRight)
                    .padding(end = 4.dp)
                    .width(if (isDragging) 6.dp else 4.dp)
                    .fillMaxHeight()
                    .graphicsLayer { this.alpha = thumbAlpha }
                    .clip(CircleShape)
                    .background(
                        MaterialTheme.colorScheme.primary.copy(alpha = if (isDragging) 0.95f else 0.72f)
                    )
            )
        }
    }
}

/**
 * Horizontal-initiated drag-to-select modifier so it coexists cleanly with:
 * - vertical grid scrolling
 * - tap to toggle single item
 * - long press to open fullscreen preview
 */
internal fun Modifier.dragSelectGrid(
    enabled: Boolean,
    gridState: LazyGridState,
    mediaById: Map<Long, Media>,
    selectedIds: Set<Long>,
    onToggleSelect: (Media) -> Unit
): Modifier = composed {
    if (!enabled) return@composed this

    val latestMediaById by rememberUpdatedState(mediaById)
    val latestSelectedIds by rememberUpdatedState(selectedIds)
    val latestOnToggle by rememberUpdatedState(onToggleSelect)
    val haptics = LocalHapticFeedback.current

    pointerInput(gridState) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val startChange = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ ->
                change.consume()
            } ?: return@awaitEachGesture

            val hitStart = findMediaIdAt(gridState, startChange.position)
            val startAlreadySelected = hitStart != null && hitStart in latestSelectedIds
            val targetSelectState = !startAlreadySelected
            val visited = HashSet<Long>()

            fun applyHit(mediaId: Long?) {
                if (mediaId == null || !visited.add(mediaId)) return
                val media = latestMediaById[mediaId] ?: return
                val isSelected = mediaId in latestSelectedIds
                if (isSelected != targetSelectState) {
                    latestOnToggle(media)
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            }

            applyHit(findMediaIdAt(gridState, down.position))
            applyHit(hitStart)

            var pointerId = startChange.id
            while (true) {
                val event = awaitPointerEvent()
                if (event.changes.count { it.pressed } >= 2) {
                    break
                }
                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                if (!change.pressed) break
                change.consume()
                applyHit(findMediaIdAt(gridState, change.position))
            }
        }
    }
}

private fun findMediaIdAt(
    gridState: LazyGridState,
    position: androidx.compose.ui.geometry.Offset
): Long? {
    val pxX = position.x.roundToInt()
    val pxY = position.y.roundToInt()
    val item = gridState.layoutInfo.visibleItemsInfo.firstOrNull { info ->
        info.key is Long &&
            pxX >= info.offset.x &&
            pxX <= info.offset.x + info.size.width &&
            pxY >= info.offset.y &&
            pxY <= info.offset.y + info.size.height
    }
    return item?.key as? Long
}

