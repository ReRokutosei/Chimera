package com.t8rin.embeddedpicker.presentation.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Deselect
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.ImageNotSupported
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.t8rin.embeddedpicker.R
import com.t8rin.embeddedpicker.domain.model.Media
import com.t8rin.embeddedpicker.domain.model.MediaDisplayOptions
import com.t8rin.embeddedpicker.domain.model.MediaGroup
import com.t8rin.embeddedpicker.domain.model.MediaGrouping
import com.t8rin.embeddedpicker.domain.model.MediaOrder
import com.t8rin.embeddedpicker.domain.model.MediaState

@Composable
internal fun MediaPickerGridWithOverlays(
    mediaState: MediaState,
    groupedMedia: List<MediaGroup>,
    selectedMedia: List<Media>,
    isSearching: Boolean,
    searchKeyword: String,
    displayOptions: MediaDisplayOptions,
    columnCount: Int,
    allowMultiple: Boolean,
    onMediaClick: (Media) -> Unit,
    onToggleGroup: (List<Media>) -> Unit,
    onClearSelection: () -> Unit,
    onMediaSelected: (List<Media>) -> Unit,
    onSearchingChange: (Boolean) -> Unit,
    onSearchKeywordChange: (String) -> Unit,
    onOrderChange: (MediaOrder) -> Unit,
    onGroupingChange: (MediaGrouping) -> Unit,
    onColumnCountChange: (Int) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gridState = rememberLazyGridState()
    val haptics = LocalHapticFeedback.current
    var showFilterSheet by remember { mutableStateOf(false) }
    var previewMedia by remember { mutableStateOf<Media?>(null) }
    var resolvedColumns by remember { mutableIntStateOf(3) }

    val flatMedia = remember(groupedMedia) {
        groupedMedia.flatMap { it.items }
    }
    val mediaById = remember(flatMedia) {
        flatMedia.associateBy { it.id }
    }
    val selectedIds = remember(selectedMedia) {
        selectedMedia.asSequence().map { it.id }.toHashSet()
    }

    val isEmptySearch = searchKeyword.isNotBlank() && groupedMedia.isEmpty() && !mediaState.isLoading
    val isEmptyMedia = searchKeyword.isBlank() &&
        mediaState.media.isEmpty() &&
        !mediaState.isLoading &&
        !mediaState.isRefreshing

    Box(modifier = modifier.fillMaxSize()) {
        if (groupedMedia.isNotEmpty()) {
            MediaPickerGridWithSections(
                groups = groupedMedia,
                selectedMedia = selectedMedia,
                allowMultiple = allowMultiple,
                columnCount = columnCount,
                bottomContentPadding = 112.dp,
                onMediaClick = onMediaClick,
                onMediaLongClick = { media -> previewMedia = media },
                onToggleGroup = onToggleGroup,
                gridState = gridState,
                gridGestureModifier = Modifier
                    .pinchToZoomGrid(
                        currentColumns = resolvedColumns,
                        onColumnCountChange = onColumnCountChange
                    )
                    .dragSelectGrid(
                        enabled = allowMultiple,
                        gridState = gridState,
                        mediaById = mediaById,
                        selectedIds = selectedIds,
                        onToggleSelect = onMediaClick
                    ),
                onResolvedColumnCount = { resolvedColumns = it }
            )

            // Fast scroller with floating date bubble on the right edge
            MediaGridFastScroller(
                state = gridState,
                groups = groupedMedia,
                bottomPadding = 96.dp
            )
        }

        // Empty or Error state (when not searching)
        if (isEmptyMedia) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ImageNotSupported,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = mediaState.error.ifBlank { stringResource(R.string.empty_media) },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onRetry) {
                    Text(stringResource(R.string.retry))
                }
            }
        }

        // Search no results state
        AnimatedVisibility(
            visible = isEmptySearch,
            enter = scaleIn(initialScale = 0.92f, animationSpec = tween(220)) + fadeIn(tween(220)),
            exit = scaleOut(targetScale = 0.92f, animationSpec = tween(180)) + fadeOut(tween(180)),
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SearchOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    modifier = Modifier.size(72.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.nothing_found_by_search),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Bottom-right Clear (small 40dp) + Confirm Pick FAB with uncapped animated count badge
        val isConfirmVisible = (!allowMultiple || selectedMedia.isNotEmpty()) && !isSearching
        AnimatedVisibility(
            visible = isConfirmVisible,
            enter = slideInVertically(initialOffsetY = { it / 2 }, animationSpec = tween(240)) + fadeIn(tween(220)),
            exit = slideOutVertically(targetOffsetY = { it / 2 }, animationSpec = tween(200)) + fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = 16.dp)
        ) {
            val enabled = selectedMedia.isNotEmpty()
            val containerColor by animateColorAsState(
                targetValue = if (enabled) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                animationSpec = tween(200),
                label = "ConfirmFabBg"
            )
            val contentColor by animateColorAsState(
                targetValue = if (enabled) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = tween(200),
                label = "ConfirmFabFg"
            )

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnimatedVisibility(
                    visible = selectedMedia.isNotEmpty(),
                    enter = scaleIn(initialScale = 0.8f, animationSpec = tween(180)) + fadeIn(tween(180)),
                    exit = scaleOut(targetScale = 0.8f, animationSpec = tween(150)) + fadeOut(tween(150))
                ) {
                    SmallFloatingActionButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onClearSelection()
                        },
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Deselect,
                            contentDescription = stringResource(R.string.clear_selection),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Box {
                    FloatingActionButton(
                        onClick = {
                            if (enabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onMediaSelected(selectedMedia)
                            }
                        },
                        containerColor = containerColor,
                        contentColor = contentColor,
                        shape = RoundedCornerShape(16.dp),
                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 18.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Verified,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.pick_confirm),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }

                    if (selectedMedia.isNotEmpty() && allowMultiple) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 0.dp)
                                .defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedContent(
                                targetState = selectedMedia.size,
                                transitionSpec = {
                                    (fadeIn(tween(120)) + scaleIn(initialScale = 0.8f)) togetherWith
                                        (fadeOut(tween(100)) + scaleOut(targetScale = 0.8f))
                                },
                                label = "ConfirmCountBadge"
                            ) { count ->
                                Text(
                                    text = count.toString(),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 1,
                                    style = TextStyle(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = TextUnit.Unspecified,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom-left Search & Filter pill (expands into RoundedTextField when searching)
        AnimatedContent(
            targetState = isSearching,
            transitionSpec = {
                fadeIn(tween(220)) togetherWith fadeOut(tween(180))
            },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            label = "SearchFilterControls"
        ) { searching ->
            if (searching) {
                RoundedTextField(
                    maxLines = 1,
                    hint = { Text(stringResource(id = R.string.search_here)) },
                    keyboardOptions = KeyboardOptions.Default.copy(
                        imeAction = ImeAction.Search
                    ),
                    value = searchKeyword,
                    onValueChange = onSearchKeywordChange,
                    startIcon = {
                        IconButton(
                            onClick = {
                                onSearchingChange(false)
                            },
                            modifier = Modifier
                                .padding(start = 4.dp)
                                .size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.close),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    endIcon = {
                        AnimatedVisibility(
                            visible = searchKeyword.isNotEmpty(),
                            enter = fadeIn() + scaleIn(initialScale = 0.8f, animationSpec = tween(180)),
                            exit = fadeOut() + scaleOut(targetScale = 0.8f, animationSpec = tween(150))
                        ) {
                            IconButton(
                                onClick = { onSearchKeywordChange("") },
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.clear_selection),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSearchingChange(true)
                        },
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        shape = RoundedCornerShape(
                            topStart = 24.dp,
                            bottomStart = 24.dp,
                            topEnd = 8.dp,
                            bottomEnd = 8.dp
                        ),
                        shadowElevation = 2.dp
                    ) {
                        Box(
                            modifier = Modifier.size(width = 44.dp, height = 46.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = stringResource(R.string.search_here),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showFilterSheet = true
                        },
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        shape = RoundedCornerShape(
                            topStart = 8.dp,
                            bottomStart = 8.dp,
                            topEnd = 24.dp,
                            bottomEnd = 24.dp
                        ),
                        shadowElevation = 2.dp
                    ) {
                        Box(
                            modifier = Modifier.size(width = 44.dp, height = 46.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FilterList,
                                contentDescription = stringResource(R.string.sort_and_group),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Back button priority: preview -> search -> selection -> dismiss
        BackHandler(enabled = !previewMedia.isNull() || isSearching || selectedMedia.isNotEmpty()) {
            when {
                previewMedia != null -> previewMedia = null
                isSearching -> onSearchingChange(false)
                selectedMedia.isNotEmpty() -> onClearSelection()
            }
        }
    }

    if (showFilterSheet) {
        MediaSortAndGroupSheet(
            displayOptions = displayOptions,
            onOrderChange = onOrderChange,
            onGroupingChange = onGroupingChange,
            onDismiss = { showFilterSheet = false }
        )
    }

    val currentPreview = previewMedia
    if (currentPreview != null && flatMedia.isNotEmpty()) {
        val initialIndex = remember(currentPreview, flatMedia) {
            flatMedia.indexOfFirst { it.id == currentPreview.id }.coerceAtLeast(0)
        }
        MediaImagePagerOverlay(
            mediaList = flatMedia,
            initialIndex = initialIndex,
            selectedMedia = selectedMedia,
            allowMultiple = allowMultiple,
            onToggleSelect = onMediaClick,
            onDismiss = { previewMedia = null }
        )
    }
}

private fun Media?.isNull(): Boolean = this == null
