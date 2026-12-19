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

package com.rerokutosei.chimera.data.model

import kotlinx.serialization.Serializable

@Serializable
data class OcrModelInfo(
    val id: String,
    val name: String,
    val detFileName: String,
    val recFileName: String? = null,
    val dicFileName: String? = null,
    val sizeBytes: Long = 0L
) {
    val supportsRecognition: Boolean
        get() = !recFileName.isNullOrBlank() && !dicFileName.isNullOrBlank()
}

enum class OcrSensitiveCategory {
    PHONE,
    ID_CARD,
    EMAIL,
    BANK_CARD,
    URL_IP,
    LONG_NUMBER,
    CUSTOM_KEYWORD
}

data class OcrSettings(
    val activeModelId: String? = null,
    val enabledCategories: Set<OcrSensitiveCategory> = DEFAULT_ENABLED_CATEGORIES,
    val customKeywords: String = ""
) {
    companion object {
        val DEFAULT_ENABLED_CATEGORIES: Set<OcrSensitiveCategory> = setOf(
            OcrSensitiveCategory.PHONE,
            OcrSensitiveCategory.ID_CARD,
            OcrSensitiveCategory.EMAIL,
            OcrSensitiveCategory.BANK_CARD,
            OcrSensitiveCategory.URL_IP
        )
    }
}

data class OcrDetectedBox(
    val id: String,
    val rect: NormalizedRect,
    val text: String = "",
    val confidence: Float = 0f,
    val matchedCategories: Set<OcrSensitiveCategory> = emptySet(),
    val isSelected: Boolean = false
) {
    val isSensitive: Boolean get() = matchedCategories.isNotEmpty()
}

sealed interface OcrRunState {
    data object Idle : OcrRunState
    data object Detecting : OcrRunState
    data class Recognizing(val current: Int, val total: Int) : OcrRunState
    data class Ready(val boxes: List<OcrDetectedBox>, val recognitionUsed: Boolean) : OcrRunState
    data class Error(val reason: OcrErrorReason) : OcrRunState
}

enum class OcrErrorReason {
    NO_MODEL,
    MODEL_INVALID,
    INFERENCE_FAILED
}

class OcrModelException(message: String, cause: Throwable? = null) : Exception(message, cause)
