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

package com.rerokutosei.chimera.domain.usecase

import android.net.Uri
import com.rerokutosei.chimera.domain.error.SaveFailure
import com.rerokutosei.chimera.domain.error.SplitFailure
import com.rerokutosei.chimera.utils.image.BitmapLoader
import com.rerokutosei.chimera.utils.image.ImageSaveResult
import com.rerokutosei.chimera.utils.image.ImageSaver
import com.rerokutosei.chimera.utils.image.ImageSplitter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SaveSplitImagesUseCase(
    private val bitmapLoader: BitmapLoader,
    private val imageSaver: ImageSaver
) {
    suspend operator fun invoke(
        imageUris: List<Uri>,
        cols: Int,
        rows: Int
    ): SplitSaveResult = withContext(Dispatchers.IO) {
        if (imageUris.isEmpty()) return@withContext SplitSaveResult.SplitFailed(SplitFailure.NoImages, 0)
        if (cols <= 0 || rows <= 0) return@withContext SplitSaveResult.SplitFailed(
            SplitFailure.InvalidGrid,
            0
        )

        val options = try {
            imageSaver.loadOptions()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return@withContext SplitSaveResult.SaveFailed(SaveFailure.Unexpected(e), 0)
        }

        var savedCount = 0
        imageUris.forEachIndexed { imageIndex, uri ->
            val source = bitmapLoader.loadBitmapFromUri(uri)
                ?: return@withContext SplitSaveResult.SplitFailed(SplitFailure.DecodeFailed, savedCount)
            try {
                for (row in 0 until rows) {
                    for (col in 0 until cols) {
                        val piece = try {
                            withContext(Dispatchers.Default) {
                                ImageSplitter.createPiece(source, col, row, cols, rows)
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (failure: OutOfMemoryError) {
                            return@withContext SplitSaveResult.SplitFailed(
                                SplitFailure.SplitFailed(
                                    failure
                                ), savedCount
                            )
                        } catch (failure: Exception) {
                            return@withContext SplitSaveResult.SplitFailed(
                                SplitFailure.SplitFailed(
                                    failure
                                ), savedCount
                            )
                        }

                        val indexInImage = row * cols + col + 1
                        val suffix = if (rows == 1 && (cols == 3 || cols == 4)) {
                            if (imageUris.size > 1) "cut_${imageIndex + 1}_X_%02d".format(indexInImage) else "X_%02d".format(indexInImage)
                        } else {
                            if (imageUris.size > 1) "cut_${imageIndex + 1}_grid_%02d".format(indexInImage) else "grid_%02d".format(indexInImage)
                        }

                        val saveResult = try {
                            imageSaver.saveToGallery(
                                bitmap = piece,
                                options = options,
                                nameSuffix = suffix
                            )
                        } finally {
                            if (!piece.isRecycled) piece.recycle()
                        }

                        when (saveResult) {
                            is ImageSaveResult.Success -> savedCount++
                            is ImageSaveResult.Failure -> {
                                return@withContext SplitSaveResult.SaveFailed(
                                    saveResult.failure,
                                    savedCount
                                )
                            }
                        }
                    }
                }
            } finally {
                bitmapLoader.recycleBitmaps(listOf(source))
            }
        }

        SplitSaveResult.Success(savedCount)
    }
}

sealed interface SplitSaveResult {
    data class Success(val savedCount: Int) : SplitSaveResult
    data class SplitFailed(val failure: SplitFailure, val savedCount: Int) : SplitSaveResult
    data class SaveFailed(val failure: SaveFailure, val savedCount: Int) : SplitSaveResult
}
