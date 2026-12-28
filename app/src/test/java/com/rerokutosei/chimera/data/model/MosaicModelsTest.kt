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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class MosaicModelsTest {

    @Test
    fun normalizedPointClampedKeepsInRangeCoordinatesAndClampsOutliers() {
        assertEquals(NormalizedPoint(0f, 1f), NormalizedPoint(0f, 1f).clamped())
        assertEquals(NormalizedPoint(0.25f, 0.75f), NormalizedPoint(0.25f, 0.75f).clamped())
        assertEquals(NormalizedPoint(0f, 1f), NormalizedPoint(-0.5f, 1.8f).clamped())
        assertEquals(NormalizedPoint(1f, 0f), NormalizedPoint(2.5f, -0.1f).clamped())
    }

    @Test
    fun normalizedRectNormalizedOrdersAndClampsIdempotently() {
        val raw = NormalizedRect(left = 1.4f, top = 0.9f, right = -0.2f, bottom = -0.3f)
        val normalized = raw.normalized()

        assertEquals(0f, normalized.left, 1e-6f)
        assertEquals(0f, normalized.top, 1e-6f)
        assertEquals(1f, normalized.right, 1e-6f)
        assertEquals(0.9f, normalized.bottom, 1e-6f)
        assertEquals(1f, normalized.width, 1e-6f)
        assertEquals(0.9f, normalized.height, 1e-6f)
        assertEquals(normalized, normalized.normalized())
    }

    @Test
    fun normalizedRectIsValidEnforcesThresholdAfterNormalization() {
        assertTrue(NormalizedRect(left = 0.6f, top = 0.5f, right = 0.4f, bottom = 0.3f).isValid())
        assertFalse(NormalizedRect(left = 0.5f, top = 0.1f, right = 0.505f, bottom = 0.9f).isValid())
        assertFalse(NormalizedRect(left = 0.1f, top = 0.5f, right = 0.9f, bottom = 0.505f).isValid())
        assertFalse(NormalizedRect(left = 1.2f, top = 0.2f, right = 1.8f, bottom = 0.8f).isValid())

        val exactCustom = NormalizedRect(left = 0.25f, top = 0.25f, right = 0.375f, bottom = 0.375f)
        assertTrue(exactCustom.isValid(minSize = 0.125f))
        assertFalse(exactCustom.isValid(minSize = 0.2f))
    }

    @Test
    fun eraseTargetAndToolSettingsExposeExpectedModesAndDefaults() {
        assertEquals(listOf(EraseTarget.REDACTION, EraseTarget.HIGHLIGHT), EraseTarget.entries)

        val defaults = MosaicToolSettings()
        assertEquals(EraseTarget.REDACTION, defaults.eraseTarget)
        assertEquals(EraseTarget.HIGHLIGHT, defaults.copy(eraseTarget = EraseTarget.HIGHLIGHT).eraseTarget)

        assertEquals(MosaicEffect.MOSAIC, MosaicTool.MOSAIC.toEffectOrNull())
        assertEquals(MosaicEffect.BLUR, MosaicTool.BLUR.toEffectOrNull())
        assertEquals(MosaicEffect.LOW_POLY, MosaicTool.LOW_POLY.toEffectOrNull())
        assertEquals(MosaicEffect.HIGHLIGHT, MosaicTool.HIGHLIGHT.toEffectOrNull())
        assertEquals(MosaicEffect.SOLID, MosaicTool.SOLID.toEffectOrNull())
        assertNull(MosaicTool.ERASER.toEffectOrNull())

        assertEquals(defaults.mosaicBlockSize, defaults.copy(tool = MosaicTool.MOSAIC).currentIntensity())
        assertEquals(defaults.blurRadius, defaults.copy(tool = MosaicTool.BLUR).currentIntensity())
        assertEquals(defaults.lowPolyCount, defaults.copy(tool = MosaicTool.LOW_POLY).currentIntensity())
        assertEquals(defaults.highlightDimAlpha, defaults.copy(tool = MosaicTool.HIGHLIGHT).currentIntensity())
        assertEquals(defaults.mosaicBlockSize, defaults.copy(tool = MosaicTool.SOLID).currentIntensity())
        assertEquals(defaults.mosaicBlockSize, defaults.copy(tool = MosaicTool.ERASER).currentIntensity())
    }

    @Test
    fun mosaicOperationsPreserveDefaultsAndUniqueIds() {
        val rect = NormalizedRect(0.1f, 0.2f, 0.5f, 0.6f)
        val stroke = listOf(NormalizedPoint(0.1f, 0.1f), NormalizedPoint(0.4f, 0.4f))

        val rectOpA = MosaicOperation.RectOp(
            effect = MosaicEffect.MOSAIC,
            rect = rect,
            intensity = 20
        )
        val rectOpB = MosaicOperation.RectOp(
            effect = MosaicEffect.MOSAIC,
            rect = rect,
            intensity = 20
        )
        assertEquals(0f, rectOpA.cornerRadiusRatio, 1e-6f)
        assertEquals(HighlightMode.DIM, rectOpA.highlightMode)
        assertEquals(0xFF000000.toInt(), rectOpA.solidColorArgb)
        assertEquals(0, rectOpA.seed)
        assertNotEquals(rectOpA.id, rectOpB.id)
        assertEquals(rectOpA.id, UUID.fromString(rectOpA.id).toString())

        val brushOpA = MosaicOperation.BrushOp(
            effect = MosaicEffect.BLUR,
            points = stroke,
            brushWidthRatio = 0.05f,
            intensity = 24
        )
        val brushOpB = MosaicOperation.BrushOp(
            effect = MosaicEffect.BLUR,
            points = stroke,
            brushWidthRatio = 0.05f,
            intensity = 24
        )
        assertEquals(HighlightMode.DIM, brushOpA.highlightMode)
        assertEquals(0xFF000000.toInt(), brushOpA.solidColorArgb)
        assertEquals(0, brushOpA.seed)
        assertNotEquals(brushOpA.id, brushOpB.id)
        assertEquals(brushOpA.id, UUID.fromString(brushOpA.id).toString())

        val defaultEraseOp = MosaicOperation.EraseBrushOp(
            points = stroke,
            brushWidthRatio = 0.05f
        )
        val highlightEraseOp = MosaicOperation.EraseBrushOp(
            points = stroke,
            brushWidthRatio = 0.05f,
            target = EraseTarget.HIGHLIGHT
        )
        assertEquals(EraseTarget.REDACTION, defaultEraseOp.target)
        assertEquals(EraseTarget.HIGHLIGHT, highlightEraseOp.target)
        assertNotEquals(defaultEraseOp.id, highlightEraseOp.id)
        assertEquals(defaultEraseOp.id, UUID.fromString(defaultEraseOp.id).toString())

        val lowPolyA = MosaicOperation.FullLowPolyOp(pointCount = 320, seed = 7)
        val lowPolyB = MosaicOperation.FullLowPolyOp(pointCount = 320, seed = 7)
        assertEquals(320, lowPolyA.pointCount)
        assertEquals(7, lowPolyA.seed)
        assertNotEquals(lowPolyA.id, lowPolyB.id)
        assertEquals(lowPolyA.id, UUID.fromString(lowPolyA.id).toString())
    }
}
