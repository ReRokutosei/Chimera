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
import com.rerokutosei.chimera.data.model.EraseTarget
import com.rerokutosei.chimera.data.model.MosaicEffect
import com.rerokutosei.chimera.data.model.MosaicOperation
import com.rerokutosei.chimera.data.model.MosaicSaveOverride
import com.rerokutosei.chimera.data.model.MosaicShape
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
import com.rerokutosei.chimera.utils.mosaic.MosaicOperationSync
import com.rerokutosei.chimera.utils.mosaic.MosaicRenderCache
import com.rerokutosei.chimera.utils.mosaic.MosaicRenderer
import com.rerokutosei.chimera.utils.stitch.layout.FormatValidation
import com.rerokutosei.chimera.utils.stitch.layout.StitchLayoutCalculator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
    val undoStack: List<List<MosaicOperation>> = emptyList(),
    val redoStack: List<List<MosaicOperation>> = emptyList(),
    val selectedOpId: String? = null,
    val toolSettings: MosaicToolSettings = MosaicToolSettings(),
    val saveOverride: MosaicSaveOverride = MosaicSaveOverride(),
    val globalSaveOptions: ImageSaveOptions? = null,
    val isParameterPanelExpanded: Boolean = true,
    val isComparingOriginal: Boolean = false,
    val message: MosaicFeedback? = null
) {
    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
    val hasFullLowPoly: Boolean get() = operations.any { it is MosaicOperation.FullLowPolyOp }
    val hasHighlightOps: Boolean
        get() = operations.any {
            (it is MosaicOperation.RectOp && it.effect == MosaicEffect.HIGHLIGHT) ||
                (it is MosaicOperation.BrushOp && it.effect == MosaicEffect.HIGHLIGHT)
        }
    val selectedRectOp: MosaicOperation.RectOp?
        get() = operations.firstOrNull { it.id == selectedOpId } as? MosaicOperation.RectOp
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
    private val renderMutex = Mutex()
    private var renderJob: Job? = null
    @Volatile
    private var renderVersion = 0L
    @Volatile
    private var sourceVersion = 0L
    private var cachedSourceVersion = 0L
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
                previewBitmap = preview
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
                previewBitmap = preview
            )
        }
    }

    private fun replaceSource(
        uri: Uri?,
        borrowedBitmap: Bitmap?,
        previewBitmap: Bitmap
    ) {
        val jobToCancel = renderJob
        renderJob = null
        renderVersion++
        sourceVersion++
        borrowedFullBitmap = borrowedBitmap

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
                undoStack = emptyList(),
                redoStack = emptyList(),
                selectedOpId = null,
                isComparingOriginal = false,
                message = null
            )
        }

        // Wait for any in-flight render to exit before clearing the shared cache.
        // Previously exposed UI bitmaps are left to GC so Compose never draws a recycled Bitmap.
        viewModelScope.launch {
            jobToCancel?.cancelAndJoin()
            renderMutex.withLock {
                if (cachedSourceVersion != sourceVersion) {
                    previewCache.clear()
                    cachedSourceVersion = sourceVersion
                }
            }
        }
    }

    fun selectTool(tool: MosaicTool) {
        val current = _uiState.value
        val selectedRect = current.selectedRectOp
        val newEffect = tool.toEffectOrNull()
        if (selectedRect != null && newEffect != null) {
            val updatedRect = MosaicOperationSync.buildUpdatedEffectRect(
                selectedRect,
                newEffect,
                current.toolSettings,
                current.previewSourceBitmap,
                renderer
            )
            updateToolSettings { it.copy(tool = tool, shape = MosaicShape.RECT) }
            replaceRectOperation(updatedRect, recordUndo = true)
            _uiState.update { it.copy(isParameterPanelExpanded = true) }
            return
        }
        val sameTool = current.toolSettings.tool == tool
        updateToolSettings { it.copy(tool = tool) }
        _uiState.update { state ->
            state.copy(
                selectedOpId = if (tool == MosaicTool.ERASER) null else state.selectedOpId,
                isParameterPanelExpanded = if (sameTool) !state.isParameterPanelExpanded else true
            )
        }
    }

    fun selectRectOperation(opId: String?) {
        val state = _uiState.value
        if (opId == null) {
            _uiState.update { it.copy(selectedOpId = null) }
            return
        }
        val rectOp = state.operations.firstOrNull { it.id == opId } as? MosaicOperation.RectOp ?: return
        val synced = MosaicOperationSync.syncSettingsToRect(state.toolSettings, rectOp)
        _uiState.update {
            it.copy(
                selectedOpId = opId,
                toolSettings = synced,
                isParameterPanelExpanded = true
            )
        }
    }

    fun deleteSelectedOperation() {
        val state = _uiState.value
        val targetId = state.selectedOpId ?: return
        val updated = state.operations.filterNot { it.id == targetId }
        if (updated.size == state.operations.size) return
        commitOperations(updated, selectedOpId = null)
    }

    fun replaceRectOperation(
        updatedOp: MosaicOperation.RectOp,
        recordUndo: Boolean,
        previousSnapshot: List<MosaicOperation>? = null
    ) {
        val state = _uiState.value
        val idx = state.operations.indexOfFirst { it.id == updatedOp.id }
        if (idx < 0) return
        val preview = state.previewSourceBitmap
        val needsAutoSample = recordUndo &&
            updatedOp.effect == MosaicEffect.SOLID &&
            state.toolSettings.autoSampleColor
        val updatedList = state.operations.toMutableList().apply { set(idx, updatedOp) }
        if (recordUndo) {
            val baseSnapshot = previousSnapshot ?: state.operations
            _uiState.update {
                it.copy(
                    operations = updatedList,
                    undoStack = (it.undoStack + listOf(baseSnapshot)).takeLast(MAX_HISTORY),
                    redoStack = emptyList()
                )
            }
        } else {
            _uiState.update { it.copy(operations = updatedList) }
        }
        if (needsAutoSample && preview != null) {
            val targetVersion = sourceVersion
            viewModelScope.launch {
                val sampled = withContext(Dispatchers.Default) {
                    if (preview.isRecycled) updatedOp.solidColorArgb else renderer.sampleBorderColor(preview, updatedOp.rect)
                }
                if (targetVersion != sourceVersion) return@launch
                var nextOps: List<MosaicOperation>? = null
                _uiState.update { current ->
                    val targetIdx = current.operations.indexOfFirst { it.id == updatedOp.id }
                    val existing = current.operations.getOrNull(targetIdx) as? MosaicOperation.RectOp
                        ?: return@update current
                    if (
                        !current.toolSettings.autoSampleColor ||
                        existing.rect != updatedOp.rect ||
                        existing.effect != MosaicEffect.SOLID
                    ) {
                        return@update current
                    }
                    val patched = current.operations.toMutableList().apply {
                        set(targetIdx, existing.copy(solidColorArgb = sampled))
                    }
                    nextOps = patched
                    current.copy(operations = patched)
                }
                nextOps?.let { schedulePreviewRender(it) }
            }
        } else {
            schedulePreviewRender(updatedList)
        }
    }

    fun randomizeLowPolySeed() {
        val state = _uiState.value
        val nextSeed = state.toolSettings.lowPolySeed + 1
        updateToolSettings { it.copy(lowPolySeed = nextSeed) }

        val selectedRect = state.selectedRectOp
        if (selectedRect != null && selectedRect.effect == MosaicEffect.LOW_POLY) {
            replaceRectOperation(selectedRect.copy(seed = nextSeed), recordUndo = true)
            return
        }
        val lastFullIndex = state.operations.indexOfLast { it is MosaicOperation.FullLowPolyOp }
        if (lastFullIndex >= 0) {
            val existing = state.operations[lastFullIndex] as MosaicOperation.FullLowPolyOp
            val updated = state.operations.toMutableList().apply {
                set(lastFullIndex, existing.copy(seed = nextSeed))
            }
            commitOperations(updated, selectedOpId = state.selectedOpId)
        }
    }

    fun updateToolSettings(transform: (MosaicToolSettings) -> MosaicToolSettings) {
        val state = _uiState.value
        val updated = transform(state.toolSettings)
        val highlightBackdropChanged =
            updated.highlightMode != state.toolSettings.highlightMode ||
                updated.highlightDimAlpha != state.toolSettings.highlightDimAlpha

        var opsToRender: List<MosaicOperation>? = null
        var nextOperations = state.operations

        if (highlightBackdropChanged && state.hasHighlightOps) {
            val syncedOps = nextOperations.map { op ->
                when (op) {
                    is MosaicOperation.RectOp -> if (op.effect == MosaicEffect.HIGHLIGHT) {
                        op.copy(
                            highlightMode = updated.highlightMode,
                            intensity = updated.highlightDimAlpha
                        )
                    } else {
                        op
                    }

                    is MosaicOperation.BrushOp -> if (op.effect == MosaicEffect.HIGHLIGHT) {
                        op.copy(
                            highlightMode = updated.highlightMode,
                            intensity = updated.highlightDimAlpha
                        )
                    } else {
                        op
                    }

                    else -> op
                }
            }
            if (syncedOps != nextOperations) {
                nextOperations = syncedOps
                opsToRender = syncedOps
            }
        }

        val selectedRect = state.selectedRectOp
        if (selectedRect != null) {
            val currentSelected = nextOperations.firstOrNull { it.id == selectedRect.id } as? MosaicOperation.RectOp
                ?: selectedRect
            val syncedRect = MosaicOperationSync.applySettingsToSelectedRect(
                currentSelected,
                updated,
                state.previewSourceBitmap,
                renderer
            )
            if (syncedRect != currentSelected) {
                nextOperations = nextOperations.toMutableList().apply {
                    val idx = indexOfFirst { it.id == syncedRect.id }
                    if (idx >= 0) set(idx, syncedRect)
                }
                opsToRender = nextOperations
            }
        }

        _uiState.update { it.copy(toolSettings = updated, operations = nextOperations) }
        saveSettingsJob?.cancel()
        saveSettingsJob = viewModelScope.launch {
            settingsManager.saveToolSettings(updated)
        }
        opsToRender?.let { schedulePreviewRender(it) }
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

    fun commitRectOperations(rects: List<NormalizedRect>, autoSelectSingle: Boolean = false) {
        if (rects.isEmpty()) return
        val state = _uiState.value
        val newOps = rects.mapNotNull { rect ->
            val norm = rect.normalized()
            if (norm.isValid()) {
                MosaicOperationSync.createRectOp(norm, state.toolSettings, state.previewSourceBitmap, renderer)
            } else {
                null
            }
        }
        if (newOps.isEmpty()) return
        val selectedId = if (autoSelectSingle && newOps.size == 1) newOps.first().id else null
        commitOperations(state.operations + newOps, selectedOpId = selectedId)
    }

    fun commitBrushOperation(points: List<NormalizedPoint>) {
        if (points.isEmpty()) return
        val state = _uiState.value
        val settings = state.toolSettings

        if (settings.tool == MosaicTool.ERASER) {
            val target = if (state.hasHighlightOps) settings.eraseTarget else EraseTarget.REDACTION
            commitOperations(
                state.operations + MosaicOperation.EraseBrushOp(
                    points = points,
                    brushWidthRatio = settings.brushWidthRatio,
                    target = target
                ),
                selectedOpId = null
            )
            return
        }

        val effect = settings.tool.toEffectOrNull() ?: return
        val preview = state.previewSourceBitmap ?: return

        if (effect == MosaicEffect.SOLID && settings.autoSampleColor) {
            val targetVersion = sourceVersion
            val first = points.first()
            val pad = settings.brushWidthRatio * 0.6f
            val sampleRect = NormalizedRect(first.x - pad, first.y - pad, first.x + pad, first.y + pad)
            viewModelScope.launch {
                val solidColor = withContext(Dispatchers.Default) {
                    if (preview.isRecycled) settings.solidColorArgb else renderer.sampleBorderColor(preview, sampleRect)
                }
                if (targetVersion != sourceVersion) return@launch
                val op = MosaicOperation.BrushOp(
                    effect = effect,
                    points = points,
                    brushWidthRatio = settings.brushWidthRatio,
                    intensity = settings.currentIntensity(),
                    highlightMode = settings.highlightMode,
                    solidColorArgb = solidColor,
                    seed = settings.lowPolySeed
                )
                commitOperations(_uiState.value.operations + op, selectedOpId = null)
            }
            return
        }

        val op = MosaicOperation.BrushOp(
            effect = effect,
            points = points,
            brushWidthRatio = settings.brushWidthRatio,
            intensity = settings.currentIntensity(),
            highlightMode = settings.highlightMode,
            solidColorArgb = settings.solidColorArgb,
            seed = settings.lowPolySeed
        )
        commitOperations(state.operations + op, selectedOpId = null)
    }

    fun applyFullLowPoly() {
        val state = _uiState.value
        if (!state.hasImage) return
        val op = MosaicOperation.FullLowPolyOp(
            pointCount = state.toolSettings.lowPolyCount,
            seed = state.toolSettings.lowPolySeed
        )
        commitOperations(state.operations + op, selectedOpId = null)
    }

    fun undo() {
        val state = _uiState.value
        if (state.undoStack.isEmpty()) return
        val previous = state.undoStack.last()
        val keepSelected = state.selectedOpId?.takeIf { id -> previous.any { it.id == id } }
        _uiState.update {
            it.copy(
                operations = previous,
                undoStack = it.undoStack.dropLast(1),
                redoStack = it.redoStack + listOf(it.operations),
                selectedOpId = keepSelected
            )
        }
        schedulePreviewRender(previous)
    }

    fun redo() {
        val state = _uiState.value
        if (state.redoStack.isEmpty()) return
        val restored = state.redoStack.last()
        val keepSelected = state.selectedOpId?.takeIf { id -> restored.any { it.id == id } }
        _uiState.update {
            it.copy(
                operations = restored,
                undoStack = (it.undoStack + listOf(it.operations)).takeLast(MAX_HISTORY),
                redoStack = it.redoStack.dropLast(1),
                selectedOpId = keepSelected
            )
        }
        schedulePreviewRender(restored)
    }

    fun clearAllOperations() {
        if (_uiState.value.operations.isEmpty()) return
        commitOperations(emptyList(), selectedOpId = null)
    }

    @Suppress("TooGenericExceptionCaught") // Export boundary reports user-visible failure.
    fun exportResult(shareTitle: String? = null) {
        val state = _uiState.value
        if (!state.hasImage || state.isSaving) return
        _uiState.update { it.copy(isSaving = true, message = null) }

        viewModelScope.launch {
            var exportBitmap: Bitmap? = null
            try {
                exportBitmap = renderFullResolutionBitmap()
                if (exportBitmap == null) {
                    val fail = if (shareTitle != null) MosaicFeedback.ShareFailed else MosaicFeedback.SaveFailed
                    _uiState.update { it.copy(isSaving = false, message = fail) }
                    return@launch
                }
                val override = _uiState.value.saveOverride
                val options = if (override.enabled && override.options != null) {
                    override.options
                } else {
                    imageSaver.loadOptions()
                }
                val validation = StitchLayoutCalculator.validateFormat(
                    width = exportBitmap.width.toLong(),
                    height = exportBitmap.height.toLong(),
                    format = options.format
                )
                if (validation is FormatValidation.ExceedsLimit) {
                    logManager.warn(
                        TAG,
                        "导出尺寸 ${validation.width}x${validation.height} 超过 ${validation.format.displayName} 上限 ${validation.limit}"
                    )
                    val fail = if (shareTitle != null) MosaicFeedback.ShareFailed else MosaicFeedback.SaveFailed
                    _uiState.update { it.copy(isSaving = false, message = fail) }
                    return@launch
                }
                val feedback = if (shareTitle != null) {
                    val shared = imageSharer.shareBitmap(exportBitmap, options, shareTitle)
                    if (shared) null else MosaicFeedback.ShareFailed
                } else {
                    when (imageSaver.saveToGallery(exportBitmap, options, nameSuffix = "mosaic")) {
                        is ImageSaveResult.Success -> MosaicFeedback.SaveSuccess
                        is ImageSaveResult.Failure -> MosaicFeedback.SaveFailed
                    }
                }
                _uiState.update { it.copy(isSaving = false, message = feedback) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logManager.error(TAG, "Failed to export mosaic image", e)
                val fail = if (shareTitle != null) MosaicFeedback.ShareFailed else MosaicFeedback.SaveFailed
                _uiState.update { it.copy(isSaving = false, message = fail) }
            } finally {
                if (exportBitmap != null && !exportBitmap.isRecycled) {
                    exportBitmap.recycle()
                }
            }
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

    private fun commitOperations(updated: List<MosaicOperation>, selectedOpId: String?) {
        _uiState.update {
            it.copy(
                operations = updated,
                undoStack = (it.undoStack + listOf(it.operations)).takeLast(MAX_HISTORY),
                redoStack = emptyList(),
                selectedOpId = selectedOpId
            )
        }
        schedulePreviewRender(updated)
    }

    private fun schedulePreviewRender(operations: List<MosaicOperation>) {
        val source = _uiState.value.previewSourceBitmap ?: return
        renderJob?.cancel()
        val version = ++renderVersion
        if (operations.isEmpty()) {
            _uiState.update { it.copy(renderedPreviewBitmap = null, isRendering = false) }
            return
        }

        val targetSourceVersion = sourceVersion
        _uiState.update { it.copy(isRendering = true) }
        renderJob = viewModelScope.launch {
            val rendered = withContext(Dispatchers.Default) {
                renderMutex.withLock {
                    if (!isActive || version != renderVersion || source.isRecycled) {
                        return@withLock null
                    }
                    if (cachedSourceVersion != targetSourceVersion) {
                        previewCache.clear()
                        cachedSourceVersion = targetSourceVersion
                    }
                    renderer.render(
                        source = source,
                        operations = operations,
                        previewCache = previewCache,
                        isCancelled = { !isActive }
                    )
                }
            }
            if (rendered == null) {
                if (version == renderVersion) {
                    _uiState.update { it.copy(isRendering = false) }
                }
                return@launch
            }
            if (version != renderVersion) {
                if (!rendered.isRecycled) rendered.recycle()
                return@launch
            }
            _uiState.update {
                it.copy(
                    renderedPreviewBitmap = rendered,
                    isRendering = false
                )
            }
        }
    }

    override fun onCleared() {
        renderJob?.cancel()
        saveSettingsJob?.cancel()
        if (renderMutex.tryLock()) {
            try {
                previewCache.clear(recycle = true)
            } finally {
                renderMutex.unlock()
            }
        } else {
            previewCache.clear(recycle = false)
        }
        borrowedFullBitmap = null
        super.onCleared()
    }

    private companion object {
        const val TAG = "MosaicViewModel"
        const val MAX_HISTORY = 60
    }
}
