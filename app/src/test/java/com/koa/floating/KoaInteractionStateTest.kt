package com.koa.floating

import org.junit.Assert.assertEquals
import org.junit.Test

class KoaInteractionStateTest {
    @Test fun startsAsSphere() {
        val state = KoaInteractionState()
        assertEquals(KoaMode.SPHERE_IDLE, state.mode)
    }

    @Test fun tapStartsMenuTransition() {
        val state = KoaInteractionState()
        assertEquals(KoaMode.TRANSFORMING_TO_MENU, state.onTap())
        assertEquals(KoaMode.MENU_OPEN, state.onTransitionFinished())
    }

    @Test fun tapOnOpenMenuStartsClosingTransition() {
        val state = KoaInteractionState()
        state.onTap()
        state.onTransitionFinished()
        assertEquals(KoaMode.TRANSFORMING_TO_SPHERE, state.onTap())
        assertEquals(KoaMode.SPHERE_IDLE, state.onTransitionFinished())
    }

    @Test fun pressAndReleaseOnlyAffectIdleSphere() {
        val state = KoaInteractionState()
        assertEquals(KoaMode.SPHERE_PRESSED, state.onPress(true))
        assertEquals(KoaMode.SPHERE_IDLE, state.onPress(false))
    }

    @Test fun transitionGeometryClampsProgress() {
        val state = KoaInteractionState()
        val start = state.geometry(-1f)
        val end = state.geometry(2f)
        assertEquals(1f, start.widthFactor, 0.001f)
        assertEquals(1f, start.heightFactor, 0.001f)
        assertEquals(4.2f, end.widthFactor, 0.001f)
        assertEquals(1.25f, end.heightFactor, 0.001f)
    }

    @Test fun repeatedTapDuringTransitionDoesNotReverseIt() {
        val state = KoaInteractionState()
        state.onTap()
        assertEquals(KoaMode.TRANSFORMING_TO_MENU, state.onTap())
    }
}
