package com.khumam.gbaduo.companion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SplitLayoutTest {

    @Test
    fun onlyATallerThanWideScreenIsSplit() {
        assertTrue(SplitLayout.applies(width = 1600, height = 2560))
        assertFalse(SplitLayout.applies(width = 2560, height = 1600))
        assertFalse(SplitLayout.applies(width = 1600, height = 1600))
        assertFalse(SplitLayout.applies(width = 0, height = 0))
    }

    @Test
    fun theCompanionGetsThePackShapeAtFullWidthWhenItFits() {
        // A 2560 x 1600 tablet held upright: 1600 * 1080 / 1240 = 1393, the game keeps 1167 (room for 1600 x 1067).
        assertEquals(1393, SplitLayout.companionHeight(width = 1600, height = 2560))
    }

    @Test
    fun neitherPartGetsLessThanTwoFifthsOfTheHeight() {
        // A narrow phone: the pack shape would be too short, so the companion gets the minimum.
        assertEquals(960, SplitLayout.companionHeight(width = 1080, height = 2400))
        // A squarish screen: the pack shape would crowd the game out, so the game keeps its minimum.
        assertEquals(840, SplitLayout.companionHeight(width = 1300, height = 1400))
    }
}
