package com.rerokutosei.chimera.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SplitConfigTest {

    @Test
    fun fromIdParsesDimensionsAndLegacyPresets() {
        assertEquals(SplitConfig(2, 2), SplitConfig.fromId("grid_4"))
        assertEquals(SplitConfig(2, 2), SplitConfig.fromId("2"))
        assertEquals(SplitConfig(3, 3), SplitConfig.fromId("grid_9"))
        assertEquals(SplitConfig(3, 3), SplitConfig.fromId("3"))
        assertEquals(SplitConfig(1, 3), SplitConfig.fromId("x_3"))
        assertEquals(SplitConfig(1, 4), SplitConfig.fromId("x_4"))
        assertEquals(SplitConfig(2, 5), SplitConfig.fromId("2x5"))
        assertEquals(SplitConfig(20, 20), SplitConfig.fromId("20x20"))
        assertEquals(SplitConfig(20, 20), SplitConfig.fromId("25x30"))
        assertEquals(SplitConfig.DEFAULT, SplitConfig.fromId(null))
        assertEquals(SplitConfig.DEFAULT, SplitConfig.fromId("invalid"))
    }

    @Test
    fun allowsUpToTwentyByTwentyAndFlagsLargeBatches() {
        assertEquals(SplitConfig(4, 10), SplitConfig(4, 4).withCols(10))
        assertEquals(SplitConfig(20, 20), SplitConfig(20, 1).withCols(20))
        assertFalse(SplitConfig(4, 5).isLargeBatch)
        assertTrue(SplitConfig(5, 5).isLargeBatch)
        assertTrue(SplitConfig(20, 20).isLargeBatch)
    }

    @Test
    fun oneByOneIsMarkedInvalid() {
        assertFalse(SplitConfig(1, 1).isValid)
        assertTrue(SplitConfig(1, 2).isValid)
        assertTrue(SplitConfig(2, 1).isValid)
        assertTrue(SplitConfig(20, 20).isValid)
    }

    @Test
    fun fromStoredValuesPrefersRowsAndColsThenLegacy() {
        assertEquals(SplitConfig(2, 6), SplitConfig.fromStoredValues(2, 6, "x_3", 2))
        assertEquals(SplitConfig(1, 3), SplitConfig.fromStoredValues(null, null, "x_3", 2))
        assertEquals(SplitConfig(2, 2), SplitConfig.fromStoredValues(null, null, null, 2))
        assertEquals(SplitConfig(3, 3), SplitConfig.fromStoredValues(null, null, null, 3))
        assertEquals(SplitConfig.DEFAULT, SplitConfig.fromStoredValues(null, null, null, null))
    }
}
