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

package com.rerokutosei.chimera.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rerokutosei.chimera.R
import com.rerokutosei.chimera.data.local.OcrImportResult
import com.rerokutosei.chimera.data.local.OcrModelManager
import com.rerokutosei.chimera.data.model.OcrModelInfo
import com.rerokutosei.chimera.data.model.OcrSensitiveCategory
import com.rerokutosei.chimera.data.model.OcrSettings
import com.rerokutosei.chimera.utils.common.ToastUtil
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun OcrModelSettingsSection(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val manager = remember { OcrModelManager.getInstance(context) }
    val models by manager.modelsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val settings by manager.settingsFlow.collectAsStateWithLifecycle(initialValue = OcrSettings())
    var showSheet by remember { mutableStateOf(false) }

    val activeModel = remember(models, settings.activeModelId) {
        models.firstOrNull { it.id == settings.activeModelId } ?: models.firstOrNull()
    }
    val statusText = if (activeModel != null) {
        stringResource(R.string.ocr_status_active, activeModel.name)
    } else {
        stringResource(R.string.ocr_status_none)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.DocumentScanner,
                contentDescription = null,
                modifier = Modifier.padding(end = 8.dp)
            )
            Text(
                text = stringResource(R.string.ocr_settings_section),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        }

        ListItem(
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showSheet = true },
            supportingContent = {
                Text(
                    text = "${stringResource(R.string.ocr_settings_subtitle)}\n$statusText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            trailingContent = {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null
                )
            }
        ) {
            Text(
                text = stringResource(R.string.ocr_settings_section),
                style = MaterialTheme.typography.bodyLarge
            )
        }

        HorizontalDivider(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            thickness = DividerDefaults.Thickness,
            color = DividerDefaults.color.copy(alpha = 0.5f)
        )
    }

    if (showSheet) {
        OcrModelSettingsSheet(
            manager = manager,
            models = models,
            settings = settings,
            onDismiss = { showSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OcrModelSettingsSheet(
    manager: OcrModelManager,
    models: List<OcrModelInfo>,
    settings: OcrSettings,
    onDismiss: () -> Unit
) {
    val bottomSheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = bottomSheetState
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.ocr_settings_section)) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.back)
                            )
                        }
                    }
                )
            }
        ) { paddingValues ->
            OcrModelSettingsContent(
                manager = manager,
                models = models,
                settings = settings,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .verticalScroll(rememberScrollState())
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OcrModelSettingsContent(
    manager: OcrModelManager,
    models: List<OcrModelInfo>,
    settings: OcrSettings,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isImporting by remember { mutableStateOf(false) }

    val importOkText = stringResource(R.string.ocr_import_success)
    val importMissingDetText = stringResource(R.string.ocr_import_missing_det)
    val importInvalidText = stringResource(R.string.ocr_import_invalid)

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        isImporting = true
        scope.launch {
            val result = manager.importModelZip(uri)
            isImporting = false
            val msg = when (result) {
                is OcrImportResult.Success -> importOkText
                OcrImportResult.MissingDetModel -> importMissingDetText
                OcrImportResult.InvalidArchive -> importInvalidText
            }
            ToastUtil.showShort(context, msg)
        }
    }

    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.ocr_settings_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = { importLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                enabled = !isImporting,
                modifier = Modifier.weight(1f)
            ) {
                if (isImporting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.FileUpload, null, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.ocr_import_zip))
            }
            OutlinedButton(
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, OcrModelManager.MODELS_RELEASE_URL.toUri())
                    context.startActivity(intent)
                }
            ) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.ocr_download_models))
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (models.isEmpty()) {
            Text(
                text = stringResource(R.string.ocr_no_model_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                models.forEach { model ->
                    OcrModelItemCard(
                        model = model,
                        isActive = settings.activeModelId == model.id ||
                            (settings.activeModelId == null && models.firstOrNull()?.id == model.id),
                        onSelect = { scope.launch { manager.setActiveModel(model.id) } },
                        onDelete = { scope.launch { manager.deleteModel(model.id) } }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        OcrSensitiveRulesEditor(
            settings = settings,
            onUpdate = { updatedCategories, keywords ->
                scope.launch {
                    manager.updateSensitiveSettings(updatedCategories, keywords)
                }
            }
        )
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OcrSensitiveRulesEditor(
    settings: OcrSettings,
    onUpdate: (Set<OcrSensitiveCategory>, String) -> Unit
) {
    Text(
        text = stringResource(R.string.ocr_sensitive_rules),
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium
    )
    Spacer(modifier = Modifier.height(6.dp))

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        OcrSensitiveCategory.entries.forEach { category ->
            val selected = category in settings.enabledCategories
            FilterChip(
                selected = selected,
                onClick = {
                    val updated = if (selected) {
                        settings.enabledCategories - category
                    } else {
                        settings.enabledCategories + category
                    }
                    onUpdate(updated, settings.customKeywords)
                },
                label = { Text(stringResource(categoryLabelRes(category))) }
            )
        }
    }

    if (OcrSensitiveCategory.CUSTOM_KEYWORD in settings.enabledCategories) {
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = settings.customKeywords,
            onValueChange = { kw -> onUpdate(settings.enabledCategories, kw) },
            label = { Text(stringResource(R.string.ocr_custom_keywords_label)) },
            placeholder = { Text(stringResource(R.string.ocr_custom_keywords_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun OcrModelItemCard(
    model: OcrModelInfo,
    isActive: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    val sizeMb = String.format(Locale.US, "%.1f MB", model.sizeBytes / (1024f * 1024f))
    val modeLabel = if (model.supportsRecognition) {
        stringResource(R.string.ocr_mode_det_rec)
    } else {
        stringResource(R.string.ocr_mode_det_only)
    }
    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(14.dp),
        color = if (isActive) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isActive) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = model.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "$modeLabel  $sizeMb",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.ocr_delete_model),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

private fun categoryLabelRes(category: OcrSensitiveCategory): Int = when (category) {
    OcrSensitiveCategory.PHONE -> R.string.ocr_cat_phone
    OcrSensitiveCategory.ID_CARD -> R.string.ocr_cat_id_card
    OcrSensitiveCategory.EMAIL -> R.string.ocr_cat_email
    OcrSensitiveCategory.BANK_CARD -> R.string.ocr_cat_bank_card
    OcrSensitiveCategory.URL_IP -> R.string.ocr_cat_url_ip
    OcrSensitiveCategory.LONG_NUMBER -> R.string.ocr_cat_long_number
    OcrSensitiveCategory.CUSTOM_KEYWORD -> R.string.ocr_cat_custom
}
