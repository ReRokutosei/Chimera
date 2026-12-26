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

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rerokutosei.chimera.domain.error.SaveFailure
import com.rerokutosei.chimera.domain.error.SplitFailure
import com.rerokutosei.chimera.domain.usecase.SaveSplitImagesUseCase
import com.rerokutosei.chimera.domain.usecase.SplitSaveResult
import com.rerokutosei.chimera.utils.common.LogManager
import com.rerokutosei.chimera.utils.image.BitmapLoader
import com.rerokutosei.chimera.utils.image.ImageSaver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ImageViewerViewModel(application: Application) : AndroidViewModel(application) {
    private val logManager = LogManager.getInstance(application)
    private val saveCutImagesUseCase =
        SaveSplitImagesUseCase(BitmapLoader(application), ImageSaver(application))

    // 切割模式状态
    private val _isCutMode = MutableStateFlow(false)
    val isCutMode = _isCutMode.asStateFlow()

    private val _cutImageUris = MutableStateFlow<List<Uri>>(emptyList())
    val cutImageUris = _cutImageUris.asStateFlow()

    private val _cutGridCols = MutableStateFlow(3)
    val cutGridCols = _cutGridCols.asStateFlow()

    private val _cutGridRows = MutableStateFlow(3)
    val cutGridRows = _cutGridRows.asStateFlow()

    private val _currentCutIndex = MutableStateFlow(0)
    val currentCutIndex = _currentCutIndex.asStateFlow()

    private val _cutSaveState = MutableStateFlow<SplitSaveState>(SplitSaveState.Idle)
    val cutSaveState = _cutSaveState.asStateFlow()

    fun setCutMode(
        imageUris: List<Uri>,
        gridCols: Int,
        gridRows: Int,
        startIndex: Int = 0
    ) {
        _isCutMode.value = true
        _cutImageUris.value = imageUris
        _cutGridCols.value = gridCols
        _cutGridRows.value = gridRows
        _currentCutIndex.value = startIndex
        if (_cutSaveState.value !is SplitSaveState.Saving) {
            _cutSaveState.value = SplitSaveState.Idle
        }
    }

    fun setCurrentCutIndex(index: Int) {
        _currentCutIndex.value = index
    }

    fun saveCutImages() {
        saveAllCutImages()
    }

    fun saveAllCutImages() {
        saveCutImagesInternal(_cutImageUris.value)
    }

    fun saveCurrentCutImage(index: Int = _currentCutIndex.value) {
        val uris = _cutImageUris.value
        if (index in uris.indices) {
            saveCutImagesInternal(listOf(uris[index]))
        }
    }

    private fun saveCutImagesInternal(imageUris: List<Uri>) {
        if (_cutSaveState.value is SplitSaveState.Saving) return
        if (imageUris.isEmpty()) return

        val cols = _cutGridCols.value
        val rows = _cutGridRows.value
        _cutSaveState.value = SplitSaveState.Saving
        viewModelScope.launch {
            try {
                _cutSaveState.value =
                    when (val result = saveCutImagesUseCase(imageUris, cols, rows)) {
                        is SplitSaveResult.Success -> SplitSaveState.Success(result.savedCount)
                        is SplitSaveResult.SplitFailed -> {
                            logFailure("切图失败", result.failure, result.failure.cause)
                            SplitSaveState.Failure(
                                CutSaveIssue.Cut(result.failure),
                                result.savedCount
                            )
                        }

                        is SplitSaveResult.SaveFailed -> {
                            logFailure("保存切图失败", result.failure, result.failure.cause)
                            SplitSaveState.Failure(
                                CutSaveIssue.Save(result.failure),
                                result.savedCount
                            )
                        }
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (failure: Exception) {
                logFailure("切图保存发生意外错误", failure, failure)
                _cutSaveState.value = SplitSaveState.Failure(
                    CutSaveIssue.Cut(SplitFailure.Unexpected(failure)),
                    savedCount = 0
                )
            }
        }
    }

    fun clearCutSaveState() {
        _cutSaveState.value = SplitSaveState.Idle
    }

    private fun logFailure(message: String, failure: Any, cause: Throwable?) {
        val detail = "$message: ${failure::class.simpleName}"
        cause?.let { logManager.error("ImageViewerViewModel", detail, it) }
            ?: logManager.error("ImageViewerViewModel", detail)
    }

    override fun onCleared() {
        logManager.debug("ImageViewerViewModel", "ViewModel已清除.")
    }
}

sealed interface SplitSaveState {
    data object Idle : SplitSaveState
    data object Saving : SplitSaveState
    data class Success(val savedCount: Int) : SplitSaveState
    data class Failure(val issue: CutSaveIssue, val savedCount: Int) : SplitSaveState
}

sealed interface CutSaveIssue {
    data class Cut(val failure: SplitFailure) : CutSaveIssue
    data class Save(val failure: SaveFailure) : CutSaveIssue
}
