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

package com.rerokutosei.chimera.utils.mosaic

import android.graphics.Bitmap
import com.rerokutosei.chimera.data.model.MosaicEffect
import com.rerokutosei.chimera.data.model.MosaicOperation
import com.rerokutosei.chimera.data.model.MosaicShape
import com.rerokutosei.chimera.data.model.MosaicTool
import com.rerokutosei.chimera.data.model.MosaicToolSettings
import com.rerokutosei.chimera.data.model.NormalizedRect

object MosaicOperationSync {

    fun createRectOp(
        norm: NormalizedRect,
        settings: MosaicToolSettings,
        preview: Bitmap?,
        renderer: MosaicRenderer
    ): MosaicOperation.RectOp? {
        val effect = settings.tool.toEffectOrNull() ?: return null
        if (preview == null) return null
        val solidColor = if (effect == MosaicEffect.SOLID && settings.autoSampleColor) {
            renderer.sampleBorderColor(preview, norm)
        } else {
            settings.solidColorArgb
        }
        return MosaicOperation.RectOp(
            effect = effect,
            rect = norm,
            intensity = settings.currentIntensity(),
            cornerRadiusRatio = settings.cornerRadiusRatio,
            highlightMode = settings.highlightMode,
            solidColorArgb = solidColor,
            seed = settings.lowPolySeed
        )
    }

    fun buildUpdatedEffectRect(
        rect: MosaicOperation.RectOp,
        newEffect: MosaicEffect,
        settings: MosaicToolSettings,
        preview: Bitmap?,
        renderer: MosaicRenderer
    ): MosaicOperation.RectOp {
        val solidColor = if (newEffect == MosaicEffect.SOLID && settings.autoSampleColor && preview != null) {
            renderer.sampleBorderColor(preview, rect.rect)
        } else {
            settings.solidColorArgb
        }
        val intensity = when (newEffect) {
            MosaicEffect.MOSAIC -> settings.mosaicBlockSize
            MosaicEffect.BLUR -> settings.blurRadius
            MosaicEffect.LOW_POLY -> settings.lowPolyCount
            MosaicEffect.HIGHLIGHT -> settings.highlightDimAlpha
            MosaicEffect.SOLID -> settings.mosaicBlockSize
        }
        return rect.copy(
            effect = newEffect,
            intensity = intensity,
            solidColorArgb = solidColor,
            highlightMode = settings.highlightMode,
            seed = settings.lowPolySeed
        )
    }

    fun syncSettingsToRect(
        settings: MosaicToolSettings,
        rect: MosaicOperation.RectOp
    ): MosaicToolSettings {
        val tool = when (rect.effect) {
            MosaicEffect.MOSAIC -> MosaicTool.MOSAIC
            MosaicEffect.BLUR -> MosaicTool.BLUR
            MosaicEffect.LOW_POLY -> MosaicTool.LOW_POLY
            MosaicEffect.HIGHLIGHT -> MosaicTool.HIGHLIGHT
            MosaicEffect.SOLID -> MosaicTool.SOLID
        }
        return settings.copy(
            tool = tool,
            shape = MosaicShape.RECT,
            cornerRadiusRatio = rect.cornerRadiusRatio,
            highlightMode = rect.highlightMode,
            solidColorArgb = rect.solidColorArgb,
            mosaicBlockSize = if (rect.effect == MosaicEffect.MOSAIC) rect.intensity else settings.mosaicBlockSize,
            blurRadius = if (rect.effect == MosaicEffect.BLUR) rect.intensity else settings.blurRadius,
            lowPolyCount = if (rect.effect == MosaicEffect.LOW_POLY) rect.intensity else settings.lowPolyCount,
            highlightDimAlpha = if (rect.effect == MosaicEffect.HIGHLIGHT) rect.intensity else settings.highlightDimAlpha,
            lowPolySeed = if (rect.effect == MosaicEffect.LOW_POLY) rect.seed else settings.lowPolySeed
        )
    }

    fun applySettingsToSelectedRect(
        rect: MosaicOperation.RectOp,
        settings: MosaicToolSettings,
        preview: Bitmap?,
        renderer: MosaicRenderer
    ): MosaicOperation.RectOp {
        val solidColor = if (rect.effect == MosaicEffect.SOLID && settings.autoSampleColor && preview != null) {
            renderer.sampleBorderColor(preview, rect.rect)
        } else {
            settings.solidColorArgb
        }
        val intensity = when (rect.effect) {
            MosaicEffect.MOSAIC -> settings.mosaicBlockSize
            MosaicEffect.BLUR -> settings.blurRadius
            MosaicEffect.LOW_POLY -> settings.lowPolyCount
            MosaicEffect.HIGHLIGHT -> settings.highlightDimAlpha
            MosaicEffect.SOLID -> rect.intensity
        }
        return rect.copy(
            intensity = intensity,
            cornerRadiusRatio = settings.cornerRadiusRatio,
            highlightMode = settings.highlightMode,
            solidColorArgb = solidColor,
            seed = if (rect.effect == MosaicEffect.LOW_POLY) settings.lowPolySeed else rect.seed
        )
    }
}
