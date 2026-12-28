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

package com.rerokutosei.chimera.ui.viewer

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.rerokutosei.chimera.utils.image.BitmapLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

@Stable
internal class CutPreviewPagerState(
    val pagerState: PagerState,
    private val bitmapsState: State<Map<Int, Bitmap>>
) {
    val bitmaps: Map<Int, Bitmap>
        get() = bitmapsState.value
}

@Composable
internal fun rememberCutPreviewPagerState(
    imageUris: List<Uri>,
    bitmapLoader: BitmapLoader,
    initialPage: Int = 0,
    isActive: Boolean = true,
    onPageChanged: (Int) -> Unit = {}
): CutPreviewPagerState {
    val safeInitialPage = if (imageUris.isEmpty()) 0 else initialPage.coerceIn(imageUris.indices)
    val pagerState = rememberPagerState(
        initialPage = safeInitialPage,
        pageCount = { imageUris.size }
    )
    val cutBitmaps = remember(imageUris) {
        mutableStateOf<Map<Int, Bitmap>>(emptyMap())
    }
    val currentOnPageChanged by rememberUpdatedState(onPageChanged)

    DisposableEffect(cutBitmaps) {
        onDispose {
            bitmapLoader.recycleBitmaps(cutBitmaps.value.values.toList())
            cutBitmaps.value = emptyMap()
        }
    }

    LaunchedEffect(pagerState.currentPage, imageUris, isActive) {
        if (!isActive || imageUris.isEmpty()) return@LaunchedEffect
        val idx = pagerState.currentPage.coerceIn(imageUris.indices)
        currentOnPageChanged(idx)

        val retainedIndices = (idx - 1..idx + 1).filter { it in imageUris.indices }.toSet()
        val retainedBitmaps = cutBitmaps.value.filterKeys { it in retainedIndices }
        val evictedBitmaps = cutBitmaps.value.filterKeys { it !in retainedIndices }.values.toList()
        cutBitmaps.value = retainedBitmaps
        bitmapLoader.recycleBitmaps(evictedBitmaps)

        if (!cutBitmaps.value.containsKey(idx)) {
            val bitmap = withContext(Dispatchers.IO + NonCancellable) {
                bitmapLoader.loadBitmapFromUri(imageUris[idx])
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

    return remember(pagerState, cutBitmaps) {
        CutPreviewPagerState(
            pagerState = pagerState,
            bitmapsState = cutBitmaps
        )
    }
}
