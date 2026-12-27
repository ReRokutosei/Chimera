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

package com.rerokutosei.chimera.utils.performance

import android.os.SystemClock
import android.os.Trace
import java.util.concurrent.atomic.AtomicInteger

data class StageTiming(val stage: String, val durationNanos: Long)

object ProcessingPerformance {
    @PublishedApi
    internal const val TRACE_PREFIX = "Chimera:"
    private val nextCookie = AtomicInteger()

    @Volatile
    var observer: ((StageTiming) -> Unit)? = null

    inline fun <T> measure(stage: String, block: () -> T): T {
        val startedAt = SystemClock.elapsedRealtimeNanos()
        Trace.beginSection("$TRACE_PREFIX$stage")
        try {
            return block()
        } finally {
            Trace.endSection()
            record(stage, SystemClock.elapsedRealtimeNanos() - startedAt)
        }
    }

    suspend fun <T> measureSuspend(stage: String, block: suspend () -> T): T {
        val cookie = nextCookie.incrementAndGet()
        val startedAt = SystemClock.elapsedRealtimeNanos()
        Trace.beginAsyncSection("$TRACE_PREFIX$stage", cookie)
        try {
            return block()
        } finally {
            Trace.endAsyncSection("$TRACE_PREFIX$stage", cookie)
            record(stage, SystemClock.elapsedRealtimeNanos() - startedAt)
        }
    }

    @PublishedApi
    internal fun record(stage: String, durationNanos: Long) {
        observer?.invoke(StageTiming(stage, durationNanos))
    }
}

object ProcessingStage {
    const val TOTAL = "total"
    const val METADATA = "metadata"
    const val DECODE = "decode"
    const val EXIF = "exif"
    const val SCALE = "scale"
    const val LAYOUT = "layout"
    const val ALLOCATION = "allocation"
    const val DRAW = "draw"
    const val ENCODE_SAVE = "encode-save"
}
