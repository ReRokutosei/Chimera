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

import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rerokutosei.chimera.R
import com.rerokutosei.chimera.domain.error.SplitFailure
import com.rerokutosei.chimera.domain.error.SaveFailure
import com.rerokutosei.chimera.domain.error.StitchFailure
import com.rerokutosei.chimera.ui.stitch.StitchState
import com.rerokutosei.chimera.utils.common.LogManager
import com.rerokutosei.chimera.utils.common.ToastUtil
import com.rerokutosei.chimera.utils.image.BitmapLoader
import com.rerokutosei.chimera.utils.image.ImageSaveResult
import com.rerokutosei.chimera.utils.image.ImageSaver
import com.rerokutosei.chimera.utils.image.ImageSharer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile

private const val LOG_TAIL_MAX_BYTES = 128L * 1024L

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ImageViewerScreen(
    modifier: Modifier = Modifier,
    viewModel: ImageViewerViewModel = viewModel(),
    stitchState: StitchState = StitchState.Idle,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val logManager = LogManager.getInstance(context)
    val imageSaver = remember { ImageSaver(context) }
    val imageSharer = remember { ImageSharer(context) }
    val coroutineScope = rememberCoroutineScope()
    val bitmapLoader = remember { BitmapLoader(context) }

    val isCutMode by viewModel.isCutMode.collectAsStateWithLifecycle()
    val cutImageUris by viewModel.cutImageUris.collectAsStateWithLifecycle()
    val cutGridCols by viewModel.cutGridCols.collectAsStateWithLifecycle()
    val cutGridRows by viewModel.cutGridRows.collectAsStateWithLifecycle()
    val currentCutIndex by viewModel.currentCutIndex.collectAsStateWithLifecycle()
    val cutSaveState by viewModel.cutSaveState.collectAsStateWithLifecycle()
    val previewSource =
        (stitchState as? StitchState.Success)?.let { PreviewSource.FromBitmap(it.result) }
    val errorMessage =
        (stitchState as? StitchState.Error)?.failure?.let { stitchFailureMessage(it) }
    val isProcessing = stitchState is StitchState.Processing

    var isSaving by remember { mutableStateOf(false) }
    var saveMessage by remember { mutableStateOf<String?>(null) }
    val shareText = stringResource(R.string.share_stitched_image)
    val shareFailedText = stringResource(R.string.share_failed)
    val saveSuccessText = stringResource(R.string.image_saved_to_album)
    val saveFailedText = stringResource(R.string.save_failed)

    // 切割模式：加载当前页面图片
    val cutBitmaps = remember(cutImageUris) {
        mutableStateOf<Map<Int, android.graphics.Bitmap>>(emptyMap())
    }

    if (isCutMode && cutImageUris.isNotEmpty()) {
        val pagerState = rememberPagerState(
            initialPage = currentCutIndex.coerceIn(cutImageUris.indices),
            pageCount = { cutImageUris.size }
        )

        DisposableEffect(cutBitmaps) {
            onDispose {
                bitmapLoader.recycleBitmaps(cutBitmaps.value.values.toList())
                cutBitmaps.value = emptyMap()
            }
        }

        LaunchedEffect(pagerState.currentPage, cutImageUris) {
            val idx = pagerState.currentPage
            if (idx !in cutImageUris.indices) return@LaunchedEffect
            viewModel.setCurrentCutIndex(idx)
            val retainedIndices = (idx - 1..idx + 1).filter { it in cutImageUris.indices }.toSet()
            val retainedBitmaps = cutBitmaps.value.filterKeys { it in retainedIndices }
            val evictedBitmaps =
                cutBitmaps.value.filterKeys { it !in retainedIndices }.values.toList()
            cutBitmaps.value = retainedBitmaps
            bitmapLoader.recycleBitmaps(
                evictedBitmaps
            )

            if (!cutBitmaps.value.containsKey(idx)) {
                val bitmap = withContext(Dispatchers.IO + NonCancellable) {
                    bitmapLoader.loadBitmapFromUri(cutImageUris[idx])
                }
                var transferred = false
                try {
                    currentCoroutineContext().ensureActive()
                    if (bitmap != null) {
                        cutBitmaps.value = cutBitmaps.value + (idx to bitmap)
                        transferred = true
                    }
                } finally {
                    if (bitmap != null && !transferred) {
                        bitmapLoader.recycleBitmaps(listOf(bitmap))
                    }
                }
            }
        }

        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Text(
                text = stringResource(R.string.splitting_result),
                style = MaterialTheme.typography.headlineMedium
            )

            Spacer(modifier = Modifier.height(16.dp))

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                val bitmap = cutBitmaps.value[page]
                if (bitmap != null) {
                    ImageResultPreviewer(
                        source = PreviewSource.FromBitmapWithGrid(bitmap, cutGridCols, cutGridRows),
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    ContainedLoadingIndicator()
                }
            }

            // 页码指示器
            if (cutImageUris.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1} / ${cutImageUris.size}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            val cutSaveMessage = when (val state = cutSaveState) {
                SplitSaveState.Idle, SplitSaveState.Saving -> null
                is SplitSaveState.Success -> when {
                    cutGridCols == 2 && cutGridRows == 2 -> stringResource(R.string.split_completed_4)
                    cutGridCols == 3 && cutGridRows == 3 -> stringResource(R.string.split_completed_9)
                    cutGridRows == 1 -> stringResource(R.string.split_completed_x)
                    else -> stringResource(R.string.split_completed_generic)
                }

                is SplitSaveState.Failure -> cutSaveIssueMessage(state.issue)
            }
            cutSaveMessage?.let {
                SaveResultDialog(it, viewModel::clearCutSaveState)
            }

            var pendingBatchSaveAction by remember { mutableStateOf<Pair<Int, () -> Unit>?>(null) }
            pendingBatchSaveAction?.let { (count, action) ->
                LargeBatchSaveConfirmDialog(
                    count = count,
                    onConfirm = {
                        pendingBatchSaveAction = null
                        action()
                    },
                    onDismiss = { pendingBatchSaveAction = null }
                )
            }

            val perImageSlices = cutGridCols * cutGridRows
            val triggerSaveCurrent: (Int) -> Unit = { page ->
                if (perImageSlices > com.rerokutosei.chimera.data.model.SplitConfig.WARNING_TOTAL_SLICES) {
                    pendingBatchSaveAction = perImageSlices to { viewModel.saveCurrentCutImage(page) }
                } else {
                    viewModel.saveCurrentCutImage(page)
                }
            }
            val triggerSaveAll: () -> Unit = {
                val totalSlices = perImageSlices * cutImageUris.size
                if (totalSlices > com.rerokutosei.chimera.data.model.SplitConfig.WARNING_TOTAL_SLICES) {
                    pendingBatchSaveAction = totalSlices to { viewModel.saveAllCutImages() }
                } else {
                    viewModel.saveAllCutImages()
                }
            }

            // 切割模式：显示 上一张、保存此图切片(主色)、全部切图保存(次色)、下一张 按钮组合
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (cutImageUris.size > 1) {
                    FilledTonalButton(
                        onClick = {
                            if (pagerState.currentPage > 0) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            }
                        },
                        enabled = pagerState.currentPage > 0 && cutSaveState !is SplitSaveState.Saving,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_ms_arrow_back),
                            contentDescription = stringResource(R.string.prev_image),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // 主色按钮：保存此图切片
                    Button(
                        onClick = { triggerSaveCurrent(pagerState.currentPage) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        enabled = cutSaveState !is SplitSaveState.Saving,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        if (cutSaveState is SplitSaveState.Saving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(imageVector = ImageVector.vectorResource(R.drawable.ic_ms_save), contentDescription = null)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (cutSaveState is SplitSaveState.Saving) {
                                stringResource(R.string.saving)
                            } else {
                                stringResource(R.string.save_current_slices)
                            }
                        )
                    }

                    // 次级按钮：全部切图保存
                    FilledTonalButton(
                        onClick = triggerSaveAll,
                        enabled = cutSaveState !is SplitSaveState.Saving,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(stringResource(R.string.save_all_slices))
                    }

                    FilledTonalButton(
                        onClick = {
                            if (pagerState.currentPage < cutImageUris.size - 1) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            }
                        },
                        enabled = pagerState.currentPage < cutImageUris.size - 1 && cutSaveState !is SplitSaveState.Saving,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_ms_arrow_forward),
                            contentDescription = stringResource(R.string.next_image),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    Button(
                        onClick = { triggerSaveCurrent(0) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        enabled = cutSaveState !is SplitSaveState.Saving,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
                    ) {
                        if (cutSaveState is SplitSaveState.Saving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(imageVector = ImageVector.vectorResource(R.drawable.ic_ms_save), contentDescription = null)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (cutSaveState is SplitSaveState.Saving) {
                                stringResource(R.string.saving)
                            } else {
                                stringResource(R.string.save_slices)
                            }
                        )
                    }
                }
            }
        }
    } else {
        // 原始拼接模式
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            StitchResultHeader(
                enabled = !isProcessing && previewSource != null,
                onShareClick = {
                    val source = previewSource
                    if (source is PreviewSource.FromBitmap) {
                        coroutineScope.launch {
                            if (!imageSharer.shareBitmap(source.bitmap, shareText)) {
                                saveMessage = shareFailedText
                            }
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            errorMessage?.let {
                ErrorDialog(it, onBackClick, context)
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (isProcessing) {
                    logManager.debug("ImageViewerScreen", "显示处理中状态")
                    ContainedLoadingIndicator()
                } else if (previewSource != null) {
                    logManager.debug("ImageViewerScreen", "显示预览, source: $previewSource")
                    ImageResultPreviewer(
                        source = previewSource,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (errorMessage == null) {
                    Text(stringResource(R.string.no_valid_result))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            saveMessage?.let {
                SaveResultDialog(it) { saveMessage = null }
            }

            ActionButtons(
                previewSource = previewSource,
                isProcessing = isProcessing,
                isSaving = isSaving,
                onSaveClick = { source ->
                    isSaving = true
                    coroutineScope.launch {
                        try {
                            when (source) {
                                is PreviewSource.FromBitmap -> {
                                    saveMessage = when (imageSaver.saveToGallery(source.bitmap)) {
                                        is ImageSaveResult.Success -> saveSuccessText
                                        is ImageSaveResult.Failure -> saveFailedText
                                    }
                                }

                                else -> {}
                            }
                        } finally {
                            isSaving = false
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun stitchFailureMessage(failure: StitchFailure): String = when (failure) {
    StitchFailure.NoImages -> stringResource(R.string.stitch_error_no_images)
    StitchFailure.DecodeFailed -> stringResource(R.string.stitch_error_decode_failed)
    is StitchFailure.MetadataUnavailable -> stringResource(R.string.stitch_error_metadata_unavailable)
    is StitchFailure.ResultTooLarge -> stringResource(R.string.stitch_error_result_too_large)
    is StitchFailure.AllocationFailed -> stringResource(R.string.stitch_error_allocation_failed)
    is StitchFailure.Unexpected -> stringResource(R.string.stitch_error_unexpected)
}

@Composable
internal fun cutSaveIssueMessage(issue: CutSaveIssue): String = when (issue) {
    is CutSaveIssue.Cut -> when (issue.failure) {
        SplitFailure.NoImages -> stringResource(R.string.split_error_no_images)
        SplitFailure.DecodeFailed -> stringResource(R.string.split_error_decode_failed)
        SplitFailure.InvalidGrid -> stringResource(R.string.split_error_invalid_grid)
        is SplitFailure.SplitFailed -> stringResource(R.string.split_error_split_failed)
        is SplitFailure.Unexpected -> stringResource(R.string.split_error_unexpected)
    }

    is CutSaveIssue.Save -> when (issue.failure) {
        SaveFailure.StorageUnavailable -> stringResource(R.string.save_error_storage_unavailable)
        SaveFailure.EncodingFailed -> stringResource(R.string.save_error_encoding_failed)
        is SaveFailure.WriteFailed -> stringResource(R.string.save_error_write_failed)
        is SaveFailure.Unexpected -> stringResource(R.string.save_error_unexpected)
    }
}

@Composable
private fun ErrorDialog(errorMessage: String, onBackClick: () -> Unit, context: Context) {
    val coroutineScope = rememberCoroutineScope()
    var showLogContent by remember { mutableStateOf(false) }
    var logContent by remember { mutableStateOf("") }
    var isLogDisplayed by remember { mutableStateOf(false) }
    val logContentLabel = stringResource(R.string.log_content)
    val logFileNotExistText = stringResource(R.string.log_file_not_exist)
    val logReadFailedPrefix = stringResource(R.string.failed_to_read_log_file, "")
    val logCopiedText = stringResource(R.string.log_copied)

    androidx.compose.material3.AlertDialog(
        onDismissRequest = {},
        title = { Text(stringResource(R.string.stitching_failed)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(errorMessage)
                if (showLogContent) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = logContentLabel + logContent,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Button(onClick = onBackClick) { Text(stringResource(R.string.back)) }
                Spacer(modifier = Modifier.height(8.dp))
                Button(onClick = {
                    if (!isLogDisplayed) {
                        val logManager = LogManager.getInstance(context)
                        coroutineScope.launch {
                            logContent = withContext(Dispatchers.IO) {
                                val logFile = logManager.getLogFile()
                                if (logFile.exists()) {
                                    try {
                                        filterCurrentSessionLogs(readLogTail(logFile))
                                    } catch (e: IOException) {
                                        "$logReadFailedPrefix${e.message.orEmpty()}"
                                    }
                                } else {
                                    logFileNotExistText
                                }
                            }
                            showLogContent = true
                            isLogDisplayed = true
                        }
                    } else {
                        val clipboard =
                            context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        val clip = android.content.ClipData.newPlainText(
                            logContentLabel,
                            logContent
                        )
                        clipboard.setPrimaryClip(clip)
                        ToastUtil.showShort(context, logCopiedText)
                    }
                }) {
                    Text(
                        if (isLogDisplayed) stringResource(R.string.copy_log) else stringResource(
                            R.string.view_log
                        )
                    )
                }
            }
        }
    )
}

@Composable
internal fun SaveResultDialog(message: String, onDismiss: () -> Unit) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.save_result)) },
        text = { Text(message) },
        confirmButton = { Button(onClick = onDismiss) { Text(stringResource(R.string.ok)) } }
    )
}

@Composable
internal fun LargeBatchSaveConfirmDialog(
    count: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.split_confirm_save_title)) },
        text = { Text(stringResource(R.string.split_confirm_save_message, count)) },
        dismissButton = {
            FilledTonalButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text(stringResource(R.string.split_confirm_save_action))
            }
        }
    )
}

@Composable
private fun StitchResultHeader(
    enabled: Boolean,
    onShareClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.stitching_result),
            style = MaterialTheme.typography.headlineMedium
        )
        IconButton(
            onClick = onShareClick,
            enabled = enabled
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.ic_ms_share),
                contentDescription = stringResource(R.string.share)
            )
        }
    }
}

@Composable
private fun ActionButtons(
    previewSource: PreviewSource?,
    isProcessing: Boolean,
    isSaving: Boolean,
    onSaveClick: (PreviewSource) -> Unit
) {
    val mosaicNavigator = com.rerokutosei.chimera.ui.mosaic.LocalMosaicNavigator.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilledTonalButton(
            onClick = {
                val bmp = (previewSource as? PreviewSource.FromBitmap)?.bitmap
                if (bmp != null) mosaicNavigator.openWithBitmap(bmp)
            },
            enabled = !isProcessing && previewSource is PreviewSource.FromBitmap
        ) {
            Icon(imageVector = ImageVector.vectorResource(R.drawable.ic_ms_blur_on), contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.mosaic_mode))
        }

        Button(
            onClick = { previewSource?.let(onSaveClick) },
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            enabled = !isProcessing && !isSaving && previewSource != null
        ) {
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Icon(imageVector = ImageVector.vectorResource(R.drawable.ic_ms_save), contentDescription = null)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (isSaving) stringResource(R.string.saving) else stringResource(R.string.save))
        }
    }
}

private fun readLogTail(logFile: File, maxBytes: Long = LOG_TAIL_MAX_BYTES): String {
    RandomAccessFile(logFile, "r").use { raf ->
        val fileLength = raf.length()
        if (fileLength <= 0L) return ""
        val bytesToRead = minOf(fileLength, maxBytes).toInt()
        val startOffset = fileLength - bytesToRead
        raf.seek(startOffset)
        val buffer = ByteArray(bytesToRead)
        raf.readFully(buffer)
        val raw = String(buffer, Charsets.UTF_8)
        return if (startOffset > 0L) {
            val firstNewline = raw.indexOf('\n')
            if (firstNewline in 0 until raw.length - 1) {
                raw.substring(firstNewline + 1)
            } else {
                raw
            }
        } else {
            raw
        }
    }
}

private fun filterCurrentSessionLogs(fullLogContent: String): String {
    val lines = fullLogContent.lines()
    val filteredLogs = mutableListOf<String>()
    var startIndex = -1
    for (i in lines.indices.reversed()) {
        if (lines[i].contains("开始拼接图片")) {
            startIndex = i
            break
        }
    }
    if (startIndex != -1) {
        val actualStartIndex = (startIndex - 5).coerceAtLeast(0)
        for (i in actualStartIndex until lines.size) {
            filteredLogs.add(lines[i])
        }
    } else {
        val start = (lines.size - 100).coerceAtLeast(0)
        for (i in start until lines.size) {
            filteredLogs.add(lines[i])
        }
    }
    return filteredLogs.joinToString("\n")
}
