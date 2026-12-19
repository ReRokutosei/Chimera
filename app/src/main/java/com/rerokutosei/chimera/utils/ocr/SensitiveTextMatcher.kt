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

import com.rerokutosei.chimera.data.model.OcrSensitiveCategory
import com.rerokutosei.chimera.data.model.OcrSettings

/**
 * Pure Kotlin privacy rule matcher for OCR-recognized text lines.
 */
object SensitiveTextMatcher {

    // Mainland China mobile numbers (with optional +86 / dashes / spaces) and general intl phone numbers
    private val phoneRegex = Regex(
        """(?<!\d)(?:\+?86[-\s]?)?1[3-9]\d[-\s]?\d{4}[-\s]?\d{4}(?!\d)|(?<!\d)\d{3,4}[-\s]\d{7,8}(?!\d)"""
    )

    // Mainland China 18-digit ID card number (with optional trailing X/x)
    private val idCardRegex = Regex(
        """(?<![\dA-Za-z])[1-9]\d{5}(?:19|20)\d{2}(?:0[1-9]|1[0-2])(?:0[1-9]|[12]\d|3[01])\d{3}[\dXx](?![\dA-Za-z])"""
    )

    private val emailRegex = Regex(
        """[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}"""
    )

    // Bank cards / payment accounts (13-19 digits, optionally grouped in fours)
    private val bankCardRegex = Regex(
        """(?<!\d)(?:\d{4}[-\s]){3,4}\d{1,4}(?!\d)|(?<!\d)\d{16,19}(?!\d)"""
    )

    private val urlRegex = Regex(
        """https?://\S+|www\.\S+"""
    )

    private val ipv4Regex = Regex(
        """(?<!\d)(?:(?:25[0-5]|2[0-4]\d|1?\d?\d)\.){3}(?:25[0-5]|2[0-4]\d|1?\d?\d)(?!\d)"""
    )

    // Order numbers / tracking IDs / long numeric identifiers (>= 8 contiguous digits)
    private val longNumberRegex = Regex(
        """(?<!\d)\d{8,}(?!\d)"""
    )

    fun matchCategories(text: String, settings: OcrSettings): Set<OcrSensitiveCategory> {
        if (text.isBlank()) return emptySet()
        val matched = mutableSetOf<OcrSensitiveCategory>()
        val enabled = settings.enabledCategories

        if (OcrSensitiveCategory.PHONE in enabled && phoneRegex.containsMatchIn(text)) {
            matched.add(OcrSensitiveCategory.PHONE)
        }
        if (OcrSensitiveCategory.ID_CARD in enabled && idCardRegex.containsMatchIn(text)) {
            matched.add(OcrSensitiveCategory.ID_CARD)
        }
        if (OcrSensitiveCategory.EMAIL in enabled && emailRegex.containsMatchIn(text)) {
            matched.add(OcrSensitiveCategory.EMAIL)
        }
        if (OcrSensitiveCategory.BANK_CARD in enabled && bankCardRegex.containsMatchIn(text)) {
            matched.add(OcrSensitiveCategory.BANK_CARD)
        }
        if (OcrSensitiveCategory.URL_IP in enabled &&
            (urlRegex.containsMatchIn(text) || ipv4Regex.containsMatchIn(text))
        ) {
            matched.add(OcrSensitiveCategory.URL_IP)
        }
        if (OcrSensitiveCategory.LONG_NUMBER in enabled && longNumberRegex.containsMatchIn(text)) {
            matched.add(OcrSensitiveCategory.LONG_NUMBER)
        }
        if (OcrSensitiveCategory.CUSTOM_KEYWORD in enabled) {
            val keywords = parseKeywords(settings.customKeywords)
            if (keywords.any { kw -> text.contains(kw, ignoreCase = true) }) {
                matched.add(OcrSensitiveCategory.CUSTOM_KEYWORD)
            }
        }
        return matched
    }

    fun parseKeywords(raw: String): List<String> = raw
        .split(Regex("""[,，\n\r;；]+"""))
        .map { it.trim() }
        .filter { it.isNotEmpty() }
}
