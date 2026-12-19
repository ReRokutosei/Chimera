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
import com.rerokutosei.chimera.data.local.MosaicSettingsManager
import com.rerokutosei.chimera.data.model.MosaicEffect
import com.rerokutosei.chimera.data.model.MosaicOperation
import com.rerokutosei.chimera.data.model.MosaicSaveOverride
import com.rerokutosei.chimera.data.model.MosaicTool
import com.rerokutosei.chimera.data.model.MosaicToolSettings
import com.rerokutosei.chimera.data.model.NormalizedPoint
import com.rerokutosei.chimera.data.model.NormalizedRect
import com.rerokutosei.chimera.utils.common.LogManager
import com.rerokutosei.chimera.utils.image.ImageSaveOptions
import com.rerokutosei.chimera.utils.image.ImageSaveResult
import com.rerokutosei.chimera.utils.image.ImageSaver
import com.rerokutosei.chimera.utils.image.ImageSharer
import com.rerokutosei.chimera.utils.mosaic.MosaicImageLoader
import com.rerokutosei.chimera.utils.mosaic.MosaicRenderCache
import com.rerokutosei.chimera.utils.mosaic.MosaicRenderer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class MosaicUiState(
    val isLoading: Boolean = false,
    val isRendering: Boolean = false,
    val isSaving: Boolean = false,
    val hasImage: Boolean = false,
    val sourceUri: Uri? = null,
    val sourceWidth: Int = 0,
    val sourceHeight: Int = 0,
    val previewSourceBitmap: Bitmap? = null,
    val renderedPreviewBitmap: Bitmap? = null,
    val operations: List<MosaicOperation> = emptyList(),
    val redoStack: List<MosaicOperation> = emptyList(),
    val toolSettings: MosaicToolSettings = MosaicToolSettings(),
    val saveOverride: MosaicSaveOverride = MosaicSaveOverride(),
    val globalSaveOptions: ImageSaveOptions? = null,
    val isParameterPanelExpanded: Boolean = true,
    val isComparingOriginal: Boolean = false,
    val message: MosaicFeedback? = null
) {
    val canUndo: Boolean get() = operations.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
    val hasFullLowPoly: Boolean get() = operations.any { it is MosaicOperation.FullLowPolyOp }
}

sealed interface MosaicFeedback {
    data object SaveSuccess : MosaicFeedback
    data object SaveFailed : MosaicFeedback
    data object ShareFailed : MosaicFeedback
    data object LoadFailed : MosaicFeedback
}

class MosaicViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsManager = MosaicSettingsManager.getInstance(application)
    private val imageLoader = MosaicImageLoader(application)
    private val imageSaver = ImageSaver(application)
    private val imageSharer = ImageSharer(application)
    private val renderer = MosaicRenderer()
    private val previewCache = MosaicRenderCache(maxEntries = 10)
    private val logManager = LogManager.getInstance(application)

    private val _uiState = MutableStateFlow(MosaicUiState())
    val uiState: StateFlow<MosaicUiState> = _uiState.asStateFlow()

    /**
     * When opened from StitchViewModel preview, we borrow the full bitmap and must NOT recycle it.
     */
    private var borrowedFullBitmap: Bitmap? = null
    private var ownsPreviewSource: Boolean = false
    private var renderJob: Job? = null
    private var renderVersion = 0L
    private var saveSettingsJob: Job? = null
    private var loadVersion = 0L

    init {
        viewModelScope.launch {
            val savedTool = settingsManager.getToolSettingsFlow().first()
            val globalOptions = imageSaver.loadOptions()
            _uiState.update {
                it.copy(
                    toolSettings = savedTool,
                    globalSaveOptions = globalOptions
                )
            }
        }
    }

    fun loadFromUri(uri: Uri) {
        val version = ++loadVersion
        _uiState.update { it.copy(isLoading = true, message = null) }
        viewModelScope.launch {
            val preview = withContext(Dispatchers.IO) {
                imageLoader.loadPreviewBitmap(uri)
            }
            if (version != loadVersion) {
                if (preview != null && !preview.isRecycled) preview.recycle()
                return@launch
            }
            if (preview == null) {
                _uiState.update { it.copy(isLoading = false, message = MosaicFeedback.LoadFailed) }
                return@launch
            }
            replaceSource(
                uri = uri,
                borrowedBitmap = null,
                previewBitmap = preview,
                ownsPreview = true
            )
        }
    }

    fun loadFromBorrowedBitmap(bitmap: Bitmap) {
        if (bitmap.isRecycled) return
        if (borrowedFullBitmap === bitmap && _uiState.value.hasImage) return
        val version = ++loadVersion
        _uiState.update { it.copy(isLoading = true, message = null) }
        viewModelScope.launch {
            val preview = withContext(Dispatchers.Default) {
                imageLoader.createPreviewFromBitmap(bitmap)
            }
            if (version != loadVersion) {
                if (preview !== bitmap && !preview.isRecycled) preview.recycle()
                return@launch
            }
            replaceSource(
                uri = null,
                borrowedBitmap = bitmap,
                previewBitmap = preview,
                ownsPreview = preview !== bitmap
            )
        }
    }

    private fun replaceSource(
        uri: Uri?,
        borrowedBitmap: Bitmap?,
        previewBitmap: Bitmap,
        ownsPreview: Boolean
    ) {
        renderJob?.cancel()
        val oldPreview = _uiState.value.previewSourceBitmap
        val oldOwnsPreview = ownsPreviewSource
        val oldRendered = _uiState.value.renderedPreviewBitmap

        previewCache.clear()
        borrowedFullBitmap = borrowedBitmap
        ownsPreviewSource = ownsPreview

        val fullW = borrowedBitmap?.width ?: previewBitmap.width
        val fullH = borrowedBitmap?.height ?: previewBitmap.height

        _uiState.update {
            it.copy(
                isLoading = false,
                isRendering = false,
                hasImage = true,
                sourceUri = uri,
                sourceWidth = fullW,
                sourceHeight = fullH,
                previewSourceBitmap = previewBitmap,
                renderedPreviewBitmap = null,
                operations = emptyList(),
                redoStack = emptyList(),
                isComparingOriginal = false,
                message = null
            )
        }

        if (oldOwnsPreview && oldPreview != null && oldPreview !== previewBitmap && !oldPreview.isRecycled) {
            oldPreview.recycle()
        }
        if (oldRendered != null && !oldRendered.isRecycled) {
            oldRendered.recycle()
        }
    }

    fun selectTool(tool: MosaicTool) {
        val current = _uiState.value.toolSettings
        val sameTool = current.tool == tool
        updateToolSettings { it.copy(tool = tool) }
        _uiState.update { state ->
            state.copy(
                isParameterPanelExpanded = if (sameTool) !state.isParameterPanelExpanded else true
            )
        }
    }

    fun updateToolSettings(transform: (MosaicToolSettings) -> MosaicToolSettings) {
        val updated = transform(_uiState.value.toolSettings)
        _uiState.update { it.copy(toolSettings = updated) }
        saveSettingsJob?.cancel()
        saveSettingsJob = viewModelScope.launch {
            settingsManager.saveToolSettings(updated)
        }
    }

    fun setParameterPanelExpanded(expanded: Boolean) {
        _uiState.update { it.copy(isParameterPanelExpanded = expanded) }
    }

    fun setComparingOriginal(comparing: Boolean) {
        _uiState.update { it.copy(isComparingOriginal = comparing) }
    }

    fun setSaveOverride(override: MosaicSaveOverride) {
        _uiState.update { it.copy(saveOverride = override) }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(message = null) }
    }

    fun commitRectOperation(rect: NormalizedRect) {
        val norm = rect.normalized()
        if (!norm.isValid()) return
        val state = _uiState.value
        val settings = state.toolSettings
        val effect = settings.tool.toEffectOrNull() ?: return
        val preview = state.previewSourceBitmap ?: return

        val solidColor = if (effect == MosaicEffect.SOLID && settings.autoSampleColor) {
            renderer.sampleBorderColor(preview, norm)
        } else {
            settings.solidColorArgb
        }

        val op = MosaicOperation.RectOp(
            effect = effect,
            rect = norm,
            intensity = settings.currentIntensity(),
            cornerRadiusRatio = settings.cornerRadiusRatio,
            highlightMode = settings.highlightMode,
            solidColorArgb = solidColor,
            seed = settings.lowPolySeed
        )
        pushOperation(op)
    }

    fun commitBrushOperation(points: List<NormalizedPoint>) {
        if (points.isEmpty()) return
        val state = _uiState.value
        val settings = state.toolSettings

        if (settings.tool == MosaicTool.ERASER) {
            pushOperation(
                MosaicOperation.EraseBrushOp(
                    points = points,
                    brushWidthRatio = settings.brushWidthRatio
                )
            )
            return
        }

        val effect = settings.tool.toEffectOrNull() ?: return
        val preview = state.previewSourceBitmap ?: return

        val solidColor = if (effect == MosaicEffect.SOLID && settings.autoSampleColor) {
            val first = points.first()
            val pad = settings.brushWidthRatio * 0.6f
            renderer.sampleBorderColor(
                preview,
                NormalizedRect(first.x - pad, first.y - pad, first.x + pad, first.y + pad)
            )
        } else {
            settings.solidColorArgb
        }

        val op = MosaicOperation.BrushOp(
            effect = effect,
            points = points,
            brushWidthRatio = settings.brushWidthRatio,
            intensity = settings.currentIntensity(),
            highlightMode = settings.highlightMode,
            solidColorArgb = solidColor,
            seed = settings.lowPolySeed
        )
        pushOperation(op)
    }

    fun applyFullLowPoly() {
        val settings = _uiState.value.toolSettings
        if (!_uiState.value.hasImage) return
        val op = MosaicOperation.FullLowPolyOp(
            pointCount = settings.lowPolyCount,
            seed = settings.lowPolySeed
        )
        pushOperation(op)
    }

    fun undo() {
        val state = _uiState.value
        if (state.operations.isEmpty()) return
        val popped = state.operations.last()
        val updated = state.operations.dropLast(1)
        _uiState.update {
            it.copy(
                operations = updated,
                redoStack = it.redoStack + popped
            )
        }
        schedulePreviewRender(updated)
    }

    fun redo() {
        val state = _uiState.value
        if (state.redoStack.isEmpty()) return
        val restored = state.redoStack.last()
        val updated = state.operations + restored
        _uiState.update {
            it.copy(
                operations = updated,
                redoStack = it.redoStack.dropLast(1)
            )
        }
        schedulePreviewRender(updated)
    }

    fun clearAllOperations() {
        if (_uiState.value.operations.isEmpty()) return
        _uiState.update {
            it.copy(
                operations = emptyList(),
                redoStack = emptyList()
            )
        }
        schedulePreviewRender(emptyList())
    }

    @Suppress("TooGenericExceptionCaught") // Save boundary reports user-visible failure.
    fun saveToGallery() {
        val state = _uiState.value
        if (!state.hasImage || state.isSaving) return
        _uiState.update { it.copy(isSaving = true, message = null) }

        viewModelScope.launch {
            var exportBitmap: Bitmap? = null
            try {
                exportBitmap = renderFullResolutionBitmap()
                if (exportBitmap == null) {
                    _uiState.update { it.copy(isSaving = false, message = MosaicFeedback.SaveFailed) }
                    return@launch
                }
                val options = effectiveSaveOptions()
                val result = imageSaver.saveToGallery(
                    bitmap = exportBitmap,
                    options = options,
                    nameSuffix = "mosaic"
                )
                val feedback = when (result) {
                    is ImageSaveResult.Success -> MosaicFeedback.SaveSuccess
                    is ImageSaveResult.Failure -> MosaicFeedback.SaveFailed
                }
                _uiState.update { it.copy(isSaving = false, message = feedback) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logManager.error(TAG, "Failed to save mosaic image", e)
                _uiState.update { it.copy(isSaving = false, message = MosaicFeedback.SaveFailed) }
            } finally {
                if (exportBitmap != null && !exportBitmap.isRecycled) {
                    exportBitmap.recycle()
                }
            }
        }
    }

    @Suppress("TooGenericExceptionCaught") // Share boundary reports user-visible failure.
    fun shareResult(title: String) {
        val state = _uiState.value
        if (!state.hasImage || state.isSaving) return
        _uiState.update { it.copy(isSaving = true, message = null) }

        viewModelScope.launch {
            var exportBitmap: Bitmap? = null
            try {
                exportBitmap = renderFullResolutionBitmap()
                if (exportBitmap == null) {
                    _uiState.update { it.copy(isSaving = false, message = MosaicFeedback.ShareFailed) }
                    return@launch
                }
                val options = effectiveSaveOptions()
                val shared = imageSharer.shareBitmap(exportBitmap, options, title)
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        message = if (shared) null else MosaicFeedback.ShareFailed
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logManager.error(TAG, "Failed to share mosaic image", e)
                _uiState.update { it.copy(isSaving = false, message = MosaicFeedback.ShareFailed) }
            } finally {
                if (exportBitmap != null && !exportBitmap.isRecycled) {
                    exportBitmap.recycle()
                }
            }
        }
    }

    private suspend fun effectiveSaveOptions(): ImageSaveOptions {
        val override = _uiState.value.saveOverride
        return if (override.enabled && override.options != null) {
            override.options
        } else {
            imageSaver.loadOptions()
        }
    }

    private suspend fun renderFullResolutionBitmap(): Bitmap? = withContext(Dispatchers.Default) {
        val state = _uiState.value
        val ops = state.operations
        val borrowed = borrowedFullBitmap
        val uri = state.sourceUri

        val baseBitmap: Bitmap
        val ownsBase: Boolean
        when {
            borrowed != null && !borrowed.isRecycled -> {
                baseBitmap = borrowed
                ownsBase = false
            }

            uri != null -> {
                val decoded = withContext(Dispatchers.IO) {
                    imageLoader.loadFullResolutionBitmap(uri)
                } ?: return@withContext null
                baseBitmap = decoded
                ownsBase = true
            }

            state.previewSourceBitmap != null && !state.previewSourceBitmap.isRecycled -> {
                baseBitmap = state.previewSourceBitmap
                ownsBase = false
            }

            else -> return@withContext null
        }

        return@withContext try {
            renderer.render(source = baseBitmap, operations = ops, previewCache = null)
        } finally {
            if (ownsBase && !baseBitmap.isRecycled) {
                baseBitmap.recycle()
            }
        }
    }

    private fun pushOperation(op: MosaicOperation) {
        val updated = _uiState.value.operations + op
        _uiState.update {
            it.copy(
                operations = updated,
                redoStack = emptyList()
            )
        }
        schedulePreviewRender(updated)
    }

    private fun schedulePreviewRender(operations: List<MosaicOperation>) {
        val source = _uiState.value.previewSourceBitmap ?: return
        renderJob?.cancel()
        val version = ++renderVersion
        if (operations.isEmpty()) {
            val oldRendered = _uiState.value.renderedPreviewBitmap
            _uiState.update { it.copy(renderedPreviewBitmap = null, isRendering = false) }
            if (oldRendered != null && !oldRendered.isRecycled) {
                oldRendered.recycle()
            }
            return
        }

        _uiState.update { it.copy(isRendering = true) }
        renderJob = viewModelScope.launch {
            val rendered = withContext(Dispatchers.Default) {
                renderer.render(
                    source = source,
                    operations = operations,
                    previewCache = previewCache
                )
            }
            if (version != renderVersion) {
                if (!rendered.isRecycled) rendered.recycle()
                return@launch
            }
            val previous = _uiState.value.renderedPreviewBitmap
            _uiState.update {
                it.copy(
                    renderedPreviewBitmap = rendered,
                    isRendering = false
                )
            }
            if (previous != null && previous !== rendered && !previous.isRecycled) {
                previous.recycle()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        renderJob?.cancel()
        saveSettingsJob?.cancel()
        previewCache.clear()
        val rendered = _uiState.value.renderedPreviewBitmap
        if (rendered != null && !rendered.isRecycled) rendered.recycle()
        val preview = _uiState.value.previewSourceBitmap
        if (ownsPreviewSource && preview != null && !preview.isRecycled) preview.recycle()
        borrowedFullBitmap = null
    }

    private companion object {
        const val TAG = "MosaicViewModel"
    }
}
