package com.koa.floating

import org.junit.Assert.assertEquals
import org.junit.Test

class KoaMorphWeightsTest {
    @Test
    fun mapsPressMenuWobbleAndIdleToNamedShapeKeys() {
        val weights = KoaMorphWeights.from(
            pressProgress = 1f,
            menuProgress = 1f,
            wobble = -0.5f,
            idlePulse = 0.25f
        )
        assertEquals(0.45f, weights["PressSquash"]!!, 0.0001f)
        assertEquals(1f, weights["WideStretch"]!!, 0.0001f)
        assertEquals(0.7f, weights["WobbleLeft"]!!, 0.0001f)
        assertEquals(0f, weights["WobbleRight"]!!, 0.0001f)
        assertEquals(0.25f, weights["Recover"]!!, 0.0001f)
        assertEquals(0.125f, weights["IdlePulse"]!!, 0.0001f)
    }

    @Test
    fun clampsMorphWeightsToSupportedRange() {
        val weights = KoaMorphWeights.from(2f, -1f, -4f, 2f)
        assertEquals(0.45f, weights["PressSquash"]!!, 0.0001f)
        assertEquals(0f, weights["WideStretch"]!!, 0.0001f)
        assertEquals(1f, weights["WobbleLeft"]!!, 0.0001f)
        assertEquals(0.5f, weights["IdlePulse"]!!, 0.0001f)
    }
}
