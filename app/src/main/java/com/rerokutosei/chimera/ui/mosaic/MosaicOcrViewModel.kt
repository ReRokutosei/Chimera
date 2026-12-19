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

package com.rerokutosei.chimera.ui.mosaic

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rerokutosei.chimera.data.local.OcrImportResult
import com.rerokutosei.chimera.data.local.OcrModelManager
import com.rerokutosei.chimera.data.model.NormalizedRect
import com.rerokutosei.chimera.data.model.OcrErrorReason
import com.rerokutosei.chimera.data.model.OcrModelException
import com.rerokutosei.chimera.data.model.OcrRunState
import com.rerokutosei.chimera.utils.common.LogManager
import com.rerokutosei.chimera.utils.ocr.OcrEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MosaicOcrViewModel(application: Application) : AndroidViewModel(application) {

    private val modelManager = OcrModelManager.getInstance(application)
    private val ocrEngine = OcrEngine()
    private val logManager = LogManager.getInstance(application)

    private val _runState = MutableStateFlow<OcrRunState>(OcrRunState.Idle)
    val runState: StateFlow<OcrRunState> = _runState.asStateFlow()

    private val _showNoModelDialog = MutableStateFlow(false)
    val showNoModelDialog: StateFlow<Boolean> = _showNoModelDialog.asStateFlow()

    private var ocrJob: Job? = null

    fun startOcr(bitmap: Bitmap) {
        ocrJob?.cancel()
        ocrJob = viewModelScope.launch {
            val modelFiles = modelManager.resolveActiveModelFiles()
            if (modelFiles == null) {
                _showNoModelDialog.value = true
                _runState.value = OcrRunState.Idle
                return@launch
            }
            val settings = modelManager.settingsFlow.first()
            _runState.value = OcrRunState.Detecting
            try {
                val (boxes, recognitionUsed) = ocrEngine.runOcr(
                    bitmap = bitmap,
                    modelFiles = modelFiles,
                    settings = settings,
                    onRecognizingProgress = { current, total ->
                        _runState.value = OcrRunState.Recognizing(current, total)
                    }
                )
                _runState.value = OcrRunState.Ready(boxes, recognitionUsed)
            } catch (e: CancellationException) {
                _runState.value = OcrRunState.Idle
                throw e
            } catch (e: OcrModelException) {
                logManager.error(TAG, "ONNX Runtime OCR failed", e)
                _runState.value = OcrRunState.Error(OcrErrorReason.MODEL_INVALID)
            } catch (e: IllegalStateException) {
                logManager.error(TAG, "OCR state error", e)
                _runState.value = OcrRunState.Error(OcrErrorReason.INFERENCE_FAILED)
            } catch (e: IllegalArgumentException) {
                logManager.error(TAG, "OCR input error", e)
                _runState.value = OcrRunState.Error(OcrErrorReason.MODEL_INVALID)
            }
        }
    }

    suspend fun importModelAndRun(uri: Uri, bitmap: Bitmap?): OcrImportResult {
        val result = modelManager.importModelZip(uri)
        if (result is OcrImportResult.Success) {
            _showNoModelDialog.value = false
            if (bitmap != null && !bitmap.isRecycled) {
                startOcr(bitmap)
            }
        }
        return result
    }

    fun dismissNoModelDialog() {
        _showNoModelDialog.value = false
    }

    fun toggleBox(boxId: String) {
        val current = _runState.value as? OcrRunState.Ready ?: return
        val updated = current.boxes.map { box ->
            if (box.id == boxId) box.copy(isSelected = !box.isSelected) else box
        }
        _runState.value = current.copy(boxes = updated)
    }

    fun selectSensitiveOnly() {
        val current = _runState.value as? OcrRunState.Ready ?: return
        _runState.value = current.copy(boxes = current.boxes.map { it.copy(isSelected = it.isSensitive) })
    }

    fun selectAll() {
        val current = _runState.value as? OcrRunState.Ready ?: return
        _runState.value = current.copy(boxes = current.boxes.map { it.copy(isSelected = true) })
    }

    fun clearSelection() {
        val current = _runState.value as? OcrRunState.Ready ?: return
        _runState.value = current.copy(boxes = current.boxes.map { it.copy(isSelected = false) })
    }

    fun consumeSelectedRects(): List<NormalizedRect> {
        val current = _runState.value as? OcrRunState.Ready ?: return emptyList()
        val selected = current.boxes.filter { it.isSelected }.map { it.rect }
        _runState.value = OcrRunState.Idle
        return selected
    }

    fun cancelAndClear() {
        ocrJob?.cancel()
        ocrJob = null
        _runState.value = OcrRunState.Idle
    }

    override fun onCleared() {
        super.onCleared()
        ocrJob?.cancel()
        ocrEngine.close()
    }

    private companion object {
        const val TAG = "MosaicOcrViewModel"
    }
}
