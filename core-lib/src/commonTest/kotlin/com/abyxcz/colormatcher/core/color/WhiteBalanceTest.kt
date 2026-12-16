package com.abyxcz.colormatcher.core.color

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WhiteBalanceTest {
    private val grayCard = Srgb(119, 119, 119)

    @Test
    fun theReferenceIsCorrectedToItsKnownColor() {
        val warmCard = Srgb(140, 118, 92) // a gray card under warm light
        val balance = assertNotNull(WhiteBalance.fromReference(warmCard, grayCard))
        assertEquals(grayCard, balance.correct(warmCard))
    }

    @Test
    fun theSameGainsMoveOtherColorsTheSameWay() {
        val warmCard = Srgb(140, 118, 92)
        val balance = assertNotNull(WhiteBalance.fromReference(warmCard, grayCard))
        val clay = balance.correct(Srgb(200, 120, 60))
        // Warm light pushed red up and blue down; the correction pulls them back.
        assertTrue(clay.r < 200, "red should drop: $clay")
        assertTrue(clay.b > 60, "blue should rise: $clay")
    }

    @Test
    fun aNeutralObservationChangesNothing() {
        val balance = assertNotNull(WhiteBalance.fromReference(grayCard, grayCard))
        assertEquals(Srgb(200, 120, 60), balance.correct(Srgb(200, 120, 60)))
    }

    @Test
    fun refusesADarkOrClippedCard() {
        assertNull(WhiteBalance.fromReference(Srgb(10, 60, 60), grayCard))
        assertNull(WhiteBalance.fromReference(Srgb(255, 240, 230), grayCard))
    }

    @Test
    fun noneChangesNothing() {
        assertEquals(Srgb(12, 34, 56), WhiteBalance.NONE.correct(Srgb(12, 34, 56)))
    }

    @Test
    fun refusesAShadowedCard() {
        // 26 against 119 asked for ×17.8, enough to push most clays past white.
        assertNull(WhiteBalance.fromReference(Srgb(26, 26, 26), grayCard))
    }

    @Test
    fun aGainMayBeTwoStopsEitherWayAndNoMore() {
        assertNotNull(WhiteBalance.fromReference(Srgb(61, 61, 61), grayCard)) // ×3.95
        assertNull(WhiteBalance.fromReference(Srgb(60, 60, 60), grayCard)) // ×4.08
        assertNotNull(WhiteBalance.fromReference(Srgb(222, 222, 222), grayCard)) // ×0.2525
        assertNull(WhiteBalance.fromReference(Srgb(224, 224, 224), grayCard)) // ×0.2475
    }

    @Test
    fun knowsWhenACorrectionPassesWhite() {
        val balance = assertNotNull(WhiteBalance.fromReference(Srgb(140, 118, 92), grayCard))
        // Blue gain 1.724: blue 200 lands at 0.996 linear, 230 at 1.364.
        assertFalse(balance.clips(Srgb(100, 100, 200)))
        assertTrue(balance.clips(Srgb(100, 100, 230)))
    }
}
