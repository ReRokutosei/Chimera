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
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.davemorrissey.labs.subscaleview.ImageSource
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView
import com.rerokutosei.chimera.utils.common.LogManager

/**
 * 自适应图片显示组件，根据图片大小自动选择合适的显示方式
 */
@Composable
fun AdaptiveImageDisplay(
    bitmap: Bitmap,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val logManager = remember(context) { LogManager.getInstance(context) }
    val useTiledLoading = remember(bitmap) {
        LargeImagePreviewer.shouldUseTiledLoading(bitmap)
    }

    LaunchedEffect(bitmap, useTiledLoading) {
        val bitmapSize = bitmap.allocationByteCount.toLong()
        val modeDesc = if (useTiledLoading) "使用分块加载显示大图" else "使用普通方式显示图片"
        logManager.debug(
            "AdaptiveImageDisplay",
            "$modeDesc: ${bitmap.width}x${bitmap.height}, bitmapSize=$bitmapSize"
        )
    }

    if (useTiledLoading) {
        AndroidView(
            factory = { ctx ->
                SubsamplingScaleImageView(ctx).apply {
                    tag = bitmap
                    setImage(ImageSource.cachedBitmap(bitmap))
                    maxScale = 10f
                    minScale = 0.1f
                }
            },
            update = { view ->
                if (view.tag !== bitmap) {
                    view.tag = bitmap
                    view.setImage(ImageSource.cachedBitmap(bitmap))
                }
            },
            onRelease = { view ->
                view.recycle()
            },
            modifier = modifier.fillMaxSize()
        )
    } else {
        val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
        Image(
            bitmap = imageBitmap,
            contentDescription = null,
            modifier = modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )
    }
}

/**
 * 大图预览器，根据图片大小自动选择合适的预览方式
 */
private object LargeImagePreviewer {
    private const val FORCE_TILED_LOADING_THRESHOLD = 50 * 1024 * 1024L // 50MB

    // 大图尺寸阈值
    private const val LARGE_IMAGE_DIMENSION_THRESHOLD = 3001

    /**
     * 检查图片是否过大需要使用分块加载
     */
    fun shouldUseTiledLoading(bitmap: Bitmap): Boolean {
        val bitmapSize = bitmap.allocationByteCount.toLong()
        val forceTiledLoading = bitmapSize > FORCE_TILED_LOADING_THRESHOLD
        val largeDimension =
            bitmap.width > LARGE_IMAGE_DIMENSION_THRESHOLD || bitmap.height > LARGE_IMAGE_DIMENSION_THRESHOLD
        return forceTiledLoading || largeDimension
    }
}
