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

data class SplitConfig(
    val rows: Int = DEFAULT_ROWS,
    val cols: Int = DEFAULT_COLS
) {
    val totalSlices: Int get() = rows * cols

    val isValid: Boolean
        get() = rows in MIN_DIMENSION..MAX_DIMENSION &&
            cols in MIN_DIMENSION..MAX_DIMENSION &&
            totalSlices >= 2

    val isLargeBatch: Boolean
        get() = totalSlices > WARNING_TOTAL_SLICES

    val id: String get() = "${rows}x${cols}"

    fun withCols(newCols: Int): SplitConfig =
        copy(cols = newCols.coerceIn(MIN_DIMENSION, MAX_DIMENSION))

    fun withRows(newRows: Int): SplitConfig =
        copy(rows = newRows.coerceIn(MIN_DIMENSION, MAX_DIMENSION))

    companion object {
        const val MIN_DIMENSION = 1
        const val MAX_DIMENSION = 20
        const val WARNING_TOTAL_SLICES = 20
        const val DEFAULT_ROWS = 1
        const val DEFAULT_COLS = 4

        val DEFAULT = SplitConfig(rows = DEFAULT_ROWS, cols = DEFAULT_COLS)

        private val DIMENSIONS_REGEX = Regex("^(\\d+)x(\\d+)$")

        fun fromId(id: String?): SplitConfig {
            if (id == null) return DEFAULT
            return when (id) {
                "2", "grid_4" -> SplitConfig(rows = 2, cols = 2)
                "3", "grid_9" -> SplitConfig(rows = 3, cols = 3)
                "x_3" -> SplitConfig(rows = 1, cols = 3)
                "x_4" -> SplitConfig(rows = 1, cols = 4)
                else -> {
                    val match = DIMENSIONS_REGEX.matchEntire(id) ?: return DEFAULT
                    val parsedRows = match.groupValues[1].toIntOrNull() ?: return DEFAULT
                    val parsedCols = match.groupValues[2].toIntOrNull() ?: return DEFAULT
                    sanitized(parsedRows, parsedCols)
                }
            }
        }

        fun fromStoredValues(
            rows: Int?,
            cols: Int?,
            legacyPresetId: String?,
            legacyGrid: Int?
        ): SplitConfig {
            if (rows != null && cols != null) {
                return sanitized(rows, cols)
            }
            if (legacyPresetId != null) {
                return fromId(legacyPresetId)
            }
            return when (legacyGrid) {
                2 -> SplitConfig(rows = 2, cols = 2)
                3 -> SplitConfig(rows = 3, cols = 3)
                else -> DEFAULT
            }
        }

        private fun sanitized(rawRows: Int, rawCols: Int): SplitConfig {
            val safeRows = rawRows.coerceIn(MIN_DIMENSION, MAX_DIMENSION)
            val safeCols = rawCols.coerceIn(MIN_DIMENSION, MAX_DIMENSION)
            return SplitConfig(rows = safeRows, cols = safeCols)
        }
    }
}
