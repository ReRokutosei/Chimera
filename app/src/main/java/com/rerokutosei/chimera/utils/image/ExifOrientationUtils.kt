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

package com.rerokutosei.chimera.utils.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.rerokutosei.chimera.utils.common.LogManager
import java.io.IOException

/**
 * 共享 EXIF 方向读取与位图矩阵变换工具
 */
object ExifOrientationUtils {

    fun readOrientation(
        context: Context,
        uri: Uri,
        logManager: LogManager,
        tag: String
    ): Int {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_UNDEFINED
                )
            } ?: ExifInterface.ORIENTATION_UNDEFINED
        } catch (e: IOException) {
            logManager.error(tag, "读取EXIF方向失败: $uri", e)
            ExifInterface.ORIENTATION_UNDEFINED
        } catch (e: SecurityException) {
            logManager.error(tag, "读取EXIF方向失败: $uri", e)
            ExifInterface.ORIENTATION_UNDEFINED
        } catch (e: IllegalArgumentException) {
            logManager.error(tag, "读取EXIF方向失败: $uri", e)
            ExifInterface.ORIENTATION_UNDEFINED
        }
    }

    fun swapsDimensions(orientation: Int): Boolean = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90,
        ExifInterface.ORIENTATION_ROTATE_270,
        ExifInterface.ORIENTATION_TRANSPOSE,
        ExifInterface.ORIENTATION_TRANSVERSE -> true

        else -> false
    }

    fun buildTransformMatrix(orientation: Int, width: Int, height: Int): Matrix? {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> {
                matrix.setScale(-1f, 1f)
                matrix.postTranslate(width.toFloat(), 0f)
            }

            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                matrix.setScale(1f, -1f)
                matrix.postTranslate(0f, height.toFloat())
            }

            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }

            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(270f)
                matrix.postScale(-1f, 1f)
            }

            else -> return null
        }
        return matrix
    }

    fun applyOrientation(
        context: Context,
        uri: Uri,
        bitmap: Bitmap,
        logManager: LogManager,
        tag: String,
        recycleOriginal: Boolean = true
    ): Bitmap {
        val orientation = readOrientation(context, uri, logManager, tag)
        val matrix = buildTransformMatrix(orientation, bitmap.width, bitmap.height) ?: return bitmap

        val transformed = try {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (e: OutOfMemoryError) {
            logManager.error(tag, "内存不足，EXIF方向修正失败: $uri", e)
            return bitmap
        } catch (e: IllegalArgumentException) {
            logManager.error(tag, "EXIF方向修正失败: $uri", e)
            return bitmap
        }

        if (recycleOriginal && transformed !== bitmap && !bitmap.isRecycled) {
            bitmap.recycle()
        }
        return transformed
    }
}
