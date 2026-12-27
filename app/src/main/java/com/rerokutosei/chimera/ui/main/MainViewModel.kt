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

package com.rerokutosei.chimera.ui.main

import android.app.Application
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.exifinterface.media.ExifInterface
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rerokutosei.chimera.R
import com.rerokutosei.chimera.data.local.ImageSettingsManager
import com.rerokutosei.chimera.data.local.StitchSettingsManager
import com.rerokutosei.chimera.data.model.SplitConfig
import com.rerokutosei.chimera.data.model.ImageInfo
import com.rerokutosei.chimera.data.repository.ImageRepository
import com.rerokutosei.chimera.utils.common.LogManager
import com.rerokutosei.chimera.utils.image.BitmapLoader
import com.rerokutosei.chimera.utils.image.EstimateResolution
import com.rerokutosei.chimera.utils.image.ResolutionMemoryRisk
import com.rerokutosei.chimera.utils.image.ResolutionValidationResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val imageRepository = ImageRepository.getInstance(application)
    private val stitchSettingsManager = StitchSettingsManager.getInstance(application)
    private val imageSettingsManager = ImageSettingsManager.getInstance(application)
    private val bitmapLoader = BitmapLoader(application)
    private val estimateResolution = EstimateResolution(bitmapLoader)
    private val logManager = LogManager.getInstance(application)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()
    private val _pendingStitchUris = MutableStateFlow<List<Uri>>(emptyList())
    val pendingStitchUris: StateFlow<List<Uri>> = _pendingStitchUris.asStateFlow()
    private val _pendingMosaicBitmap = MutableStateFlow<android.graphics.Bitmap?>(null)
    val pendingMosaicBitmap: StateFlow<android.graphics.Bitmap?> = _pendingMosaicBitmap.asStateFlow()
    private val _pendingMosaicUri = MutableStateFlow<Uri?>(null)
    val pendingMosaicUri: StateFlow<Uri?> = _pendingMosaicUri.asStateFlow()
    private val _isDataLoaded = MutableStateFlow(false)
    val isDataLoaded: StateFlow<Boolean> = _isDataLoaded.asStateFlow()
    private val _resolutionValidationState =
        MutableStateFlow<ResolutionValidationState>(ResolutionValidationState.NotNeeded)
    val resolutionValidationState: StateFlow<ResolutionValidationState> =
        _resolutionValidationState.asStateFlow()
    private val _showResolutionErrorToast = MutableStateFlow<String?>(null)
    val showResolutionErrorToast: StateFlow<String?> = _showResolutionErrorToast.asStateFlow()
    private val _showSettingsInCanvas = MutableStateFlow(false)
    private var imageSelectionVersion = 0L
    private var sortJob: Job? = null
    val showSettingsInCanvas: StateFlow<Boolean> = _showSettingsInCanvas.asStateFlow()
    private var resolutionValidationJob: Job? = null
    private var resolutionValidationVersion: Long = 0

    fun setShowSettingsInCanvas(show: Boolean) {
        _showSettingsInCanvas.value = show
    }

    init {
        loadSettings()
    }

    private fun loadSettings() {
        viewModelScope.launch {
            val stitchMode = stitchSettingsManager.getStitchModeFlow().first()
            val overlayMode = stitchSettingsManager.getOverlayModeFlow().first()
            val overlayArea = stitchSettingsManager.getOverlayAreaFlow().first()
            val widthScale = stitchSettingsManager.getWidthScaleFlow().first()
            val imageSpacing = stitchSettingsManager.getImageSpacingFlow().first()
            val imageSpacingColor = stitchSettingsManager.getImageSpacingColorFlow().first()
            val cutConfig = stitchSettingsManager.getCutConfigFlow().first()
            val autoClearImages = imageSettingsManager.getAutoClearImagesFlow().first()

            _uiState.value = _uiState.value.copy(
                stitchMode = stitchMode,
                overlayMode = overlayMode,
                overlayArea = overlayArea,
                widthScale = widthScale,
                imageSpacing = imageSpacing,
                imageSpacingColor = imageSpacingColor,
                cutConfig = cutConfig,
                autoClearImages = autoClearImages
            )

            _isDataLoaded.value = true

            listenToSettingsChanges()
        }
    }

    /**
     * 监听设置变化以触发尺寸验证
     */
    private fun listenToSettingsChanges() {
        viewModelScope.launch {
            imageSettingsManager.getOutputImageFormatFlow().collectLatest {
                validateResolution()
            }
        }
        viewModelScope.launch {
            stitchSettingsManager.getImageSpacingColorFlow().collectLatest { color ->
                _uiState.value = _uiState.value.copy(imageSpacingColor = color)
            }
        }
    }

    fun selectImages(uris: List<Uri>, isFromEmbeddedPicker: Boolean = false) {
        imageSelectionVersion++
        sortJob?.cancel()
        viewModelScope.launch {
            setImagePreviewLoading(true)
            try {
                val imageInfos = uris.map { uri ->
                    imageRepository.getImageInfo(uri)
                }
                // 追加新选择的图片到现有列表
                val currentImages = _uiState.value.selectedImages.toMutableList()
                // 过滤掉已存在的图片
                val newImages = imageInfos.filter { newImage ->
                    currentImages.none { existingImage ->
                        existingImage.uri == newImage.uri
                    }
                }
                // 经测试，PhotoPicker (`PickMultipleVisualMedia`) 不保证返回URI的顺序
                // 当用户快速选择大量图片时，返回的列表顺序可能是混乱的
                // 这是一个已知的平台问题，但谷歌官方一直没有修复
                // 相关问题链接: https://issuetracker.google.com/issues/264215151
                //
                // 当前的 `reversed()` 方法是一个"权宜之计"。它在某些情况下（例如，选择少量图片时）
                // 碰巧能得到正确的顺序，但并不可靠。当选择大量图片时，顺序问题会再次出现。
                // 对于Embedded Picker，图片顺序是正确的，不需要反转
                // 对于PhotoPicker和其他选择器，需要反转
                val imagesToAdd = if (isFromEmbeddedPicker) newImages else newImages.reversed()
                currentImages.addAll(0, imagesToAdd)
                _uiState.value = _uiState.value.copy(selectedImages = currentImages)

                if (newImages.isNotEmpty()) {
                    setToastMessage(
                        getApplication<Application>().resources.getQuantityString(
                            R.plurals.images_selected,
                            newImages.size,
                            newImages.size
                        )
                    )
                }

                validateResolution()
            } finally {
                setImagePreviewLoading(false)
            }
        }
    }

    fun setPendingStitchUris(uris: List<Uri>) {
        _pendingStitchUris.value = uris
    }

    /**
     * Stores a borrowed reference to a stitched bitmap while navigating to the Mosaic screen.
     * Caller keeps ownership and must not recycle the bitmap while Mosaic is open.
     */
    fun setPendingMosaicBitmap(bitmap: android.graphics.Bitmap?) {
        _pendingMosaicBitmap.value = bitmap
    }

    fun consumePendingMosaicBitmap(): android.graphics.Bitmap? {
        val bmp = _pendingMosaicBitmap.value
        _pendingMosaicBitmap.value = null
        return bmp
    }

    fun setPendingMosaicUri(uri: Uri?) {
        _pendingMosaicUri.value = uri
    }

    fun consumePendingMosaicUri(): Uri? {
        val uri = _pendingMosaicUri.value
        _pendingMosaicUri.value = null
        return uri
    }


    fun removeImage(imageInfo: ImageInfo) {
        imageSelectionVersion++
        sortJob?.cancel()
        val currentImages = _uiState.value.selectedImages.toMutableList()
        currentImages.remove(imageInfo)
        _uiState.value = _uiState.value.copy(selectedImages = currentImages)

        validateResolution()
    }

    fun clearImages() {
        imageSelectionVersion++
        sortJob?.cancel()
        _uiState.value = _uiState.value.copy(selectedImages = emptyList())

        validateResolution()
    }


    fun updateStitchMode(mode: StitchMode) {
        _uiState.value = _uiState.value.copy(stitchMode = mode)
        viewModelScope.launch {
            stitchSettingsManager.setStitchMode(mode)
        }

        validateResolution()
    }

    fun updateOverlayMode(mode: OverlayMode) {
        _uiState.value = _uiState.value.copy(overlayMode = mode)
        viewModelScope.launch {
            stitchSettingsManager.setOverlayMode(mode)
        }

        validateResolution()
    }

    fun updateOverlayArea(area: Int) {
        _uiState.value = _uiState.value.copy(overlayArea = area)
        viewModelScope.launch {
            stitchSettingsManager.setOverlayArea(area)
        }

        validateResolution()
    }

    fun updateWidthScale(scale: WidthScale) {
        _uiState.value = _uiState.value.copy(widthScale = scale)
        viewModelScope.launch {
            stitchSettingsManager.setWidthScale(scale)
        }

        validateResolution()
    }

    fun updateImageSpacing(spacing: Int) {
        _uiState.value = _uiState.value.copy(imageSpacing = spacing)
        viewModelScope.launch {
            stitchSettingsManager.setImageSpacing(spacing)
        }

        validateResolution()
    }

    fun updateImageSpacingColor(color: String) {
        _uiState.value = _uiState.value.copy(imageSpacingColor = color)
        viewModelScope.launch {
            stitchSettingsManager.setImageSpacingColor(color)
        }
    }

    fun setErrorMessage(message: String?) {
        _uiState.value = _uiState.value.copy(errorMessage = message)
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun setToastMessage(message: String) {
        _uiState.value = _uiState.value.copy(toastMessage = message)
    }

    fun clearToast() {
        _uiState.value = _uiState.value.copy(toastMessage = null)
    }

    fun reorderImages(newUriOrder: List<Uri>) {
        val currentImages = _uiState.value.selectedImages
        if (currentImages.isEmpty() || currentImages.size != newUriOrder.size) {
            return
        }
        imageSelectionVersion++
        sortJob?.cancel()
        val imageInfoMap = currentImages.associateBy { it.uri }
        val reorderedImages = newUriOrder.mapNotNull { uri -> imageInfoMap[uri] }
        _uiState.value = _uiState.value.copy(
            selectedImages = reorderedImages,
            currentSortMode = null
        )

        validateResolution()
    }

    fun sortSelectedImages(mode: ImageSortMode) {
        val currentImages = _uiState.value.selectedImages
        if (currentImages.size < 2) return
        val currentSelectionVersion = imageSelectionVersion

        sortJob?.cancel()
        sortJob = viewModelScope.launch {
            val sortedImages = withContext(Dispatchers.IO) {
                val sortable = currentImages.map { image ->
                    val normalizedName = extractDisplayName(image).lowercase(Locale.ROOT)
                    val takenTime = resolveTakenTimeMillis(image.uri)
                    SortableImage(
                        image = image,
                        normalizedName = normalizedName,
                        takenTime = takenTime
                    )
                }

                when (mode) {
                    ImageSortMode.TIME_ASC -> sortable
                        .sortedWith(
                            compareBy<SortableImage>(
                                { it.takenTime ?: Long.MAX_VALUE },
                                { it.normalizedName })
                        )

                    ImageSortMode.TIME_DESC -> sortable
                        .sortedWith(compareByDescending<SortableImage> {
                            it.takenTime ?: Long.MIN_VALUE
                        }.thenBy { it.normalizedName })

                    ImageSortMode.NAME_ASC -> sortable.sortedBy { it.normalizedName }
                    ImageSortMode.NAME_DESC -> sortable.sortedByDescending { it.normalizedName }
                }.map { it.image }
            }

            if (
                currentSelectionVersion != imageSelectionVersion ||
                _uiState.value.selectedImages != currentImages
            ) {
                return@launch
            }

            _uiState.value = _uiState.value.copy(
                selectedImages = sortedImages,
                currentSortMode = mode
            )
            val messageId = when (mode) {
                ImageSortMode.TIME_ASC -> R.string.images_sorted_time_asc
                ImageSortMode.TIME_DESC -> R.string.images_sorted_time_desc
                ImageSortMode.NAME_ASC -> R.string.images_sorted_name_asc
                ImageSortMode.NAME_DESC -> R.string.images_sorted_name_desc
            }
            setToastMessage(getApplication<Application>().getString(messageId))
            validateResolution()
        }
    }

    /**
     * 设置图片预览加载状态
     */
    fun setImagePreviewLoading(loading: Boolean) {
        _uiState.value = _uiState.value.copy(isImagePreviewLoading = loading)
    }

    /**
     * 开始拼接
     */
    fun toggleCutMode() {
        _uiState.value = _uiState.value.copy(isCutMode = !_uiState.value.isCutMode)
    }

    fun updateCutCols(cols: Int) {
        val updated = _uiState.value.cutConfig.withCols(cols)
        if (updated == _uiState.value.cutConfig) return
        _uiState.value = _uiState.value.copy(cutConfig = updated)
        viewModelScope.launch {
            stitchSettingsManager.setCutConfig(updated)
        }
    }

    fun updateCutRows(rows: Int) {
        val updated = _uiState.value.cutConfig.withRows(rows)
        if (updated == _uiState.value.cutConfig) return
        _uiState.value = _uiState.value.copy(cutConfig = updated)
        viewModelScope.launch {
            stitchSettingsManager.setCutConfig(updated)
        }
    }

    fun onStartStitching() {
        if (_uiState.value.selectedImages.size < 2) {
            setErrorMessage(getApplication<Application>().getString(R.string.select_two_or_more_images))
        }
    }

    fun onStartCutting() {
        if (_uiState.value.selectedImages.isEmpty()) {
            setErrorMessage(getApplication<Application>().getString(R.string.select_two_or_more_images))
        }
    }

    /**
     * 验证图片尺寸是否超出格式限制
     */
    private fun validateResolution() {
        val images = _uiState.value.selectedImages
        if (images.isEmpty()) {
            resolutionValidationJob?.cancel()
            _resolutionValidationState.value = ResolutionValidationState.NotNeeded
            return
        }

        resolutionValidationJob?.cancel()
        val currentVersion = ++resolutionValidationVersion
        _resolutionValidationState.value = ResolutionValidationState.InProgress

        resolutionValidationJob = viewModelScope.launch {
            val outputFormat = imageSettingsManager.getOutputImageFormatFlow().first()
            val state = _uiState.value
            val imageUris = images.map { it.uri }

            val validationResult = withContext(Dispatchers.IO) {
                estimateResolution.validateResolution(
                    imageUris = imageUris,
                    stitchMode = state.stitchMode,
                    widthScale = state.widthScale,
                    overlayMode = state.overlayMode,
                    overlayArea = state.overlayArea,
                    imageSpacing = state.imageSpacing,
                    outputFormat = outputFormat
                )
            }

            if (currentVersion != resolutionValidationVersion) {
                return@launch
            }

            when (validationResult) {
                is ResolutionValidationResult.NotNeeded -> {
                    _resolutionValidationState.value = ResolutionValidationState.NotNeeded
                }

                is ResolutionValidationResult.Valid -> {
                    _resolutionValidationState.value = if (
                        ResolutionMemoryRisk.isHighRisk(
                            width = validationResult.width,
                            height = validationResult.height
                        )
                    ) {
                        ResolutionValidationState.Risky(
                            width = validationResult.width,
                            height = validationResult.height
                        )
                    } else {
                        ResolutionValidationState.Valid(
                            width = validationResult.width,
                            height = validationResult.height
                        )
                    }
                }

                is ResolutionValidationResult.Invalid -> {
                    _resolutionValidationState.value = ResolutionValidationState.Invalid(
                        width = validationResult.width,
                        height = validationResult.height,
                        formatName = validationResult.formatName,
                        limit = validationResult.limit
                    )

                    _showResolutionErrorToast.value =
                        getApplication<Application>().getString(R.string.resolution_limit_exceeded)
                }

                is ResolutionValidationResult.Unavailable -> {
                    logManager.error(
                        "MainViewModel",
                        "无法读取图片元数据以估算分辨率",
                        validationResult.failure.cause
                    )
                    _resolutionValidationState.value = ResolutionValidationState.Unavailable
                }
            }
        }
    }

    fun clearResolutionErrorToast() {
        _showResolutionErrorToast.value = null
    }

    private fun extractDisplayName(imageInfo: ImageInfo): String {
        imageInfo.name?.takeIf { it.isNotBlank() }?.let { return it }

        return runCatching {
            getApplication<Application>().contentResolver.query(
                imageInfo.uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && cursor.moveToFirst() && !cursor.isNull(nameIndex)) {
                    cursor.getString(nameIndex)
                } else {
                    null
                }
            }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: imageInfo.uri.lastPathSegment.orEmpty()
    }

    private fun resolveTakenTimeMillis(uri: Uri): Long? {
        val resolver = getApplication<Application>().contentResolver
        val projection = arrayOf(
            MediaStore.Images.ImageColumns.DATE_TAKEN,
            MediaStore.MediaColumns.DATE_ADDED,
            MediaStore.MediaColumns.DATE_MODIFIED
        )

        val mediaStoreTime = runCatching {
            resolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val dateTaken = cursor.getLongOrNull(MediaStore.Images.ImageColumns.DATE_TAKEN)
                    if (dateTaken != null && dateTaken > 0L) return@use dateTaken

                    val dateAdded = cursor.getLongOrNull(MediaStore.MediaColumns.DATE_ADDED)
                    if (dateAdded != null && dateAdded > 0L) return@use dateAdded * 1000L

                    val dateModified = cursor.getLongOrNull(MediaStore.MediaColumns.DATE_MODIFIED)
                    if (dateModified != null && dateModified > 0L) return@use dateModified * 1000L
                }
                null
            }
        }.getOrNull()

        return mediaStoreTime ?: readExifDateTime(uri)
    }

    private fun readExifDateTime(uri: Uri): Long? {
        val parser = SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US).apply { isLenient = false }
        return runCatching {
            getApplication<Application>().contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                val dateString = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                    ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
                dateString?.let { parser.parse(it)?.time }
            }
        }.getOrNull()
    }

    private fun android.database.Cursor.getLongOrNull(columnName: String): Long? {
        val index = getColumnIndex(columnName)
        if (index < 0 || isNull(index)) return null
        return getLong(index)
    }
}

data class MainUiState(
    val selectedImages: List<ImageInfo> = emptyList(),
    val isLoading: Boolean = false,
    val isImagePreviewLoading: Boolean = false,
    val stitchMode: StitchMode = StitchMode.DIRECT_VERTICAL,
    val overlayMode: OverlayMode = OverlayMode.DISABLED,
    val overlayArea: Int = 10,
    val widthScale: WidthScale = WidthScale.MIN_WIDTH,
    val errorMessage: String? = null,
    val toastMessage: String? = null,
    val imageSpacing: Int = 0,
    val imageSpacingColor: String = "#FF000000",
    val autoClearImages: Boolean = true,
    val currentSortMode: ImageSortMode? = null,
    val isCutMode: Boolean = false,
    val cutConfig: SplitConfig = SplitConfig.DEFAULT
)

// 添加尺寸验证状态的密封类
sealed class ResolutionValidationState {
    object NotNeeded : ResolutionValidationState()
    object InProgress : ResolutionValidationState()
    data class Valid(val width: Long, val height: Long) : ResolutionValidationState()
    data class Risky(val width: Long, val height: Long) : ResolutionValidationState()
    data class Invalid(val width: Long, val height: Long, val formatName: String, val limit: Int) :
        ResolutionValidationState()

    object Unavailable : ResolutionValidationState()
}

enum class StitchMode {
    DIRECT_HORIZONTAL,  // 横向拼接
    DIRECT_VERTICAL     // 纵向拼接
}

enum class OverlayMode {
    DISABLED,  // 不叠加
    ENABLED    // 叠加
}

enum class WidthScale {
    NONE,       // 不缩放
    MAX_WIDTH,  // 缩放到最大宽度
    MIN_WIDTH   // 缩放到最小宽度
}

enum class ImageSortMode {
    TIME_ASC,
    TIME_DESC,
    NAME_ASC,
    NAME_DESC
}

private data class SortableImage(
    val image: ImageInfo,
    val normalizedName: String,
    val takenTime: Long?
)
