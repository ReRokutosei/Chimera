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

package com.rerokutosei.chimera.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import com.rerokutosei.chimera.data.model.ImageInfo
import com.rerokutosei.chimera.utils.common.LogManager

/**
 * 图片处理仓库
 */
class ImageRepository(context: Context) {

    private val logManager = LogManager.getInstance(context.applicationContext)

    /**
     * 从Uri构建轻量图片信息（不做多余流解码 I/O，保留基本校验与文件名解析）
     */
    fun getImageInfo(uri: Uri): ImageInfo {
        if (uri == Uri.EMPTY || uri.scheme.isNullOrBlank()) {
            logManager.warn("ImageRepository", "无效的图片URI: $uri")
            return ImageInfo(uri = uri)
        }
        val displayName = uri.lastPathSegment?.takeIf { it.isNotBlank() } ?: "Unknown"
        return ImageInfo(uri = uri, name = displayName)
    }

    companion object {
        @SuppressLint("StaticFieldLeak")
        @Volatile
        private var INSTANCE: ImageRepository? = null

        fun getInstance(context: Context): ImageRepository {
            val applicationContext = context.applicationContext
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: ImageRepository(applicationContext).also { INSTANCE = it }
            }
        }
    }
}
