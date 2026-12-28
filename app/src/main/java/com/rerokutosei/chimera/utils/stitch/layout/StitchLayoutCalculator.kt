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

package com.rerokutosei.chimera.utils.stitch.layout

enum class LayoutOrientation {
    VERTICAL,
    HORIZONTAL
}

enum class LayoutScaleMode {
    NONE,
    MIN,
    MAX
}

enum class LayoutMode {
    DIRECT,
    OVERLAY
}

enum class OutputImageFormat(
    val code: Int,
    val displayName: String,
    val maxDimension: Long?,
    val fileExtension: String,
    val mimeType: String
) {
    PNG(0, "PNG", Int.MAX_VALUE.toLong(), "png", "image/png"),
    JPEG(1, "JPEG", 65_535L, "jpg", "image/jpeg"),
    WEBP(2, "WEBP", 16_383L, "webp", "image/webp");

    companion object {
        fun fromCode(code: Int): OutputImageFormat = entries.firstOrNull { it.code == code } ?: JPEG
    }
}

data class ImageDimensions(
    val width: Int,
    val height: Int
) {
    init {
        require(width > 0 && height > 0) { "Image dimensions must be positive" }
    }
}

data class LayoutOptions(
    val orientation: LayoutOrientation,
    val scaleMode: LayoutScaleMode = LayoutScaleMode.NONE,
    val mode: LayoutMode = LayoutMode.DIRECT,
    val spacing: Int = 0,
    val overlayRatio: Int = 0
)

data class StitchLayout(
    val width: Long,
    val height: Long,
    val scaledImages: List<ImageDimensions>,
    val overlaySteps: List<Int> = emptyList()
)

sealed interface FormatValidation {
    data class Valid(val width: Long, val height: Long) : FormatValidation

    data class ExceedsLimit(
        val width: Long,
        val height: Long,
        val format: OutputImageFormat,
        val limit: Long
    ) : FormatValidation
}

object StitchLayoutCalculator {

    fun calculate(images: List<ImageDimensions>, options: LayoutOptions): StitchLayout? {
        if (images.isEmpty()) return null
        require(options.spacing >= 0) { "Spacing must not be negative" }
        require(options.overlayRatio in 0..100) { "Overlay ratio must be between 0 and 100" }

        val scaledImages = scale(images, options.orientation, options.scaleMode)
        return when (options.mode) {
            LayoutMode.DIRECT -> calculateDirect(scaledImages, options.orientation, options.spacing)
            LayoutMode.OVERLAY -> calculateOverlay(
                scaledImages,
                options.orientation,
                options.overlayRatio
            )
        }
    }

    fun scale(
        images: List<ImageDimensions>,
        orientation: LayoutOrientation,
        scaleMode: LayoutScaleMode
    ): List<ImageDimensions> {
        if (images.isEmpty() || scaleMode == LayoutScaleMode.NONE) return images

        val target = when (orientation) {
            LayoutOrientation.VERTICAL -> when (scaleMode) {
                LayoutScaleMode.MIN -> images.minOf { it.width }
                LayoutScaleMode.MAX -> images.maxOf { it.width }
                LayoutScaleMode.NONE -> return images
            }

            LayoutOrientation.HORIZONTAL -> when (scaleMode) {
                LayoutScaleMode.MIN -> images.minOf { it.height }
                LayoutScaleMode.MAX -> images.maxOf { it.height }
                LayoutScaleMode.NONE -> return images
            }
        }

        return images.map { image ->
            when (orientation) {
                LayoutOrientation.VERTICAL -> {
                    if (image.width == target) image else ImageDimensions(
                        width = target,
                        height = (image.height * (target.toDouble() / image.width)).toInt()
                            .coerceAtLeast(1)
                    )
                }

                LayoutOrientation.HORIZONTAL -> {
                    if (image.height == target) image else ImageDimensions(
                        width = (image.width * (target.toDouble() / image.height)).toInt()
                            .coerceAtLeast(1),
                        height = target
                    )
                }
            }
        }
    }

    fun validateFormat(layout: StitchLayout, format: OutputImageFormat): FormatValidation =
        validateFormat(layout.width, layout.height, format)

    fun validateFormat(width: Long, height: Long, format: OutputImageFormat): FormatValidation {
        val limit = format.maxDimension ?: return FormatValidation.Valid(width, height)
        return if (width > limit || height > limit) {
            FormatValidation.ExceedsLimit(width, height, format, limit)
        } else {
            FormatValidation.Valid(width, height)
        }
    }

    private fun calculateDirect(
        images: List<ImageDimensions>,
        orientation: LayoutOrientation,
        spacing: Int
    ): StitchLayout {
        val spacingTotal = (images.size - 1).toLong() * spacing
        return when (orientation) {
            LayoutOrientation.VERTICAL -> StitchLayout(
                width = images.maxOf { it.width }.toLong(),
                height = images.sumOf { it.height.toLong() } + spacingTotal,
                scaledImages = images
            )

            LayoutOrientation.HORIZONTAL -> StitchLayout(
                width = images.sumOf { it.width.toLong() } + spacingTotal,
                height = images.maxOf { it.height }.toLong(),
                scaledImages = images
            )
        }
    }

    private fun calculateOverlay(
        images: List<ImageDimensions>,
        orientation: LayoutOrientation,
        overlayRatio: Int
    ): StitchLayout {
        return when (orientation) {
            LayoutOrientation.VERTICAL -> {
                val firstMajor = images.first().height
                val preferredStep = (firstMajor.toLong() * overlayRatio / 100L).toInt().coerceAtLeast(1)
                val steps = images.drop(1).map { minOf(preferredStep, it.height.coerceAtLeast(1)) }
                StitchLayout(
                    width = images.maxOf { it.width }.toLong(),
                    height = firstMajor.toLong() + steps.sumOf { it.toLong() },
                    scaledImages = images,
                    overlaySteps = steps
                )
            }

            LayoutOrientation.HORIZONTAL -> {
                val firstMajor = images.first().width
                val preferredStep = (firstMajor.toLong() * overlayRatio / 100L).toInt().coerceAtLeast(1)
                val steps = images.drop(1).map { minOf(preferredStep, it.width.coerceAtLeast(1)) }
                StitchLayout(
                    width = firstMajor.toLong() + steps.sumOf { it.toLong() },
                    height = images.maxOf { it.height }.toLong(),
                    scaledImages = images,
                    overlaySteps = steps
                )
            }
        }
    }
}
