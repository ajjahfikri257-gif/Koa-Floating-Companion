package com.koa.floating

import org.junit.Assert.assertEquals
import org.junit.Test

class KoaOverlayBoundsTest {
    @Test fun clampsHorizontalOffsetForCenteredOverlay() {
        val position = KoaOverlayBounds.clamp(
            x = 500,
            y = 0,
            screenWidthPx = 1080,
            screenHeightPx = 2400,
            overlayWidthPx = 720,
            overlayHeightPx = 220
        )
        assertEquals(180, position.x)
    }

    @Test fun clampsVerticalPositionToVisibleScreen() {
        val position = KoaOverlayBounds.clamp(
            x = 0,
            y = 3000,
            screenWidthPx = 1080,
            screenHeightPx = 2400,
            overlayWidthPx = 200,
            overlayHeightPx = 220
        )
        assertEquals(2180, position.y)
    }

    @Test fun oversizedOverlayNeverGetsNegativeBounds() {
        val position = KoaOverlayBounds.clamp(
            x = -500,
            y = -20,
            screenWidthPx = 300,
            screenHeightPx = 180,
            overlayWidthPx = 420,
            overlayHeightPx = 220
        )
        assertEquals(0, position.x)
        assertEquals(0, position.y)
    }
}
