/*
 * Chimera is an image stitching tool
 * Copyright (c) 2025 ReRokutosei
 *
 * Licensed under the GNU General Public License v3.0 (the "License");
 * you may redistribute and/or modify this program under the terms of the GNU
 * General Public License as published by the Free Software Foundation, version 3 of the License.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.en.html>.
 */

package com.rerokutosei.chimera.ui.main

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rerokutosei.chimera.R
import com.rerokutosei.chimera.data.model.SplitConfig
import com.rerokutosei.chimera.data.model.ImageInfo
import com.rerokutosei.chimera.ui.viewer.AdaptiveImageDisplay
import com.rerokutosei.chimera.ui.viewer.ImageResultPreviewer
import com.rerokutosei.chimera.ui.viewer.PreviewSource
import com.rerokutosei.chimera.utils.common.ToastUtil
import com.rerokutosei.chimera.utils.image.BitmapLoader
import com.rerokutosei.chimera.utils.image.ImageSharer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun WorkstationCanvas(
    isCutMode: Boolean,
    selectedImages: List<ImageInfo>,
    cutConfig: SplitConfig,
    stitchedBitmap: Bitmap?,
    isCutPreviewActive: Boolean,
    isCutSaving: Boolean,
    isStitching: Boolean,
    stitchProgress: Int,
    onSaveStitched: () -> Unit,
    onSaveCutAll: () -> Unit,
    onSaveCutCurrent: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val bitmapLoader = remember { BitmapLoader(context) }
    val imageSharer = remember { ImageSharer(context) }
    val shareTitle = stringResource(R.string.share_stitched_image)
    val shareFailedMessage = stringResource(R.string.share_failed)

    val cutImageUris = remember(selectedImages) { selectedImages.map { it.uri } }
    val cutPagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { cutImageUris.size }
    )
    val cutBitmaps = remember(cutImageUris) {
        mutableStateOf<Map<Int, Bitmap>>(emptyMap())
    }

    DisposableEffect(cutBitmaps) {
        onDispose {
            bitmapLoader.recycleBitmaps(cutBitmaps.value.values.toList())
            cutBitmaps.value = emptyMap()
        }
    }

    LaunchedEffect(cutPagerState.currentPage, cutImageUris, isCutPreviewActive) {
        if (isCutPreviewActive && cutImageUris.isNotEmpty()) {
            val idx = cutPagerState.currentPage.coerceIn(cutImageUris.indices)
            val retainedIndices = (idx - 1..idx + 1).filter { it in cutImageUris.indices }.toSet()
            val retainedBitmaps = cutBitmaps.value.filterKeys { it in retainedIndices }
            val evictedBitmaps = cutBitmaps.value.filterKeys { it !in retainedIndices }.values.toList()
            cutBitmaps.value = retainedBitmaps
            bitmapLoader.recycleBitmaps(evictedBitmaps)

            if (!cutBitmaps.value.containsKey(idx) && idx in cutImageUris.indices) {
                val bitmap = withContext(Dispatchers.IO + NonCancellable) {
                    bitmapLoader.loadBitmapFromUri(cutImageUris[idx])
                }
                var transferred = false
                try {
                    currentCoroutineContext().ensureActive()
                    if (bitmap != null) {
                        cutBitmaps.value = cutBitmaps.value + (idx to bitmap)
                        transferred = true
                    }
                } finally {
                    if (bitmap != null && !transferred) {
                        bitmapLoader.recycleBitmaps(listOf(bitmap))
                    }
                }
            }
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 8.dp, top = 16.dp, end = 16.dp, bottom = 16.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = Triple(
                    isCutMode,
                    isStitching,
                    if (isCutMode) (isCutPreviewActive && cutImageUris.isNotEmpty()) else stitchedBitmap != null
                ),
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "canvas_content"
            ) { (cutMode, stitching, hasResult) ->
                when {
                    stitching -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(
                                progress = { stitchProgress / 100f },
                                modifier = Modifier.size(56.dp),
                                strokeWidth = 5.dp
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = stringResource(R.string.generating_stitched_image, stitchProgress),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    cutMode && isCutPreviewActive && cutImageUris.isNotEmpty() -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // 页码指示徽标（多图时置于预览上方，避免遮挡切图网格编号）
                            if (cutImageUris.size > 1) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    tonalElevation = 0.dp
                                ) {
                                    Text(
                                        text = "${cutPagerState.currentPage + 1} / ${cutImageUris.size}",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFeatureSettings = "tnum"
                                        ),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            HorizontalPager(
                                state = cutPagerState,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) { page ->
                                val bitmap = cutBitmaps.value[page]
                                if (bitmap != null) {
                                    ImageResultPreviewer(
                                        source = PreviewSource.FromBitmapWithGrid(
                                            bitmap = bitmap,
                                            cols = cutConfig.cols,
                                            rows = cutConfig.rows
                                        ),
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(48.dp))
                                    }
                                }
                            }

                            // 底部独立操作栏（不遮挡预览内容与网格线）
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (cutImageUris.size > 1) {
                                    FilledTonalButton(
                                        onClick = {
                                            if (cutPagerState.currentPage > 0) {
                                                coroutineScope.launch {
                                                    cutPagerState.animateScrollToPage(cutPagerState.currentPage - 1)
                                                }
                                            }
                                        },
                                        shape = CircleShape,
                                        enabled = cutPagerState.currentPage > 0,
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                                    ) {
                                        Icon(
                                            imageVector = ImageVector.vectorResource(R.drawable.ic_ms_arrow_back),
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = stringResource(R.string.prev_image),
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp
                                        )
                                    }
                                    Button(
                                        onClick = { onSaveCutCurrent(cutPagerState.currentPage) },
                                        enabled = !isCutSaving,
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                                    ) {
                                        Icon(
                                            imageVector = ImageVector.vectorResource(R.drawable.ic_ms_save),
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.save_current_slices),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                    }

                                    FilledTonalButton(
                                        onClick = onSaveCutAll,
                                        enabled = !isCutSaving,
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.save_all_slices),
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp
                                        )
                                    }

                                    FilledTonalButton(
                                        onClick = {
                                            if (cutPagerState.currentPage < cutImageUris.size - 1) {
                                                coroutineScope.launch {
                                                    cutPagerState.animateScrollToPage(cutPagerState.currentPage + 1)
                                                }
                                            }
                                        },
                                        shape = CircleShape,
                                        enabled = cutPagerState.currentPage < cutImageUris.size - 1,
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.next_image),
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = ImageVector.vectorResource(R.drawable.ic_ms_arrow_forward),
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else {
                                    Button(
                                        onClick = { onSaveCutCurrent(0) },
                                        enabled = !isCutSaving,
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                                    ) {
                                        Icon(
                                            imageVector = ImageVector.vectorResource(R.drawable.ic_ms_save),
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.save_slices),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    !cutMode && stitchedBitmap != null -> {
                        val mosaicNavigator = com.rerokutosei.chimera.ui.mosaic.LocalMosaicNavigator.current
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AdaptiveImageDisplay(
                                bitmap = stitchedBitmap,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        coroutineScope.launch {
                                            val success = imageSharer.shareBitmap(stitchedBitmap, shareTitle)
                                            if (!success) {
                                                ToastUtil.showShort(context, shareFailedMessage)
                                            }
                                        }
                                    },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Icon(
                                        imageVector = ImageVector.vectorResource(R.drawable.ic_ms_share),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.share),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                }

                                FilledTonalButton(
                                    onClick = { mosaicNavigator.openWithBitmap(stitchedBitmap) },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Icon(
                                        imageVector = ImageVector.vectorResource(R.drawable.ic_ms_blur_on),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.mosaic_mode),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                }

                                Button(
                                    onClick = onSaveStitched,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                                ) {
                                    Icon(
                                        imageVector = ImageVector.vectorResource(R.drawable.ic_ms_save),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.save),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        // 空态画布占位
                        CanvasEmptyPlaceholder(
                            isCutMode = cutMode,
                            hasSelectedImages = selectedImages.isNotEmpty()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CanvasEmptyPlaceholder(
    isCutMode: Boolean,
    hasSelectedImages: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            modifier = Modifier.size(80.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = ImageVector.vectorResource(
                        if (isCutMode) R.drawable.ic_ms_grid_view else R.drawable.ic_ms_layers
                    ),
                    contentDescription = null,
                    modifier = Modifier.size(36.dp),
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        val hintText = if (hasSelectedImages) {
            if (isCutMode) stringResource(R.string.canvas_hint_split_ready) else stringResource(R.string.canvas_hint_stitch_ready)
        } else {
            if (isCutMode) stringResource(R.string.canvas_hint_split_empty) else stringResource(R.string.canvas_hint_stitch_empty)
        }

        Text(
            text = hintText,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
