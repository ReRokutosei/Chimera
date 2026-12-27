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

package com.rerokutosei.chimera.ui.stitch

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rerokutosei.chimera.domain.error.StitchFailure
import com.rerokutosei.chimera.ui.main.StitchMode
import com.rerokutosei.chimera.ui.main.WidthScale
import com.rerokutosei.chimera.utils.common.LogManager
import com.rerokutosei.chimera.utils.common.OwnedResource
import com.rerokutosei.chimera.utils.stitch.ImageStitcher
import com.rerokutosei.chimera.utils.stitch.StitchOrientation
import com.rerokutosei.chimera.utils.stitch.StitchResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

class StitchViewModel(application: Application) : AndroidViewModel(application) {

    private val imageStitcher = ImageStitcher(application)
    private val logManager = LogManager.getInstance(application)
    private val resultOwner = OwnedResource<Bitmap> { bitmap ->
        if (!bitmap.isRecycled) {
            logManager.debug(
                "StitchViewModel",
                "回收拼接结果位图: ${bitmap.width}x${bitmap.height}"
            )
            bitmap.recycle()
        }
    }

    private val _uiState = MutableStateFlow(StitchUiState())
    val uiState: StateFlow<StitchUiState> = _uiState.asStateFlow()
    private var stitchJob: Job? = null
    private val stitchRequestId = AtomicLong(0L)

    fun stitchImages(
        orientation: StitchOrientation,
        imageUris: List<Uri>? = null,
        widthScale: WidthScale = WidthScale.NONE,
        imageSpacing: Int = 0
    ) {
        val requestId = beginStitchRequest()
        stitchJob = viewModelScope.launch {
            val urisToUse = imageUris ?: _uiState.value.selectedImages
            logManager.info(
                "StitchViewModel",
                "开始拼接图片，方向: $orientation，数量: ${urisToUse.size}，间隔: $imageSpacing"
            )

            val result = imageStitcher.stitchImages(
                urisToUse,
                orientation,
                widthScale,
                imageSpacing
            ) { progress ->
                updateProgress(requestId, progress)
            }

            handleStitchResult(requestId, result, "拼接成功")
        }
    }

    /**
     * 叠加拼接模式
     */
    fun stitchOverlay(
        imageUris: List<Uri>? = null,
        overlayRatio: Int,
        widthScale: WidthScale = WidthScale.MIN_WIDTH,
        orientation: StitchOrientation = StitchOrientation.VERTICAL
    ) {
        val requestId = beginStitchRequest()
        stitchJob = viewModelScope.launch {
            val urisToUse = imageUris ?: _uiState.value.selectedImages
            logManager.info(
                "StitchViewModel",
                "开始叠加拼接图片，数量: ${urisToUse.size}，被叠加区域占比: $overlayRatio%，宽度缩放: $widthScale，方向: $orientation"
            )

            val result = imageStitcher.stitchOverlay(
                urisToUse,
                overlayRatio,
                widthScale,
                orientation
            ) { progress ->
                updateProgress(requestId, progress)
            }

            handleStitchResult(requestId, result, "叠加拼接成功")
        }
    }

    private fun handleStitchResult(
        requestId: Long,
        result: StitchResult,
        successMessage: String
    ) {
        when (result) {
            is StitchResult.BitmapResult -> {
                if (!acceptResult(requestId, result.bitmap)) return
                resultOwner.replace(result.bitmap)
                logManager.info(
                    "StitchViewModel",
                    "$successMessage，结果尺寸: ${result.bitmap.width}x${result.bitmap.height}"
                )
                logManager.debug(
                    "StitchViewModel",
                    "拼接结果位图内存大小: ${result.bitmap.allocationByteCount} bytes"
                )
                _uiState.update {
                    it.copy(
                        stitchState = StitchState.Success(result.bitmap),
                        progress = 100
                    )
                }
            }

            is StitchResult.ErrorResult -> {
                if (requestId != stitchRequestId.get()) return
                logFailure(result.failure)
                _uiState.update {
                    it.copy(
                        stitchState = StitchState.Error(result.failure),
                        progress = 0
                    )
                }
            }
        }
    }

    fun setSelectedImages(uris: List<Uri>) {
        _uiState.update { it.copy(selectedImages = uris) }
    }

    fun updateStitchMode(mode: StitchMode) {
        _uiState.update { it.copy(stitchMode = mode) }
    }

    fun clearStitchState() {
        stitchRequestId.incrementAndGet()
        stitchJob?.cancel()
        stitchJob = null
        _uiState.update {
            it.copy(
                stitchState = StitchState.Idle,
                progress = 0
            )
        }
        recycleCurrentResult()
    }

    override fun onCleared() {
        recycleCurrentResult()
        logManager.debug("StitchViewModel", "ViewModel已清除")
    }

    private fun recycleCurrentResult() {
        resultOwner.clear()
    }

    private fun beginStitchRequest(): Long {
        val requestId = stitchRequestId.incrementAndGet()
        stitchJob?.cancel()
        _uiState.update {
            it.copy(
                stitchState = StitchState.Processing,
                progress = 0
            )
        }
        recycleCurrentResult()
        return requestId
    }

    private fun updateProgress(requestId: Long, progress: Int) {
        _uiState.update { state ->
            if (requestId == stitchRequestId.get() && state.stitchState is StitchState.Processing) {
                state.copy(progress = progress)
            } else {
                state
            }
        }
    }

    private fun acceptResult(requestId: Long, bitmap: Bitmap): Boolean {
        if (requestId == stitchRequestId.get()) return true
        if (!bitmap.isRecycled) bitmap.recycle()
        return false
    }

    private fun logFailure(failure: StitchFailure) {
        val message = "拼接失败: ${failure::class.simpleName}"
        failure.cause?.let { cause ->
            logManager.error("StitchViewModel", message, cause)
        } ?: logManager.error("StitchViewModel", message)
    }
}

data class StitchUiState(
    val selectedImages: List<Uri> = emptyList(),
    val stitchState: StitchState = StitchState.Idle,
    val progress: Int = 0,
    val stitchMode: StitchMode = StitchMode.DIRECT_VERTICAL
)

sealed class StitchState {
    object Idle : StitchState()
    object Processing : StitchState()
    data class Success(val result: Bitmap) : StitchState()
    data class Error(val failure: StitchFailure) : StitchState()
}
