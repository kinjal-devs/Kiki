package com.kinjaldevs.kiki

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoEditorMathTest {
    @Test
    fun neutralAdjustmentsProduceIdentityColorMatrix() {
        val expected = floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
        assertArrayEquals(expected, colorMatrixValues(PhotoEdits()), 0.0001f)
    }

    @Test
    fun zeroSaturationUsesLuminanceForEveryOutputChannel() {
        val matrix = colorMatrixValues(PhotoEdits(saturation = 0f))
        assertEquals(matrix[0], matrix[1], 0.0001f)
        assertEquals(matrix[1], matrix[2], 0.0001f)
        assertEquals(matrix[5], matrix[6], 0.0001f)
        assertEquals(matrix[6], matrix[7], 0.0001f)
        assertEquals(matrix[10], matrix[11], 0.0001f)
        assertEquals(matrix[11], matrix[12], 0.0001f)
    }

    @Test
    fun sampleSizeKeepsDecodedDimensionsWithinRequestedLimit() {
        val sample = calculateSampleSize(12000, 8000, 4096)
        assertTrue(sample >= 2)
        assertTrue(12000 / sample <= 4096)
        assertTrue(8000 / sample <= 4096)
    }

    @Test
    fun brightnessAndWarmthAdjustmentsChangeColorOffsets() {
        val neutral = colorMatrixValues(PhotoEdits())
        val adjusted = colorMatrixValues(PhotoEdits(brightness = 0.2f, warmth = 0.5f))
        assertTrue(neutral[4] != adjusted[4])
        assertTrue(neutral[14] != adjusted[14])
    }
}
