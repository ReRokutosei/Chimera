/*
 * Based on ImageToolbox, an image editor for android
 * Original work Copyright (c) 2026 T8RIN (Malik Mukhametzyanov)
 * Modified work Copyright (c) 2026 ReRokutosei
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * You should have received a copy of the Apache License
 * along with this program. If not, see <http://www.apache.org/licenses/LICENSE-2.0>.
 *
 * This file contains modifications from the original source code.
 * Original source: https://github.com/T8RIN/ImageToolbox
 */

package com.t8rin.imagereordercarousel

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.t8rin.imagereordercarousel.helper.Picture
import com.t8rin.imagereordercarousel.modifier.ShapeDefaults
import com.t8rin.imagereordercarousel.modifier.animateShape
import com.t8rin.imagereordercarousel.modifier.fadingEdges
import com.t8rin.imagereordercarousel.modifier.hapticsClickable
import com.t8rin.imagereordercarousel.modifier.longPress
import com.t8rin.imagereordercarousel.modifier.press
import com.t8rin.imagereordercarousel.widgets.EnhancedButton
import com.t8rin.imagereordercarousel.widgets.EnhancedIconButton
import com.t8rin.imagereordercarousel.widgets.ImagePager
import com.t8rin.imagereordercarousel.widgets.ReorderItemMoveMenu
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import sh.calvin.reorderable.ReorderableCollectionItemScope
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import java.util.concurrent.atomic.AtomicLong

private val reorderKeyCounter = AtomicLong(0L)
private val ItemSize = 120.dp

private data class ReorderableUri(
    val uri: Uri,
    val key: Long
)

private fun List<Uri>.withReorderKeys(
    previous: List<ReorderableUri> = emptyList()
): List<ReorderableUri> {
    val buckets = previous.groupByTo(mutableMapOf(), ReorderableUri::uri)
    return map { uri ->
        val reused = buckets[uri]?.removeFirstOrNull()
        reused ?: ReorderableUri(uri = uri, key = reorderKeyCounter.incrementAndGet())
    }
}

/**
 * A carousel component aligned with ImageToolbox's ImageReorderCarousel, keeping
 * Chimera's horizontal and vertical scroll direction support.
 */
@Composable
fun ImageReorderCarousel(
    images: List<Uri>?,
    onReorder: (List<Uri>) -> Unit,
    modifier: Modifier = Modifier,
    onNeedToAddImage: () -> Unit,
    onNeedToRemoveImageAt: (Int) -> Unit,
    onNavigate: ((Any) -> Unit)? = null,
    showAddButton: Boolean = true,
    showSortButton: Boolean = true,
    showRemoveButtons: Boolean = true,
    enableImagePreview: Boolean = true,
    minimumImageCount: Int = 0,
    scrollDirection: CarouselScrollDirection = CarouselScrollDirection.HORIZONTAL,
    verticalViewportHeight: Dp = 360.dp,
    onInteractionStateChanged: (Boolean) -> Unit = {},
    extraMenuContent: (@Composable ColumnScope.(dismiss: () -> Unit) -> Unit)? = null
) {
    var data by remember { mutableStateOf(images.orEmpty().withReorderKeys()) }
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val state = rememberReorderableLazyListState(
        lazyListState = listState,
        onMove = { from, to ->
            haptics.press()
            data = data.toMutableList().apply {
                add(to.index, removeAt(from.index))
            }
        }
    )

    LaunchedEffect(images) {
        val incoming = images.orEmpty()
        if (data.map(ReorderableUri::uri) != incoming) {
            val previousSize = data.size
            data = incoming.withReorderKeys(data)
            if (data.size > previousSize && data.isNotEmpty()) {
                listState.animateScrollToItem(data.lastIndex)
            }
        }
    }

    val isInteracting = state.isAnyItemDragging || listState.isScrollInProgress
    LaunchedEffect(isInteracting) {
        onInteractionStateChanged(isInteracting)
    }
    DisposableEffect(Unit) {
        onDispose {
            onInteractionStateChanged(false)
        }
    }

    var previewUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surface),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (showAddButton || showSortButton) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
            ) {
                if (showAddButton) {
                    EnhancedIconButton(
                        onClick = onNeedToAddImage,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(start = 8.dp, end = 8.dp)
                            .size(30.dp)
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_ms_add),
                            contentDescription = stringResource(R.string.add),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (showSortButton) {
                    SortButton(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(30.dp),
                        onSortTypeSelected = { sortType ->
                            scope.launch(Dispatchers.Default) {
                                val newValue = images.orEmpty().sortedByType(
                                    sortType = sortType,
                                    context = context
                                )
                                withContext(Dispatchers.Main.immediate) {
                                    data = newValue.withReorderKeys(data)
                                    onReorder(newValue)
                                }
                            }
                        }
                    )
                }
            }
        }

        val showButton = showRemoveButtons &&
            (images?.size ?: 0) > minimumImageCount &&
            !state.isAnyItemDragging

        val isVertical = scrollDirection == CarouselScrollDirection.VERTICAL
        val listModifier = Modifier
            .fadingEdges(state = listState, isVertical = isVertical)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .let { if (isVertical) it.height(verticalViewportHeight) else it }

        val renderItem: @Composable ReorderableCollectionItemScope.(Int, ReorderableUri, Boolean) -> Unit =
            { index, item, isDragging ->
                CarouselItemCard(
                    index = index,
                    uri = item.uri,
                    isDragging = isDragging,
                    showButton = showButton,
                    enableImagePreview = enableImagePreview,
                    canMoveToStart = index > 0,
                    canMoveToEnd = index < data.lastIndex,
                    onPreview = { previewUri = item.uri },
                    onDragStarted = { haptics.longPress() },
                    onDragStopped = { onReorder(data.map(ReorderableUri::uri)) },
                    onRemove = { onNeedToRemoveImageAt(index) },
                    onMoveToStart = {
                        data = data.toMutableList().apply { add(0, removeAt(index)) }
                        onReorder(data.map(ReorderableUri::uri))
                        scope.launch { listState.animateScrollToItem(0) }
                    },
                    onMoveToEnd = {
                        val targetIndex = data.lastIndex
                        data = data.toMutableList().apply { add(removeAt(index)) }
                        onReorder(data.map(ReorderableUri::uri))
                        scope.launch { listState.animateScrollToItem(targetIndex) }
                    },
                    extraMenuContent = extraMenuContent
                )
            }

        if (isVertical) {
            LazyColumn(
                state = listState,
                modifier = listModifier,
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                itemsIndexed(items = data, key = { _, item -> item.key }) { index, item ->
                    ReorderableItem(state = state, key = item.key) { isDragging ->
                        renderItem(index, item, isDragging)
                    }
                }
            }
        } else {
            LazyRow(
                state = listState,
                modifier = listModifier,
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(items = data, key = { _, item -> item.key }) { index, item ->
                    ReorderableItem(state = state, key = item.key) { isDragging ->
                        renderItem(index, item, isDragging)
                    }
                }
            }
        }
    }

    if (enableImagePreview) {
        ImagePager(
            visible = previewUri != null,
            selectedUri = previewUri,
            uris = images,
            onUriSelected = { previewUri = it },
            onShare = { /* Host provides sharing if desired */ },
            onDismiss = { previewUri = null }
        )
    }
}

@Composable
private fun ReorderableCollectionItemScope.CarouselItemCard(
    index: Int,
    uri: Uri,
    isDragging: Boolean,
    showButton: Boolean,
    enableImagePreview: Boolean,
    canMoveToStart: Boolean,
    canMoveToEnd: Boolean,
    onPreview: () -> Unit,
    onDragStarted: () -> Unit,
    onDragStopped: () -> Unit,
    onRemove: () -> Unit,
    onMoveToStart: () -> Unit,
    onMoveToEnd: () -> Unit,
    extraMenuContent: (@Composable ColumnScope.(dismiss: () -> Unit) -> Unit)? = null
) {
    val alpha by animateFloatAsState(
        targetValue = if (isDragging) 0.3f else 0.6f,
        label = "carousel_item_scrim_alpha"
    )
    val scale by animateFloatAsState(
        targetValue = if (isDragging) 1.05f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "carousel_item_scale"
    )
    val shape = animateShape(
        if (showButton) ShapeDefaults.top else ShapeDefaults.default
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(ItemSize)
                .scale(scale)
                .clip(shape)
                .background(Color.Transparent)
                .hapticsClickable(enabled = enableImagePreview, onClick = onPreview)
                .longPressDraggableHandle(
                    onDragStarted = { onDragStarted() },
                    onDragStopped = onDragStopped
                )
        ) {
            Picture(
                model = uri,
                modifier = Modifier.fillMaxSize(),
                shape = RectangleShape,
                contentScale = ContentScale.Fit
            )
            Box(
                modifier = Modifier
                    .size(ItemSize)
                    .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${index + 1}",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        AnimatedVisibility(
            visible = showButton,
            enter = expandVertically(tween(260)) + fadeIn(),
            exit = shrinkVertically(tween(260)) + fadeOut(),
            modifier = Modifier.width(ItemSize)
        ) {
            Row(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .width(ItemSize),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EnhancedButton(
                    contentPadding = PaddingValues(),
                    onClick = onRemove,
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    shape = ShapeDefaults.bottomStart,
                    modifier = Modifier
                        .height(30.dp)
                        .weight(1f)
                ) {
                    Text(
                        text = stringResource(id = R.string.remove),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                ReorderItemMoveMenu(
                    button = { onClick ->
                        EnhancedButton(
                            contentPadding = PaddingValues(),
                            onClick = onClick,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.9f),
                            shape = ShapeDefaults.bottomEnd,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = ImageVector.vectorResource(R.drawable.ic_ms_more_vert),
                                contentDescription = null,
                                modifier = Modifier
                                    .size(20.dp)
                                    .offset(x = (-0.5).dp, y = (-0.5).dp)
                            )
                        }
                    },
                    modifier = Modifier.size(30.dp),
                    canMoveToStart = canMoveToStart,
                    canMoveToEnd = canMoveToEnd,
                    onMoveToStart = onMoveToStart,
                    onMoveToEnd = onMoveToEnd,
                    extraMenuContent = extraMenuContent
                )
            }
        }
    }
}

enum class CarouselScrollDirection {
    HORIZONTAL,
    VERTICAL
}
