package com.t8rin.embeddedpicker.utils

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

internal object MediaThumbnailConfig {
    val dispatcher: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(4)

    fun quantizeSizePx(rawPx: Int): Int {
        return when {
            rawPx <= 160 -> 160
            rawPx <= 256 -> 256
            rawPx <= 384 -> 384
            rawPx <= 512 -> 512
            rawPx <= 768 -> 768
            else -> 1024
        }
    }
}
