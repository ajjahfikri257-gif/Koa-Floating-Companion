package com.koa.floating

import org.junit.Assert.assertEquals
import org.junit.Test

class KoaRenderTransformTest {
    @Test
    fun idleScaleKeepsMascotAtItsDesignedSize() {
        val transform = KoaRenderTransform.from(0f, 0f, 0f)
        assertEquals(1f, transform.scaleX, 0.0001f)
        assertEquals(1f, transform.scaleY, 0.0001f)
    }

    @Test
    fun pressSquashesVerticallyAndExpandsHorizontally() {
        val transform = KoaRenderTransform.from(1f, 0f, 0f)
        assertEquals(1.045f, transform.scaleX, 0.0001f)
        assertEquals(0.91f, transform.scaleY, 0.0001f)
    }

    @Test
    fun menuExpansionStretchesTheModelHorizontally() {
        val transform = KoaRenderTransform.from(0f, 1f, 0f)
        assertEquals(6.5625f, transform.scaleX, 0.0001f)
        assertEquals(1.25f, transform.scaleY, 0.0001f)
    }

    @Test
    fun allInputsAreClamped() {
        val transform = KoaRenderTransform.from(4f, -2f, 2f)
        assertEquals(1.045f, transform.scaleX, 0.0001f)
        assertEquals(0.91f, transform.scaleY, 0.0001f)
    }
}
