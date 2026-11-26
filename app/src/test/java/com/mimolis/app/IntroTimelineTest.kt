package com.mimolis.app

import org.junit.Assert.assertEquals
import org.junit.Test

class IntroTimelineTest {

    @Test
    fun testIntroTimelineDurations() {
        assertEquals(800L, IntroAnimationController.ENTRANCE_DURATION)
        assertEquals(3000L, IntroAnimationController.HOLD_DURATION)
        assertEquals(400L, IntroAnimationController.DISSOLVE_DURATION)
        assertEquals(100L, IntroAnimationController.BG_FADE_START_OFFSET)
        assertEquals(400L, IntroAnimationController.BG_FADE_DURATION)
        assertEquals(200L, IntroAnimationController.BLACK_HOLD_DURATION)

        assertEquals(4500L, IntroAnimationController.TOTAL_DURATION)
    }
}
