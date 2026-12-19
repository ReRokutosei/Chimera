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

package com.rerokutosei.chimera.data.local

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.rerokutosei.chimera.data.model.OcrModelInfo
import com.rerokutosei.chimera.data.model.OcrSensitiveCategory
import com.rerokutosei.chimera.data.model.OcrSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID
import java.util.zip.ZipInputStream

private val Context.ocrDataStore: DataStore<Preferences> by preferencesDataStore(name = "ocr_settings")

sealed interface OcrImportResult {
    data class Success(val model: OcrModelInfo) : OcrImportResult
    data object MissingDetModel : OcrImportResult
    data object InvalidArchive : OcrImportResult
}

data class ResolvedOcrModelFiles(
    val info: OcrModelInfo,
    val detFile: File,
    val recFile: File?,
    val dicFile: File?
)

class OcrModelManager private constructor(private val context: Context) {

    companion object {
        const val MODELS_RELEASE_URL = "https://github.com/xushengfeng/eSearch-OCR/releases/tag/4.0.0"
        private const val MODELS_DIR_NAME = "ocr_models"
        private const val MAX_ENTRY_BYTES = 256L * 1024 * 1024
        private const val MAX_TOTAL_BYTES = 512L * 1024 * 1024
        private const val COPY_BUFFER_SIZE = 16 * 1024

        @SuppressLint("StaticFieldLeak")
        @Volatile
        private var INSTANCE: OcrModelManager? = null

        fun getInstance(context: Context): OcrModelManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: OcrModelManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val MODELS_JSON = stringPreferencesKey("ocr_models_json")
        val ACTIVE_MODEL_ID = stringPreferencesKey("ocr_active_model_id")
        val ENABLED_CATEGORIES = stringSetPreferencesKey("ocr_enabled_categories")
        val CUSTOM_KEYWORDS = stringPreferencesKey("ocr_custom_keywords")
    }

    val modelsFlow: Flow<List<OcrModelInfo>> = context.ocrDataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { prefs -> decodeModels(prefs[Keys.MODELS_JSON]) }

    val settingsFlow: Flow<OcrSettings> = context.ocrDataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { prefs ->
            val rawCategories = prefs[Keys.ENABLED_CATEGORIES]
            val categories = if (rawCategories == null) {
                OcrSettings.DEFAULT_ENABLED_CATEGORIES
            } else {
                rawCategories.mapNotNull { name ->
                    OcrSensitiveCategory.entries.firstOrNull { it.name == name }
                }.toSet()
            }
            OcrSettings(
                activeModelId = prefs[Keys.ACTIVE_MODEL_ID],
                enabledCategories = categories,
                customKeywords = prefs[Keys.CUSTOM_KEYWORDS].orEmpty()
            )
        }

    suspend fun importModelZip(uri: Uri): OcrImportResult = withContext(Dispatchers.IO) {
        val displayName = resolveDisplayName(uri)
            ?.removeSuffix(".zip")
            ?.removeSuffix(".ZIP")
            ?.takeIf { it.isNotBlank() }
            ?: "OCR Model"
        val modelId = UUID.randomUUID().toString().take(8)
        val rootDir = File(context.filesDir, MODELS_DIR_NAME).apply { mkdirs() }
        val targetDir = File(rootDir, modelId).apply { mkdirs() }

        try {
            val extractedFiles = extractZipSafely(uri, targetDir)
                ?: run {
                    targetDir.deleteRecursively()
                    return@withContext OcrImportResult.InvalidArchive
                }

            val detFile = extractedFiles.firstOrNull { file ->
                file.extension.equals("onnx", ignoreCase = true) &&
                    file.name.contains("det", ignoreCase = true)
            } ?: run {
                targetDir.deleteRecursively()
                return@withContext OcrImportResult.MissingDetModel
            }

            val recFile = extractedFiles.firstOrNull { file ->
                file.extension.equals("onnx", ignoreCase = true) &&
                    file.name.contains("rec", ignoreCase = true)
            }
            val dicFile = extractedFiles
                .filter { it.extension.equals("txt", ignoreCase = true) }
                .sortedByDescending { file ->
                    val lower = file.name.lowercase()
                    when {
                        lower.contains("dic") || lower.contains("dict") -> 2
                        lower.contains("key") -> 1
                        else -> 0
                    }
                }
                .firstOrNull()

            val sizeBytes = extractedFiles.sumOf { it.length() }
            val info = OcrModelInfo(
                id = modelId,
                name = displayName,
                detFileName = detFile.name,
                recFileName = recFile?.name,
                dicFileName = dicFile?.name,
                sizeBytes = sizeBytes
            )
            saveImportedModel(info)
            OcrImportResult.Success(info)
        } catch (_: IOException) {
            targetDir.deleteRecursively()
            OcrImportResult.InvalidArchive
        } catch (_: SecurityException) {
            targetDir.deleteRecursively()
            OcrImportResult.InvalidArchive
        } catch (_: IllegalArgumentException) {
            targetDir.deleteRecursively()
            OcrImportResult.InvalidArchive
        }
    }

    suspend fun setActiveModel(modelId: String) {
        context.ocrDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_MODEL_ID] = modelId
        }
    }

    suspend fun deleteModel(modelId: String) = withContext(Dispatchers.IO) {
        val current = modelsFlow.first()
        val updated = current.filterNot { it.id == modelId }
        val modelDir = File(File(context.filesDir, MODELS_DIR_NAME), modelId)
        if (modelDir.exists()) modelDir.deleteRecursively()
        context.ocrDataStore.edit { prefs ->
            prefs[Keys.MODELS_JSON] = json.encodeToString(updated)
            if (prefs[Keys.ACTIVE_MODEL_ID] == modelId) {
                val nextId = updated.firstOrNull()?.id
                if (nextId != null) prefs[Keys.ACTIVE_MODEL_ID] = nextId else prefs.remove(Keys.ACTIVE_MODEL_ID)
            }
        }
    }

    suspend fun updateSensitiveSettings(
        enabledCategories: Set<OcrSensitiveCategory>,
        customKeywords: String
    ) {
        context.ocrDataStore.edit { prefs ->
            prefs[Keys.ENABLED_CATEGORIES] = enabledCategories.map { it.name }.toSet()
            prefs[Keys.CUSTOM_KEYWORDS] = customKeywords
        }
    }

    suspend fun resolveActiveModelFiles(): ResolvedOcrModelFiles? = withContext(Dispatchers.IO) {
        val models = modelsFlow.first()
        val activeId = settingsFlow.first().activeModelId
        val selected = models.firstOrNull { it.id == activeId } ?: models.firstOrNull() ?: return@withContext null
        val dir = File(File(context.filesDir, MODELS_DIR_NAME), selected.id)
        val detFile = File(dir, selected.detFileName).takeIf { it.isFile } ?: return@withContext null
        val recFile = selected.recFileName?.let { File(dir, it) }?.takeIf { it.isFile }
        val dicFile = selected.dicFileName?.let { File(dir, it) }?.takeIf { it.isFile }
        ResolvedOcrModelFiles(selected, detFile, recFile, dicFile)
    }

    private suspend fun saveImportedModel(info: OcrModelInfo) {
        context.ocrDataStore.edit { prefs ->
            val current = decodeModels(prefs[Keys.MODELS_JSON])
            prefs[Keys.MODELS_JSON] = json.encodeToString(current + info)
            prefs[Keys.ACTIVE_MODEL_ID] = info.id
        }
    }

    private fun decodeModels(raw: String?): List<OcrModelInfo> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<OcrModelInfo>>(raw) }.getOrDefault(emptyList())
    }

    private fun extractZipSafely(uri: Uri, targetDir: File): List<File>? {
        val extracted = mutableListOf<File>()
        var totalWritten = 0L
        val buffer = ByteArray(COPY_BUFFER_SIZE)
        val stream = context.contentResolver.openInputStream(uri) ?: return null

        stream.use { input ->
            ZipInputStream(input).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    val fileName = if (!entry.isDirectory) File(entry.name).name else ""
                    if (fileName.isNotBlank() && isAllowedModelEntry(fileName)) {
                        val written = writeZipEntrySafely(zip, targetDir, fileName, buffer, totalWritten)
                            ?: return null
                        totalWritten = written.second
                        extracted.add(written.first)
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
        }
        return extracted.ifEmpty { null }
    }

    private fun writeZipEntrySafely(
        zip: ZipInputStream,
        targetDir: File,
        fileName: String,
        buffer: ByteArray,
        totalBefore: Long
    ): Pair<File, Long>? {
        val outFile = File(targetDir, fileName)
        if (!outFile.canonicalPath.startsWith(targetDir.canonicalPath + File.separator)) {
            return null
        }
        var entryWritten = 0L
        var totalWritten = totalBefore
        FileOutputStream(outFile).use { out ->
            while (true) {
                val read = zip.read(buffer)
                if (read <= 0) break
                entryWritten += read
                totalWritten += read
                if (entryWritten > MAX_ENTRY_BYTES || totalWritten > MAX_TOTAL_BYTES) {
                    return null
                }
                out.write(buffer, 0, read)
            }
        }
        return outFile to totalWritten
    }

    private fun isAllowedModelEntry(fileName: String): Boolean {
        val lower = fileName.lowercase()
        return lower.endsWith(".onnx") || lower.endsWith(".txt")
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
            }
        }.getOrNull()
    }
}
