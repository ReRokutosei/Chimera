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

package com.rerokutosei.chimera.utils.mosaic

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.rerokutosei.chimera.utils.common.LogManager
import com.rerokutosei.chimera.utils.image.ExifOrientationUtils
import java.io.IOException
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Loads images specifically for the Mosaic editor:
 * - Preview bitmaps are capped at [PREVIEW_MAX_DIMENSION] for smooth interactive rendering.
 * - Full-resolution bitmaps preserve true native dimensions (subject to memory safety) for export.
 */
class MosaicImageLoader(private val context: Context) {

    companion object {
        private const val TAG = "MosaicImageLoader"
        const val PREVIEW_MAX_DIMENSION = 2048
        private const val BYTES_PER_PIXEL = 4L
        private const val MAX_EXPORT_RATIO = 0.45
    }

    private val logManager = LogManager.getInstance(context)

    fun loadPreviewBitmap(uri: Uri, maxDimension: Int = PREVIEW_MAX_DIMENSION): Bitmap? {
        return decodeBitmap(uri, maxDimension = maxDimension)
    }

    fun loadFullResolutionBitmap(uri: Uri): Bitmap? {
        val bounds = readBounds(uri) ?: return null
        val maxMemoryBytes = (Runtime.getRuntime().maxMemory() * MAX_EXPORT_RATIO).toLong()
        val rawBytes = bounds.first.toLong() * bounds.second.toLong() * BYTES_PER_PIXEL
        val maxDim = if (rawBytes > maxMemoryBytes && rawBytes > 0L) {
            val scale = kotlin.math.sqrt(maxMemoryBytes.toDouble() / rawBytes.toDouble())
            max(1024, (max(bounds.first, bounds.second) * scale).toInt())
        } else {
            null
        }
        return decodeBitmap(uri, maxDimension = maxDim, precomputedBounds = bounds)
    }

    fun createPreviewFromBitmap(
        source: Bitmap,
        maxDimension: Int = PREVIEW_MAX_DIMENSION
    ): Bitmap {
        val maxSide = max(source.width, source.height)
        if (maxSide <= maxDimension) {
            return source.copy(Bitmap.Config.ARGB_8888, false)
        }
        val ratio = maxDimension.toFloat() / maxSide
        val targetW = max(1, (source.width * ratio).roundToInt())
        val targetH = max(1, (source.height * ratio).roundToInt())
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }

    private fun readBounds(uri: Uri): Pair<Int, Int>? {
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            }
            if (opts.outWidth > 0 && opts.outHeight > 0) {
                opts.outWidth to opts.outHeight
            } else {
                null
            }
        } catch (e: IOException) {
            logManager.error(TAG, "Failed to read image bounds: $uri", e)
            null
        } catch (e: SecurityException) {
            logManager.error(TAG, "Permission denied reading image bounds: $uri", e)
            null
        } catch (e: IllegalArgumentException) {
            logManager.error(TAG, "Invalid image URI: $uri", e)
            null
        }
    }

    private fun decodeBitmap(
        uri: Uri,
        maxDimension: Int?,
        precomputedBounds: Pair<Int, Int>? = null
    ): Bitmap? {
        return try {
            val bounds = precomputedBounds ?: readBounds(uri) ?: return null
            val sampleSize = if (maxDimension != null) {
                calculateSampleSize(bounds.first, bounds.second, maxDimension)
            } else {
                1
            }
            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            } ?: return null

            val rotated = ExifOrientationUtils.applyOrientation(
                context = context,
                uri = uri,
                bitmap = decoded,
                logManager = logManager,
                tag = TAG,
                recycleOriginal = true
            )
            val finalBitmap = if (maxDimension != null) {
                scaleDownIfNeeded(rotated, maxDimension)
            } else {
                rotated
            }
            if (finalBitmap !== decoded && finalBitmap !== rotated && !rotated.isRecycled) {
                rotated.recycle()
            }
            finalBitmap
        } catch (e: OutOfMemoryError) {
            logManager.error(TAG, "OOM decoding bitmap for Mosaic: $uri", e)
            null
        } catch (e: IOException) {
            logManager.error(TAG, "IO error decoding bitmap for Mosaic: $uri", e)
            null
        } catch (e: SecurityException) {
            logManager.error(TAG, "Permission denied decoding bitmap for Mosaic: $uri", e)
            null
        } catch (e: IllegalArgumentException) {
            logManager.error(TAG, "Invalid URI decoding bitmap for Mosaic: $uri", e)
            null
        }
    }

    private fun calculateSampleSize(width: Int, height: Int, maxDimension: Int): Int {
        var sample = 1
        while (max(width / sample, height / sample) > maxDimension * 2) {
            sample *= 2
        }
        return sample
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val maxSide = max(bitmap.width, bitmap.height)
        if (maxSide <= maxDimension) return bitmap
        val ratio = maxDimension.toFloat() / maxSide
        val targetW = max(1, (bitmap.width * ratio).roundToInt())
        val targetH = max(1, (bitmap.height * ratio).roundToInt())
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }
}
