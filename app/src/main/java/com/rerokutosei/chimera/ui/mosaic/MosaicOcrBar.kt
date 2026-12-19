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

import android.content.Intent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.rerokutosei.chimera.R
import com.rerokutosei.chimera.data.local.OcrModelManager
import com.rerokutosei.chimera.data.model.OcrDetectedBox
import com.rerokutosei.chimera.data.model.OcrErrorReason
import com.rerokutosei.chimera.data.model.OcrRunState

@Composable
fun MosaicOcrOverlayBar(
    ocrState: OcrRunState,
    onSelectSensitive: () -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onApplySelected: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (ocrState) {
        OcrRunState.Idle -> Unit
        OcrRunState.Detecting, is OcrRunState.Recognizing -> {
            val label = when (ocrState) {
                is OcrRunState.Recognizing -> stringResource(
                    R.string.ocr_recognizing_progress,
                    ocrState.current,
                    ocrState.total
                )
                else -> stringResource(R.string.ocr_detecting)
            }
            Surface(
                modifier = modifier.padding(12.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = label, style = MaterialTheme.typography.labelLarge)
                    IconButton(onClick = onCancel, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Close, stringResource(R.string.cancel), modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
        is OcrRunState.Ready -> {
            OcrReadyActionBar(
                boxes = ocrState.boxes,
                recognitionUsed = ocrState.recognitionUsed,
                onSelectSensitive = onSelectSensitive,
                onSelectAll = onSelectAll,
                onClearSelection = onClearSelection,
                onApplySelected = onApplySelected,
                onCancel = onCancel,
                modifier = modifier
            )
        }
        is OcrRunState.Error -> {
            val msg = when (ocrState.reason) {
                OcrErrorReason.NO_MODEL -> stringResource(R.string.ocr_no_model_hint)
                OcrErrorReason.MODEL_INVALID -> stringResource(R.string.ocr_error_model_invalid)
                OcrErrorReason.INFERENCE_FAILED -> stringResource(R.string.ocr_error_failed)
            }
            AlertDialog(
                onDismissRequest = onCancel,
                title = { Text(stringResource(R.string.ocr_error_title)) },
                text = { Text(msg) },
                confirmButton = {
                    Button(onClick = onCancel) { Text(stringResource(R.string.ok)) }
                }
            )
        }
    }
}

@Composable
private fun OcrReadyActionBar(
    boxes: List<OcrDetectedBox>,
    recognitionUsed: Boolean,
    onSelectSensitive: () -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onApplySelected: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedCount = boxes.count { it.isSelected }
    val sensitiveCount = boxes.count { it.isSensitive }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val summary = if (recognitionUsed) {
                    stringResource(R.string.ocr_summary_full, boxes.size, sensitiveCount)
                } else {
                    stringResource(R.string.ocr_summary_det_only, boxes.size)
                }
                Text(
                    text = summary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(onClick = onCancel, contentPadding = PaddingValues(horizontal = 8.dp)) {
                    Text(stringResource(R.string.cancel))
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (recognitionUsed) {
                    FilterChip(
                        selected = false,
                        onClick = onSelectSensitive,
                        label = { Text(stringResource(R.string.ocr_select_sensitive)) }
                    )
                }
                FilterChip(
                    selected = false,
                    onClick = onSelectAll,
                    label = { Text(stringResource(R.string.ocr_select_all)) }
                )
                FilledTonalButton(
                    onClick = onClearSelection,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(stringResource(R.string.ocr_clear_selection))
                }
                Button(
                    onClick = onApplySelected,
                    enabled = selectedCount > 0,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(stringResource(R.string.ocr_apply_count, selectedCount))
                }
            }
        }
    }
}

@Composable
fun MosaicOcrNoModelDialog(
    onImportZip: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ocr_no_model_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.ocr_no_model_dialog_desc),
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, OcrModelManager.MODELS_RELEASE_URL.toUri())
                        context.startActivity(intent)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.ocr_download_models))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
        confirmButton = {
            Button(onClick = onImportZip) {
                Icon(Icons.Rounded.FileUpload, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.ocr_import_zip))
            }
        }
    )
}
