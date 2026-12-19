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

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rerokutosei.chimera.R
import com.rerokutosei.chimera.data.local.ImageSettingsManager
import com.rerokutosei.chimera.data.local.OcrImportResult
import com.rerokutosei.chimera.data.model.MosaicCanvasEditCallbacks
import com.rerokutosei.chimera.data.model.MosaicControlsCallbacks
import com.rerokutosei.chimera.data.model.MosaicSaveOverride
import com.rerokutosei.chimera.data.model.MosaicToolSettings
import com.rerokutosei.chimera.data.model.OcrRunState
import com.rerokutosei.chimera.ui.main.EmbeddedPickerDialog
import com.rerokutosei.chimera.ui.settings.getThumbShape
import com.rerokutosei.chimera.ui.theme.SpacingColorPickerDialog
import com.rerokutosei.chimera.utils.common.ToastUtil
import com.rerokutosei.chimera.utils.image.ImageSaveOptions
import com.rerokutosei.chimera.utils.stitch.layout.OutputImageFormat
import com.t8rin.fancyslider.fancy.FancySlider
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class MosaicTopBarActions(
    val onBackClick: () -> Unit,
    val onUndo: () -> Unit,
    val onRedo: () -> Unit,
    val onCompareChanged: (Boolean) -> Unit,
    val onShare: () -> Unit,
    val onSave: () -> Unit,
    val onPickImage: () -> Unit,
    val onClearAll: () -> Unit,
    val onOpenFormatDialog: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MosaicScreen(
    viewModel: MosaicViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ocrViewModel: MosaicOcrViewModel = viewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val ocrState by ocrViewModel.runState.collectAsStateWithLifecycle()
    val showNoModelDialog by ocrViewModel.showNoModelDialog.collectAsStateWithLifecycle()
    val imageSettingsManager = remember { ImageSettingsManager.getInstance(context) }
    val useSafPicker by imageSettingsManager.getUseSafPickerFlow()
        .collectAsStateWithLifecycle(initialValue = false)
    val useEmbeddedPicker by imageSettingsManager.getUseEmbeddedPickerFlow()
        .collectAsStateWithLifecycle(initialValue = false)
    val sliderThumbShape by imageSettingsManager.getSliderThumbShapeFlow()
        .collectAsStateWithLifecycle(initialValue = 0)

    val windowInfo = LocalWindowInfo.current
    val density = LocalDensity.current
    val isWideWorkstation = with(density) { windowInfo.containerSize.width.toDp() } >= 840.dp

    var showEmbeddedPicker by remember { mutableStateOf(false) }
    var showColorPicker by remember { mutableStateOf(false) }
    var showFormatDialog by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    val shareTitle = stringResource(R.string.mosaic_share_title)
    val ocrImportOk = stringResource(R.string.ocr_import_success)
    val ocrImportMissingDet = stringResource(R.string.ocr_import_missing_det)
    val ocrImportInvalid = stringResource(R.string.ocr_import_invalid)

    val ocrImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = ocrViewModel.importModelAndRun(uri, uiState.previewSourceBitmap)
            val msg = when (result) {
                is OcrImportResult.Success -> ocrImportOk
                OcrImportResult.MissingDetModel -> ocrImportMissingDet
                OcrImportResult.InvalidArchive -> ocrImportInvalid
            }
            ToastUtil.showShort(context, msg)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) viewModel.loadFromUri(uri)
    }
    val safPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) viewModel.loadFromUri(uri)
    }
    val launchPicker: () -> Unit = {
        when {
            useEmbeddedPicker -> showEmbeddedPicker = true
            useSafPicker -> safPicker.launch(arrayOf("image/*"))
            else -> photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }

    val ocrBoxes = (ocrState as? OcrRunState.Ready)?.boxes.orEmpty()
    val callbacks = rememberMosaicCallbacks(viewModel) { showColorPicker = true }
    val canvasCallbacks = remember(viewModel, ocrViewModel, ocrBoxes) {
        MosaicCanvasEditCallbacks(
            onCommitRect = { rect -> viewModel.commitRectOperations(listOf(rect), autoSelectSingle = true) },
            onCommitBrush = viewModel::commitBrushOperation,
            onSelectOp = viewModel::selectRectOperation,
            onUpdateSelectedRect = viewModel::replaceRectOperation,
            onCanvasTapEmpty = { viewModel.setParameterPanelExpanded(false) },
            ocrBoxes = ocrBoxes,
            onToggleOcrBox = ocrViewModel::toggleBox
        )
    }
    val topBarActions = remember(viewModel, onBackClick, shareTitle, launchPicker) {
        MosaicTopBarActions(
            onBackClick = onBackClick,
            onUndo = viewModel::undo,
            onRedo = viewModel::redo,
            onCompareChanged = viewModel::setComparingOriginal,
            onShare = { viewModel.exportResult(shareTitle) },
            onSave = { viewModel.exportResult(null) },
            onPickImage = launchPicker,
            onClearAll = viewModel::clearAllOperations,
            onOpenFormatDialog = { showFormatDialog = true }
        )
    }

    if (showNoModelDialog) {
        MosaicOcrNoModelDialog(
            onImportZip = { ocrImportLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
            onDismiss = ocrViewModel::dismissNoModelDialog
        )
    }

    MosaicDialogsHost(
        uiState = uiState,
        sliderThumbShape = sliderThumbShape,
        showEmbeddedPicker = showEmbeddedPicker,
        showColorPicker = showColorPicker,
        showFormatDialog = showFormatDialog,
        onDismissEmbeddedPicker = { showEmbeddedPicker = false },
        onDismissColorPicker = { showColorPicker = false },
        onDismissFormatDialog = { showFormatDialog = false },
        onImagePicked = viewModel::loadFromUri,
        onColorPicked = { color -> viewModel.updateToolSettings { it.copy(solidColorArgb = color, autoSampleColor = false) } },
        onOverrideApplied = viewModel::setSaveOverride,
        onClearFeedback = viewModel::clearFeedback
    )

    Column(modifier = modifier.fillMaxSize()) {
        MosaicTopBar(
            uiState = uiState,
            showOverflowMenu = showOverflowMenu,
            onOverflowMenuChange = { showOverflowMenu = it },
            actions = topBarActions
        )

        val previewBitmap = uiState.previewSourceBitmap
        MosaicEditorBody(
            previewBitmap = previewBitmap,
            uiState = uiState,
            ocrState = ocrState,
            isWideWorkstation = isWideWorkstation,
            sliderThumbShape = sliderThumbShape,
            callbacks = callbacks,
            canvasCallbacks = canvasCallbacks,
            onPickImage = launchPicker,
            onRunOcr = {
                val bmp = viewModel.uiState.value.previewSourceBitmap
                if (bmp != null && !bmp.isRecycled) ocrViewModel.startOcr(bmp)
            },
            onSelectSensitive = ocrViewModel::selectSensitiveOnly,
            onSelectAll = ocrViewModel::selectAll,
            onClearSelection = ocrViewModel::clearSelection,
            onApplyOcr = { viewModel.commitRectOperations(ocrViewModel.consumeSelectedRects()) },
            onCancelOcr = ocrViewModel::cancelAndClear,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
@Suppress("LongParameterList") // Body groups editor layout branches cleanly outside MosaicScreen.
private fun MosaicEditorBody(
    previewBitmap: android.graphics.Bitmap?,
    uiState: MosaicUiState,
    ocrState: OcrRunState,
    isWideWorkstation: Boolean,
    sliderThumbShape: Int,
    callbacks: MosaicControlsCallbacks,
    canvasCallbacks: MosaicCanvasEditCallbacks,
    onPickImage: () -> Unit,
    onRunOcr: () -> Unit,
    onSelectSensitive: () -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onApplyOcr: () -> Unit,
    onCancelOcr: () -> Unit,
    modifier: Modifier = Modifier
) {
    when {
        !uiState.hasImage || previewBitmap == null -> MosaicEmptyState(
            isLoading = uiState.isLoading,
            onPickImage = onPickImage,
            modifier = modifier
        )
        isWideWorkstation -> Row(modifier = modifier.fillMaxWidth()) {
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                MosaicCanvas(
                    sourceBitmap = previewBitmap,
                    renderedBitmap = uiState.renderedPreviewBitmap,
                    operations = uiState.operations,
                    selectedOpId = uiState.selectedOpId,
                    isComparingOriginal = uiState.isComparingOriginal,
                    isRendering = uiState.isRendering,
                    toolSettings = uiState.toolSettings,
                    callbacks = canvasCallbacks.copy(onCanvasTapEmpty = {}),
                    modifier = Modifier.fillMaxSize()
                )
                MosaicOcrOverlayBar(
                    ocrState = ocrState,
                    onSelectSensitive = onSelectSensitive,
                    onSelectAll = onSelectAll,
                    onClearSelection = onClearSelection,
                    onApplySelected = onApplyOcr,
                    onCancel = onCancelOcr,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
            MosaicWideSideControls(
                settings = uiState.toolSettings,
                sliderThumbShape = sliderThumbShape,
                hasSelectedOp = uiState.selectedOpId != null,
                onRunOcr = onRunOcr,
                callbacks = callbacks,
                modifier = Modifier.width(320.dp).fillMaxHeight()
            )
        }
        else -> Column(modifier = modifier.fillMaxWidth()) {
            MosaicCanvas(
                sourceBitmap = previewBitmap,
                renderedBitmap = uiState.renderedPreviewBitmap,
                operations = uiState.operations,
                selectedOpId = uiState.selectedOpId,
                isComparingOriginal = uiState.isComparingOriginal,
                isRendering = uiState.isRendering,
                toolSettings = uiState.toolSettings,
                callbacks = canvasCallbacks,
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
            if (ocrState !is OcrRunState.Idle) {
                MosaicOcrOverlayBar(
                    ocrState = ocrState,
                    onSelectSensitive = onSelectSensitive,
                    onSelectAll = onSelectAll,
                    onClearSelection = onClearSelection,
                    onApplySelected = onApplyOcr,
                    onCancel = onCancelOcr
                )
            } else {
                MosaicCompactBottomControls(
                    settings = uiState.toolSettings,
                    isPanelExpanded = uiState.isParameterPanelExpanded,
                    sliderThumbShape = sliderThumbShape,
                    hasSelectedOp = uiState.selectedOpId != null,
                    onRunOcr = onRunOcr,
                    callbacks = callbacks
                )
            }
        }
    }
}

@Composable
private fun rememberMosaicCallbacks(
    viewModel: MosaicViewModel,
    onOpenColorPicker: () -> Unit
): MosaicControlsCallbacks = remember(viewModel, onOpenColorPicker) {
    MosaicControlsCallbacks(
        onSelectTool = viewModel::selectTool,
        onSelectShape = { shape -> viewModel.updateToolSettings { it.copy(shape = shape) } },
        onBlockSizeChange = { v ->
            viewModel.updateToolSettings {
                it.copy(mosaicBlockSize = v.coerceIn(MosaicToolSettings.MIN_MOSAIC_BLOCK, MosaicToolSettings.MAX_MOSAIC_BLOCK))
            }
        },
        onBlurRadiusChange = { v ->
            viewModel.updateToolSettings {
                it.copy(blurRadius = v.coerceIn(MosaicToolSettings.MIN_BLUR_RADIUS, MosaicToolSettings.MAX_BLUR_RADIUS))
            }
        },
        onLowPolyCountChange = { v ->
            viewModel.updateToolSettings {
                it.copy(lowPolyCount = v.coerceIn(MosaicToolSettings.MIN_LOW_POLY_COUNT, MosaicToolSettings.MAX_LOW_POLY_COUNT))
            }
        },
        onRandomizeLowPoly = viewModel::randomizeLowPolySeed,
        onApplyFullLowPoly = viewModel::applyFullLowPoly,
        onCornerRadiusChange = { v ->
            viewModel.updateToolSettings {
                it.copy(cornerRadiusRatio = v.coerceIn(0f, MosaicToolSettings.MAX_CORNER_RADIUS_RATIO))
            }
        },
        onBrushWidthChange = { v ->
            viewModel.updateToolSettings {
                it.copy(brushWidthRatio = v.coerceIn(MosaicToolSettings.MIN_BRUSH_WIDTH_RATIO, MosaicToolSettings.MAX_BRUSH_WIDTH_RATIO))
            }
        },
        onHighlightModeChange = { mode -> viewModel.updateToolSettings { it.copy(highlightMode = mode) } },
        onHighlightDimAlphaChange = { v ->
            viewModel.updateToolSettings {
                it.copy(highlightDimAlpha = v.coerceIn(MosaicToolSettings.MIN_HIGHLIGHT_DIM_ALPHA, MosaicToolSettings.MAX_HIGHLIGHT_DIM_ALPHA))
            }
        },
        onAutoSampleChange = { enabled -> viewModel.updateToolSettings { it.copy(autoSampleColor = enabled) } },
        onOpenColorPicker = onOpenColorPicker,
        onDeleteSelected = viewModel::deleteSelectedOperation
    )
}

@Composable
@Suppress("LongParameterList") // Dialog host groups modal flags cleanly outside MosaicScreen.
private fun MosaicDialogsHost(
    uiState: MosaicUiState,
    sliderThumbShape: Int,
    showEmbeddedPicker: Boolean,
    showColorPicker: Boolean,
    showFormatDialog: Boolean,
    onDismissEmbeddedPicker: () -> Unit,
    onDismissColorPicker: () -> Unit,
    onDismissFormatDialog: () -> Unit,
    onImagePicked: (Uri) -> Unit,
    onColorPicked: (Int) -> Unit,
    onOverrideApplied: (MosaicSaveOverride) -> Unit,
    onClearFeedback: () -> Unit
) {
    val saveResultTitle = stringResource(R.string.save_result)
    val shareFailedTitle = stringResource(R.string.mosaic_share_failed_title)
    val loadFailedTitle = stringResource(R.string.mosaic_load_failed_title)
    val saveSuccessText = stringResource(R.string.image_saved_to_album)
    val saveFailedText = stringResource(R.string.save_failed)
    val shareFailedText = stringResource(R.string.share_failed)
    val loadFailedText = stringResource(R.string.mosaic_load_failed)

    if (showEmbeddedPicker) {
        EmbeddedPickerDialog(
            onImagesSelected = { uris ->
                uris.firstOrNull()?.let(onImagePicked)
                onDismissEmbeddedPicker()
            },
            onDismiss = onDismissEmbeddedPicker
        )
    }

    if (showColorPicker) {
        SpacingColorPickerDialog(
            initialColor = Color(uiState.toolSettings.solidColorArgb),
            onColorSelected = { color -> onColorPicked(color.toArgb()) },
            onDismissRequest = onDismissColorPicker
        )
    }

    if (showFormatDialog) {
        MosaicOutputOverrideDialog(
            globalOptions = uiState.globalSaveOptions,
            currentOverride = uiState.saveOverride,
            sliderThumbShape = sliderThumbShape,
            onApply = { override ->
                onOverrideApplied(override)
                onDismissFormatDialog()
            },
            onDismiss = onDismissFormatDialog
        )
    }

    val feedbackContent = when (uiState.message) {
        MosaicFeedback.SaveSuccess -> saveResultTitle to saveSuccessText
        MosaicFeedback.SaveFailed -> saveResultTitle to saveFailedText
        MosaicFeedback.ShareFailed -> shareFailedTitle to shareFailedText
        MosaicFeedback.LoadFailed -> loadFailedTitle to loadFailedText
        null -> null
    }
    if (feedbackContent != null) {
        AlertDialog(
            onDismissRequest = onClearFeedback,
            title = { Text(feedbackContent.first) },
            text = { Text(feedbackContent.second) },
            confirmButton = {
                Button(onClick = onClearFeedback) { Text(stringResource(R.string.ok)) }
            }
        )
    }
}

@Composable
private fun MosaicTopBar(
    uiState: MosaicUiState,
    showOverflowMenu: Boolean,
    onOverflowMenuChange: (Boolean) -> Unit,
    actions: MosaicTopBarActions
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, tonalElevation = 1.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = actions.onBackClick) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
            }
            Text(
                text = stringResource(R.string.mosaic_mode),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            if (uiState.hasImage) {
                IconButton(onClick = actions.onUndo, enabled = uiState.canUndo && !uiState.isSaving) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, stringResource(R.string.mosaic_undo))
                }
                IconButton(onClick = actions.onRedo, enabled = uiState.canRedo && !uiState.isSaving) {
                    Icon(Icons.AutoMirrored.Rounded.Redo, stringResource(R.string.mosaic_redo))
                }
                Box(
                    modifier = Modifier.size(40.dp).pointerInput(Unit) {
                        detectTapGestures(onPress = {
                            actions.onCompareChanged(true)
                            tryAwaitRelease()
                            actions.onCompareChanged(false)
                        })
                    },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Visibility,
                        contentDescription = stringResource(R.string.mosaic_compare),
                        tint = if (uiState.isComparingOriginal) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                IconButton(onClick = actions.onPickImage, enabled = !uiState.isSaving) {
                    Icon(Icons.Rounded.AddPhotoAlternate, stringResource(R.string.mosaic_change_image))
                }
                IconButton(onClick = actions.onSave, enabled = !uiState.isSaving) {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Save, stringResource(R.string.save))
                    }
                }
                Box {
                    IconButton(onClick = { onOverflowMenuChange(true) }) {
                        Icon(Icons.Rounded.MoreVert, stringResource(R.string.mosaic_more))
                    }
                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { onOverflowMenuChange(false) },
                        shape = RoundedCornerShape(20.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        tonalElevation = 2.dp,
                        shadowElevation = 2.dp
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.share), style = MaterialTheme.typography.bodyMedium) },
                            leadingIcon = { Icon(Icons.Rounded.Share, null, modifier = Modifier.size(20.dp)) },
                            enabled = !uiState.isSaving,
                            onClick = { onOverflowMenuChange(false); actions.onShare() }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.mosaic_output_override), style = MaterialTheme.typography.bodyMedium) },
                            leadingIcon = { Icon(Icons.Rounded.Tune, null, modifier = Modifier.size(20.dp)) },
                            onClick = { onOverflowMenuChange(false); actions.onOpenFormatDialog() }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.mosaic_clear_all), style = MaterialTheme.typography.bodyMedium) },
                            leadingIcon = { Icon(Icons.Rounded.DeleteSweep, null, modifier = Modifier.size(20.dp)) },
                            enabled = uiState.canUndo,
                            onClick = { onOverflowMenuChange(false); actions.onClearAll() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MosaicEmptyState(
    isLoading: Boolean,
    onPickImage: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator()
        } else {
            Surface(
                modifier = Modifier.size(80.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        modifier = Modifier.size(36.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
            Button(onClick = onPickImage, shape = CircleShape) {
                Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.mosaic_pick_image))
            }
        }
    }
}

@Composable
private fun MosaicOutputOverrideDialog(
    globalOptions: ImageSaveOptions?,
    currentOverride: MosaicSaveOverride,
    sliderThumbShape: Int,
    onApply: (MosaicSaveOverride) -> Unit,
    onDismiss: () -> Unit
) {
    val defaultFormat = currentOverride.options?.format ?: globalOptions?.format ?: OutputImageFormat.JPEG
    val defaultQuality = currentOverride.options?.quality ?: globalOptions?.quality ?: 90
    var useOverride by remember { mutableStateOf(currentOverride.enabled) }
    var selectedFormat by remember { mutableStateOf(defaultFormat) }
    var quality by remember { mutableIntStateOf(defaultQuality.coerceIn(1, 100)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.mosaic_output_override)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.mosaic_output_override_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutputImageFormat.entries.forEach { format ->
                        FilterChip(
                            selected = useOverride && selectedFormat == format,
                            onClick = { useOverride = true; selectedFormat = format },
                            label = { Text(format.name) }
                        )
                    }
                }
                if (useOverride && selectedFormat != OutputImageFormat.PNG) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(stringResource(R.string.output_quality), style = MaterialTheme.typography.labelMedium)
                            Text(
                                text = "$quality%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        FancySlider(
                            value = quality.toFloat(),
                            onValueChange = { quality = it.roundToInt().coerceIn(1, 100) },
                            valueRange = 1f..100f,
                            modifier = Modifier.fillMaxWidth(),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.secondary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)
                            ),
                            thumbShape = getThumbShape(sliderThumbShape),
                            drawContainer = false
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = { onApply(MosaicSaveOverride(enabled = false, options = null)) }) {
                Text(stringResource(R.string.mosaic_follow_global))
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val result = if (useOverride) {
                        MosaicSaveOverride(true, ImageSaveOptions(selectedFormat, quality))
                    } else {
                        MosaicSaveOverride(false, null)
                    }
                    onApply(result)
                }
            ) {
                Text(stringResource(R.string.confirm))
            }
        }
    )
}
