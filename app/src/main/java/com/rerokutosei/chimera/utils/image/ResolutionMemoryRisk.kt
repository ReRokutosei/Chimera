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

package com.rerokutosei.chimera.utils.image

object ResolutionMemoryRisk {
    const val HIGH_RISK_BYTES: Long = 512L * 1024L * 1024L

    private const val ARGB_8888_BYTES_PER_PIXEL = 4L
    private const val HIGH_RISK_PIXELS = HIGH_RISK_BYTES / ARGB_8888_BYTES_PER_PIXEL

    fun isHighRisk(width: Long, height: Long): Boolean {
        require(width > 0 && height > 0) { "Resolution dimensions must be positive" }
        return width >= divideRoundingUp(HIGH_RISK_PIXELS, height)
    }

    private fun divideRoundingUp(value: Long, divisor: Long): Long {
        return value / divisor + if (value % divisor == 0L) 0L else 1L
    }
}
