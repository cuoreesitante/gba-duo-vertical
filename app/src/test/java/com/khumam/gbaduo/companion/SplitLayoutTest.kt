package com.khumam.gbaduo.companion

import com.khumam.gbaduo.companion.SplitLayout.Parts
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
    fun aTabletGivesTheGameFullWidthThreeByTwoAndTheCompanionTheRest() {
        // 2560 x 1600 held upright, with a 383 px strip: the game is 1600 x 1067.
        assertEquals(Parts(game = 1066, strip = 383, companion = 1111), SplitLayout.parts(width = 1600, height = 2560, strip = 383))
    }

    @Test
    fun withoutAStripTheCompanionGetsItsSpace() {
        assertEquals(Parts(game = 1066, strip = 0, companion = 1494), SplitLayout.parts(width = 1600, height = 2560, strip = 0))
    }

    @Test
    fun onAWiderScreenTheGameIsCappedSoTheCompanionKeepsRoom() {
        // A Fold 8 held upright (1848 x 2448): 3:2 would be 1232 tall, capped at 55% of what the strip leaves.
        assertEquals(Parts(game = 1126, strip = 400, companion = 922), SplitLayout.parts(width = 1848, height = 2448, strip = 400))
    }

    @Test
    fun theStripNeverTakesMoreThanAThird() {
        assertEquals(800, SplitLayout.parts(width = 1600, height = 2400, strip = 5000).strip)
    }
}
