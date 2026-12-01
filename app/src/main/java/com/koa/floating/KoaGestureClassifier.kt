package com.koa.floating

sealed class Gesture {
    object Tap : Gesture()
    data class Drag(val deltaX: Float, val deltaY: Float) : Gesture()
    object None : Gesture()
}

/** Separates a tap from a drag using Android's configured touch-slop distance. */
class KoaGestureClassifier(private val touchSlopPx: Float) {
    private var isDown = false
    private var isDragging = false
    private var downX = 0f
    private var downY = 0f
    private var lastX = 0f
    private var lastY = 0f

    fun onDown(x: Float, y: Float) {
        isDown = true
        isDragging = false
        downX = x
        downY = y
        lastX = x
        lastY = y
    }

    fun onMove(x: Float, y: Float): Gesture {
        if (!isDown) return Gesture.None
        if (!isDragging) {
            val dx = x - downX
            val dy = y - downY
            if (dx * dx + dy * dy <= touchSlopPx * touchSlopPx) return Gesture.None
            isDragging = true
        }
        val deltaX = x - lastX
        val deltaY = y - lastY
        lastX = x
        lastY = y
        return Gesture.Drag(deltaX, deltaY)
    }

    fun onUp(x: Float, y: Float): Gesture {
        if (!isDown) return Gesture.None
        isDown = false
        return if (isDragging) Gesture.None else Gesture.Tap
    }
}
