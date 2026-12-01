package com.koa.floating

import org.junit.Assert.assertEquals
import org.junit.Test

class KoaGestureClassifierTest {
    @Test fun movementBelowTouchSlopIsTap() {
        val classifier = KoaGestureClassifier(touchSlopPx = 8f)
        classifier.onDown(10f, 10f)
        assertEquals(Gesture.None, classifier.onMove(14f, 13f))
        assertEquals(Gesture.Tap, classifier.onUp(14f, 13f))
    }

    @Test fun movementBeyondTouchSlopBecomesDrag() {
        val classifier = KoaGestureClassifier(touchSlopPx = 8f)
        classifier.onDown(10f, 10f)
        assertEquals(Gesture.Drag(10f, 0f), classifier.onMove(20f, 10f))
    }

    @Test fun dragReleaseNeverEmitsTap() {
        val classifier = KoaGestureClassifier(touchSlopPx = 8f)
        classifier.onDown(10f, 10f)
        classifier.onMove(25f, 10f)
        assertEquals(Gesture.None, classifier.onUp(25f, 10f))
    }

    @Test fun dragDeltaIsIncremental() {
        val classifier = KoaGestureClassifier(touchSlopPx = 4f)
        classifier.onDown(0f, 0f)
        assertEquals(Gesture.Drag(6f, 0f), classifier.onMove(6f, 0f))
        assertEquals(Gesture.Drag(3f, 2f), classifier.onMove(9f, 2f))
    }
}
