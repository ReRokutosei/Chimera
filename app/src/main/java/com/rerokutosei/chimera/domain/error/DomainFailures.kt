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

package com.rerokutosei.chimera.domain.error

sealed interface StitchFailure {
    val cause: Throwable?
        get() = null

    data object NoImages : StitchFailure
    data object DecodeFailed : StitchFailure
    data class MetadataUnavailable(override val cause: Throwable) : StitchFailure

    data class ResultTooLarge(
        val width: Long,
        val height: Long,
        val estimatedBytes: Long,
        val maximumBytes: Long
    ) : StitchFailure

    data class AllocationFailed(override val cause: Throwable) : StitchFailure
    data class Unexpected(override val cause: Throwable) : StitchFailure
}

sealed interface SplitFailure {
    val cause: Throwable?
        get() = null

    data object NoImages : SplitFailure
    data object DecodeFailed : SplitFailure
    data object InvalidGrid : SplitFailure
    data class SplitFailed(override val cause: Throwable) : SplitFailure
    data class Unexpected(override val cause: Throwable) : SplitFailure
}

sealed interface SaveFailure {
    val cause: Throwable?
        get() = null

    data object StorageUnavailable : SaveFailure
    data object EncodingFailed : SaveFailure
    data class WriteFailed(override val cause: Throwable) : SaveFailure
    data class Unexpected(override val cause: Throwable) : SaveFailure
}
