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

package com.rerokutosei.chimera.utils.ocr

import android.graphics.Bitmap
import com.rerokutosei.chimera.data.local.ResolvedOcrModelFiles
import com.rerokutosei.chimera.data.model.OcrDetectedBox
import com.rerokutosei.chimera.data.model.OcrModelException
import com.rerokutosei.chimera.data.model.OcrSettings

/**
 * Lite-flavor stub: keeps the APK free of ONNX Runtime native libraries.
 */
class OcrEngine {

    companion object {
        const val IS_AVAILABLE: Boolean = false
    }

    @Suppress("UnusedParameter")
    suspend fun runOcr(
        bitmap: Bitmap,
        modelFiles: ResolvedOcrModelFiles,
        settings: OcrSettings,
        onRecognizingProgress: (current: Int, total: Int) -> Unit
    ): Pair<List<OcrDetectedBox>, Boolean> {
        throw OcrModelException("OCR is disabled in the lite build flavor")
    }

    fun close() = Unit
}
