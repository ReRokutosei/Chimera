package com.t8rin.embeddedpicker.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.t8rin.embeddedpicker.domain.model.Media
import com.t8rin.embeddedpicker.domain.model.MediaGroup
import com.t8rin.embeddedpicker.domain.model.MediaGroupKey
import com.t8rin.embeddedpicker.icons.BrokenImageAlt
import com.t8rin.embeddedpicker.utils.DateUtils
import com.t8rin.embeddedpicker.utils.MediaThumbnailConfig
import java.util.Locale
import kotlin.math.floor

private val GridItemSpacing = 1.dp
private val AdaptiveMinCellSize = 100.dp
private val CompactCellThreshold = 48.dp

@Composable
internal fun MediaPickerGridWithSections(
    groups: List<MediaGroup>,
    selectedMedia: List<Media>,
    allowMultiple: Boolean,
    columnCount: Int,
    bottomContentPadding: Dp,
    onMediaClick: (Media) -> Unit,
    onMediaLongClick: (Media) -> Unit,
    onToggleGroup: (List<Media>) -> Unit,
    modifier: Modifier = Modifier,
    gridState: LazyGridState = rememberLazyGridState(),
    gridGestureModifier: Modifier = Modifier,
    onResolvedColumnCount: (Int) -> Unit = {}
) {
    val selectionIndexMap = remember(selectedMedia) {
        buildMap(selectedMedia.size) {
            selectedMedia.forEachIndexed { index, media ->
                put(media.id, index)
            }
        }
    }
    val selectedCount = selectedMedia.size
    val showNumber = allowMultiple && selectedCount > 1

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val resolvedColumns = remember(maxWidth, columnCount) {
            val cols = if (columnCount <= 0) {
                floor((maxWidth + GridItemSpacing) / (AdaptiveMinCellSize + GridItemSpacing))
                    .toInt()
                    .coerceIn(2, 6)
            } else {
                columnCount.coerceIn(1, 6)
            }
            cols
        }
        onResolvedColumnCount(resolvedColumns)

        val cellSize = remember(maxWidth, resolvedColumns) {
            val totalSpacing = GridItemSpacing * (resolvedColumns - 1)
            ((maxWidth - totalSpacing) / resolvedColumns).coerceAtLeast(1.dp)
        }
        val thumbnailSizePx = remember(cellSize, density) {
            val rawPx = with(density) { (cellSize * 1.3f).roundToPx() }
            MediaThumbnailConfig.quantizeSizePx(rawPx)
        }
        val headerScale = remember(cellSize) {
            0.78f + 0.22f * (cellSize / AdaptiveMinCellSize).coerceIn(0f, 1f)
        }

        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(resolvedColumns),
            horizontalArrangement = Arrangement.spacedBy(GridItemSpacing),
            verticalArrangement = Arrangement.spacedBy(GridItemSpacing),
            contentPadding = PaddingValues(bottom = bottomContentPadding),
            modifier = Modifier
                .fillMaxSize()
                .then(gridGestureModifier)
        ) {
            groups.forEach { group ->
                val showHeader = group.key != MediaGroupKey.All
                if (showHeader) {
                    val keyId = DateUtils.groupKeyId(group.key)
                    item(
                        key = "header_$keyId",
                        span = { GridItemSpan(maxLineSpan) },
                        contentType = "header"
                    ) {
                        val dateLabel = DateUtils.formatGroupKey(group.key)
                        val allSelected = remember(group.items, selectionIndexMap) {
                            group.items.isNotEmpty() && group.items.all { it.id in selectionIndexMap }
                        }
                        MediaStickyHeader(
                            date = dateLabel,
                            isChecked = allSelected,
                            showCheckbox = allowMultiple,
                            onToggleGroup = if (allowMultiple) {
                                { onToggleGroup(group.items) }
                            } else {
                                null
                            },
                            scale = headerScale
                        )
                    }
                }

                items(
                    items = group.items,
                    key = { it.id },
                    contentType = { "media" }
                ) { media ->
                    val index = selectionIndexMap[media.id] ?: -1
                    val isSelected = index >= 0
                    MediaGridItem(
                        media = media,
                        cellSize = cellSize,
                        thumbnailSizePx = thumbnailSizePx,
                        isSelected = isSelected,
                        selectionIndex = if (showNumber) index else -1,
                        onClick = { onMediaClick(media) },
                        onLongClick = { onMediaLongClick(media) },
                        modifier = Modifier.animateItem(
                            placementSpec = tween(180)
                        )
                    )
                }
            }
        }
    }
}

@Composable
internal fun MediaGridItem(
    media: Media,
    cellSize: Dp,
    thumbnailSizePx: Int,
    isSelected: Boolean,
    selectionIndex: Int,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val compact = cellSize < CompactCellThreshold

    var isImageError by remember(media.uri) { mutableStateOf(false) }

    val maxInset = minOf(10.dp, cellSize / 8f)
    val inset by animateDpAsState(
        targetValue = if (isSelected) maxInset else 0.dp,
        animationSpec = tween(160),
        label = "MediaInset"
    )
    val cornerRadius by animateDpAsState(
        targetValue = if (isSelected) 14.dp else 4.dp,
        animationSpec = tween(160),
        label = "MediaCorner"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isSelected) 2.dp else 0.dp,
        animationSpec = tween(160),
        label = "MediaBorder"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isImageError) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.primaryContainer
        },
        animationSpec = tween(160),
        label = "MediaBorderColor"
    )
    val badgeScaleFactor by animateFloatAsState(
        targetValue = if (isSelected) 0.55f else 1f,
        animationSpec = tween(160),
        label = "MediaBadgeScale"
    )

    val cellBadgeScale = (cellSize / 72.dp).coerceIn(0f, 1f)
    val iconScale = (cellSize / 64.dp).coerceIn(0f, 1f)
    val textShadow = remember { badgeTextShadow() }

    val request = remember(media.uri, media.dateModified, thumbnailSizePx) {
        ImageRequest.Builder(context)
            .data(media.uri)
            .size(thumbnailSizePx)
            .precision(Precision.INEXACT)
            .memoryCacheKey("${media.uri}_${media.dateModified}_$thumbnailSizePx")
            .dispatcher(MediaThumbnailConfig.dispatcher)
            .allowHardware(false)
            .crossfade(false)
            .build()
    }

    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .combinedClickable(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            )
    ) {
        AsyncImage(
            model = request,
            contentDescription = media.displayName,
            contentScale = ContentScale.Crop,
            onSuccess = { isImageError = false },
            onError = { isImageError = true },
            modifier = Modifier
                .fillMaxSize()
                .padding(inset)
                .clip(shape)
                .then(
                    if (borderWidth > 0.dp) {
                        Modifier.border(borderWidth, borderColor, shape)
                    } else {
                        Modifier
                    }
                )
        )

        if (isImageError) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(inset)
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = BrokenImageAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size((28.dp * iconScale).coerceAtLeast(16.dp))
                )
            }
        }

        // Top-left selection indicator (circle / checkmark for single / numbered badge for >1)
        MediaCheckBox(
            isChecked = isSelected,
            selectionIndex = selectionIndex,
            isError = isImageError,
            size = (24.dp * iconScale).coerceIn(16.dp, 24.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding((4.dp * iconScale).coerceAtLeast(2.dp))
        )

        if (!compact && cellBadgeScale > 0.2f) {
            val ext = remember(media.displayName, media.mimeType) {
                media.fileExtension.uppercase(Locale.ROOT)
            }
            if (ext.isNotEmpty()) {
                Text(
                    text = ext,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        shadow = textShadow
                    ),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(
                            top = 4.dp + inset * 0.4f,
                            end = 5.dp + inset * 0.4f
                        )
                        .graphicsLayer {
                            val s = cellBadgeScale * badgeScaleFactor
                            scaleX = s
                            scaleY = s
                            transformOrigin = TransformOrigin(1f, 0f)
                        }
                )
            }

            if (media.size > 0L) {
                val sizeLabel = remember(media.size) { media.humanFileSize }
                Text(
                    text = sizeLabel,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        shadow = textShadow
                    ),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(
                            bottom = 4.dp + inset * 0.4f,
                            start = 5.dp + inset * 0.4f
                        )
                        .graphicsLayer {
                            val s = cellBadgeScale * badgeScaleFactor
                            scaleX = s
                            scaleY = s
                            transformOrigin = TransformOrigin(0f, 1f)
                        }
                )
            }
        }
    }
}
