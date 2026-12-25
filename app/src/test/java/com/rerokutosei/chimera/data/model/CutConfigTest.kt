package com.rerokutosei.chimera.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CutConfigTest {

    @Test
    fun fromIdParsesDimensionsAndLegacyPresets() {
        assertEquals(CutConfig(2, 2), CutConfig.fromId("grid_4"))
        assertEquals(CutConfig(2, 2), CutConfig.fromId("2"))
        assertEquals(CutConfig(3, 3), CutConfig.fromId("grid_9"))
        assertEquals(CutConfig(3, 3), CutConfig.fromId("3"))
        assertEquals(CutConfig(1, 3), CutConfig.fromId("x_3"))
        assertEquals(CutConfig(1, 4), CutConfig.fromId("x_4"))
        assertEquals(CutConfig(2, 5), CutConfig.fromId("2x5"))
        assertEquals(CutConfig(20, 20), CutConfig.fromId("20x20"))
        assertEquals(CutConfig(20, 20), CutConfig.fromId("25x30"))
        assertEquals(CutConfig.DEFAULT, CutConfig.fromId(null))
        assertEquals(CutConfig.DEFAULT, CutConfig.fromId("invalid"))
    }

    @Test
    fun allowsUpToTwentyByTwentyAndFlagsLargeBatches() {
        assertEquals(CutConfig(4, 10), CutConfig(4, 4).withCols(10))
        assertEquals(CutConfig(20, 20), CutConfig(20, 1).withCols(20))
        assertFalse(CutConfig(4, 5).isLargeBatch)
        assertTrue(CutConfig(5, 5).isLargeBatch)
        assertTrue(CutConfig(20, 20).isLargeBatch)
    }

    @Test
    fun oneByOneIsMarkedInvalid() {
        assertFalse(CutConfig(1, 1).isValid)
        assertTrue(CutConfig(1, 2).isValid)
        assertTrue(CutConfig(2, 1).isValid)
        assertTrue(CutConfig(20, 20).isValid)
    }

    @Test
    fun fromStoredValuesPrefersRowsAndColsThenLegacy() {
        assertEquals(CutConfig(2, 6), CutConfig.fromStoredValues(2, 6, "x_3", 2))
        assertEquals(CutConfig(1, 3), CutConfig.fromStoredValues(null, null, "x_3", 2))
        assertEquals(CutConfig(2, 2), CutConfig.fromStoredValues(null, null, null, 2))
        assertEquals(CutConfig(3, 3), CutConfig.fromStoredValues(null, null, null, 3))
        assertEquals(CutConfig.DEFAULT, CutConfig.fromStoredValues(null, null, null, null))
    }
}
