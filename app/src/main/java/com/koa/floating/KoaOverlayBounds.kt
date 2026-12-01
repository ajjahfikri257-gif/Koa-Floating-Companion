package com.koa.floating

data class OverlayPosition(val x: Int, val y: Int)

/** Keeps a horizontally centered overlay's offset and vertical position on-screen. */
object KoaOverlayBounds {
    fun clamp(
        x: Int,
        y: Int,
        screenWidthPx: Int,
        screenHeightPx: Int,
        overlayWidthPx: Int,
        overlayHeightPx: Int
    ): OverlayPosition {
        val horizontalLimit = (screenWidthPx - overlayWidthPx).coerceAtLeast(0) / 2
        val verticalLimit = (screenHeightPx - overlayHeightPx).coerceAtLeast(0)
        return OverlayPosition(
            x = x.coerceIn(-horizontalLimit, horizontalLimit),
            y = y.coerceIn(0, verticalLimit)
        )
    }
}
