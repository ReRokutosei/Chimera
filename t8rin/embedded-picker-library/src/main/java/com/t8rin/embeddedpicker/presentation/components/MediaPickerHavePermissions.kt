package com.t8rin.embeddedpicker.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.t8rin.embeddedpicker.R
import com.t8rin.embeddedpicker.domain.model.Album
import com.t8rin.embeddedpicker.domain.model.AlbumsState
import com.t8rin.embeddedpicker.domain.model.Media
import com.t8rin.embeddedpicker.domain.model.MediaDisplayOptions
import com.t8rin.embeddedpicker.domain.model.MediaGroup
import com.t8rin.embeddedpicker.domain.model.MediaGrouping
import com.t8rin.embeddedpicker.domain.model.MediaOrder
import com.t8rin.embeddedpicker.domain.model.MediaState
import com.t8rin.embeddedpicker.permissions.MediaAccessLevel
import com.t8rin.embeddedpicker.utils.MediaThumbnailConfig

@Composable
internal fun MediaPickerHavePermissions(
    albumsState: AlbumsState,
    mediaState: MediaState,
    groupedMedia: List<MediaGroup>,
    selectedAlbumId: Long,
    searchKeyword: String,
    displayOptions: MediaDisplayOptions,
    columnCount: Int,
    allowMultiple: Boolean,
    accessLevel: MediaAccessLevel,
    onRequestMoreAccess: () -> Unit,
    onAlbumSelected: (Long) -> Unit,
    onMediaClick: (Media) -> Unit,
    onToggleGroup: (List<Media>) -> Unit,
    onClearSelection: () -> Unit,
    onMediaSelected: (List<Media>) -> Unit,
    onSearchKeywordChange: (String) -> Unit,
    onOrderChange: (MediaOrder) -> Unit,
    onGroupingChange: (MediaGrouping) -> Unit,
    onColumnCountChange: (Int) -> Unit,
    onRetry: () -> Unit
) {
    var isSearching by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        AnimatedVisibility(
            visible = albumsState.albums.size > 1,
            enter = expandVertically(
                expandFrom = Alignment.Top,
                animationSpec = tween(durationMillis = 250)
            ) + fadeIn(tween(200)),
            exit = shrinkVertically(
                shrinkTowards = Alignment.Top,
                animationSpec = tween(durationMillis = 220)
            ) + fadeOut(tween(180))
        ) {
            AlbumSelectorRow(
                albums = albumsState.albums,
                selectedAlbumId = selectedAlbumId,
                onAlbumSelected = onAlbumSelected
            )
        }

        // Android 14+ partial access banner
        AnimatedVisibility(
            visible = accessLevel == MediaAccessLevel.PARTIAL,
            enter = expandVertically(tween(200)) + fadeIn(tween(200)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(160))
        ) {
            PartialAccessBanner(onAddMore = onRequestMoreAccess)
        }

        // Wavy linear progress indicator below album chips while refreshing
        AnimatedVisibility(
            visible = mediaState.isRefreshing,
            enter = expandVertically(tween(180)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(180))
        ) {
            LinearWavyProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }

        if (mediaState.isLoading && mediaState.media.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            MediaPickerGridWithOverlays(
                mediaState = mediaState,
                groupedMedia = groupedMedia,
                selectedMedia = mediaState.selectedMedia,
                isSearching = isSearching,
                searchKeyword = searchKeyword,
                displayOptions = displayOptions,
                columnCount = columnCount,
                allowMultiple = allowMultiple,
                onMediaClick = onMediaClick,
                onToggleGroup = onToggleGroup,
                onClearSelection = onClearSelection,
                onMediaSelected = onMediaSelected,
                onSearchingChange = { active ->
                    isSearching = active
                    if (!active) onSearchKeywordChange("")
                },
                onSearchKeywordChange = onSearchKeywordChange,
                onOrderChange = onOrderChange,
                onGroupingChange = onGroupingChange,
                onColumnCountChange = onColumnCountChange,
                onRetry = onRetry,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }
}

@Composable
private fun PartialAccessBanner(
    onAddMore: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddPhotoAlternate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.partial_access_banner),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(onClick = onAddMore) {
                Text(
                    text = stringResource(R.string.partial_access_add_more),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun AlbumSelectorRow(
    albums: List<Album>,
    selectedAlbumId: Long,
    onAlbumSelected: (Long) -> Unit
) {
    var showAlbumThumbnail by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val displayAlbums = remember(albums) {
        if (albums.any { it.id == Album.ALL_ID }) {
            albums
        } else {
            listOf(
                Album(
                    id = Album.ALL_ID,
                    label = "",
                    uri = "",
                    pathToThumbnail = "",
                    relativePath = "",
                    timestamp = 0L,
                    count = 0L
                )
            ) + albums
        }
    }

    val rotation by animateFloatAsState(
        targetValue = if (showAlbumThumbnail) 180f else 0f,
        animationSpec = tween(durationMillis = 260),
        label = "AlbumExpandRotation"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LazyRow(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.horizontalGradient(
                            0f to Color.Transparent,
                            0.04f to Color.Black,
                            0.94f to Color.Black,
                            1f to Color.Transparent
                        ),
                        blendMode = BlendMode.DstIn
                    )
                },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(displayAlbums, key = { it.id }) { album ->
                AlbumChip(
                    album = album,
                    isSelected = album.id == selectedAlbumId,
                    showThumbnail = showAlbumThumbnail,
                    onClick = {
                        val next = if (album.id == selectedAlbumId && album.id != Album.ALL_ID) {
                            Album.ALL_ID
                        } else {
                            album.id
                        }
                        onAlbumSelected(next)
                    }
                )
            }
        }

        IconButton(
            onClick = { showAlbumThumbnail = !showAlbumThumbnail },
            modifier = Modifier.padding(end = 4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = stringResource(
                    if (showAlbumThumbnail) R.string.collapse_albums else R.string.expand_albums
                ),
                modifier = Modifier.rotate(rotation)
            )
        }
    }
}

@Composable
private fun AlbumChip(
    album: Album,
    isSelected: Boolean,
    showThumbnail: Boolean,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    var titleWidthPx by remember { mutableIntStateOf(0) }

    val containerColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = tween(180),
        label = "AlbumChipBg"
    )
    val labelColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = tween(180),
        label = "AlbumChipFg"
    )
    val verticalPadding by animateDpAsState(
        targetValue = if (showThumbnail) 10.dp else 7.dp,
        animationSpec = tween(220),
        label = "AlbumChipVPadding"
    )

    val isAllAlbum = album.id == Album.ALL_ID
    val title = if (isAllAlbum) stringResource(R.string.all) else album.label
    val thumbWidth = with(density) { titleWidthPx.toDp() }.coerceAtLeast(100.dp)
    val thumbSizePx = remember(thumbWidth, density) {
        MediaThumbnailConfig.quantizeSizePx(with(density) { thumbWidth.roundToPx() })
    }

    val shape = RoundedCornerShape(16.dp)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .clip(shape)
            .background(containerColor)
            .clickable(onClick = onClick)
            .animateContentSize(
                animationSpec = tween(260),
                alignment = Alignment.Center
            )
            .then(
                if (isAllAlbum && showThumbnail) {
                    Modifier.height(148.dp)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 12.dp, vertical = verticalPadding)
    ) {
        Text(
            text = title,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
            ),
            modifier = Modifier.onSizeChanged { titleWidthPx = it.width }
        )

        AnimatedVisibility(
            visible = showThumbnail && !isAllAlbum && album.uri.isNotEmpty(),
            enter = fadeIn(tween(220)) + expandVertically(
                expandFrom = Alignment.Top,
                animationSpec = tween(260)
            ),
            exit = fadeOut(tween(180)) + shrinkVertically(
                shrinkTowards = Alignment.Top,
                animationSpec = tween(220)
            )
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .height(100.dp)
                    .width(thumbWidth)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(album.uri)
                        .size(thumbSizePx)
                        .precision(Precision.INEXACT)
                        .memoryCacheKey("album_${album.id}_${album.timestamp}_$thumbSizePx")
                        .dispatcher(MediaThumbnailConfig.dispatcher)
                        .allowHardware(false)
                        .crossfade(false)
                        .build(),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.58f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = album.count.toString(),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}
