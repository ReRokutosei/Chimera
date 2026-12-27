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

package com.rerokutosei.chimera.utils.common

import android.app.ActivityManager
import android.content.Context

/**
 * 内存限制计算器
 * 用于根据设备内存情况动态计算图片处理的内存限制
 */
class MemoryLimitCalculator(
    private val context: Context,
    private val logManager: LogManager,
    private val tag: String
) {

    companion object {
        private const val AVAIL_MEMORY_LIMIT_RATIO = 0.25
        private const val HEAP_MEMORY_MULTIPLIER = 2.0
        private const val MIN_MEMORY_LIMIT_BYTES = 64L * 1024L * 1024L
        private const val MAX_MEMORY_LIMIT_BYTES = 768L * 1024L * 1024L
        private const val BYTES_PER_MB = 1024L * 1024L
    }

    /**
     * 根据设备可用内存与进程堆上限计算最大图片大小限制
     */
    fun calculateMaxImageSize(): Long {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)

        val usableAvailMem = (memoryInfo.availMem - memoryInfo.threshold).coerceAtLeast(0L)
        val availBudget = (usableAvailMem * AVAIL_MEMORY_LIMIT_RATIO).toLong()
        val maxHeap = Runtime.getRuntime().maxMemory()
        val heapBudget = (maxHeap * HEAP_MEMORY_MULTIPLIER).toLong()
        val limit = minOf(availBudget, heapBudget, MAX_MEMORY_LIMIT_BYTES)
            .coerceAtLeast(MIN_MEMORY_LIMIT_BYTES)

        logManager.debug(
            tag,
            "根据设备内存计算限制: ${limit / BYTES_PER_MB}MB，" +
                "可用内存: ${memoryInfo.availMem / BYTES_PER_MB}MB，" +
                "堆上限: ${maxHeap / BYTES_PER_MB}MB"
        )
        return limit
    }
}
