package com.koa.floating

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KoaAnimationCatalogTest {
    @Test
    fun catalogContainsOneHundredUniqueReusableClips() {
        assertEquals(100, KoaAnimationCatalog.clips.size)
        assertEquals(100, KoaAnimationCatalog.clips.map { it.id }.toSet().size)
    }

    @Test
    fun everyClipHasValidDurationAndOrderedKeyframes() {
        KoaAnimationCatalog.clips.forEach { clip ->
            assertTrue(clip.durationMs > 0L)
            assertTrue(clip.keyframes.size >= 3)
            assertEquals(0f, clip.keyframes.first().time, 0.0001f)
            assertEquals(1f, clip.keyframes.last().time, 0.0001f)
            assertTrue(clip.keyframes.zipWithNext().all { it.first.time <= it.second.time })
        }
    }

    @Test
    fun playerSamplesAndFinishesOneShotClips() {
        val player = KoaAnimationPlayer()
        assertTrue(player.play("touch_poke", 1_000L))
        assertNotNull(player.sample(1_000L))
        assertFalse(player.isFinished(1_100L))
        assertTrue(player.isFinished(10_000L))
    }

    @Test
    fun loopingIdleClipDoesNotFinish() {
        val player = KoaAnimationPlayer()
        assertTrue(player.play("gaze_follow_finger", 5_000L))
        assertFalse(player.isFinished(50_000L))
    }
}
