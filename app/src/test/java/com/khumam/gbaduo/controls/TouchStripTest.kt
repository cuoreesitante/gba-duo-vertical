package com.khumam.gbaduo.controls

import com.khumam.gbaduo.emu.GbaKeys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class TouchStripTest {

    /** A strip as the split view makes it: [widthPx] wide at [density] px per dp. */
    private fun strip(widthPx: Int, density: Float): TouchLayout {
        val width = widthPx.toFloat()
        val height = TouchStrip.heightDp(width / density) * density
        return TouchLayout(width, height, density, TouchStrip.positions(width, height, density), TouchStrip.radius(width, height, density))
    }

    /** Legion Y700 upright and Fold 8 unfolded upright (wide); Fold 8 folded, a 411 dp and a 360 dp phone (narrow). */
    private val wide = listOf(strip(1600, 2.25f), strip(1848, 2.625f))
    private val narrow = listOf(strip(1248, 2.625f), strip(1080, 2.625f), strip(1080, 3f))
    private val strips = wide + narrow

    private data class Box(val name: String, val left: Float, val top: Float, val right: Float, val bottom: Float) {
        fun overlaps(o: Box) = left < o.right && o.left < right && top < o.bottom && o.top < bottom
    }

    private fun boxes(l: TouchLayout): List<Box> =
        l.rounds.map { Box(it.label, it.cx - it.r, it.cy - it.r, it.cx + it.r, it.cy + it.r) } +
            l.pills.map { Box(it.label, it.left, it.top, it.right, it.bottom) } +
            Box("DPAD", l.dpadX - l.dpadR, l.dpadY - l.dpadR, l.dpadX + l.dpadR, l.dpadY + l.dpadR)

    @Test
    fun everyButtonFitsInsideTheStrip() {
        for (l in strips) for (b in boxes(l)) {
            assertTrue("${b.name} in ${l.width}x${l.height}", b.left >= 0 && b.top >= 0 && b.right <= l.width && b.bottom <= l.height)
        }
    }

    @Test
    fun noButtonsOverlap() {
        for (l in strips) {
            val all = boxes(l)
            for (i in all.indices) for (j in i + 1 until all.size) {
                assertFalse("${all[i].name} overlaps ${all[j].name}", all[i].overlaps(all[j]))
            }
        }
    }

    @Test
    fun onAWideStripTheDpadAndFaceButtonsSitInFromTheEdges() {
        for (l in wide) {
            assertTrue(l.dpadX - l.dpadR > l.width * 0.1f)
            assertTrue(l.a.cx + l.a.r < l.width * 0.9f)
        }
    }

    @Test
    fun theShouldersSitAboveTheDpadAndFaceButtons() {
        for (l in strips) {
            assertTrue(l.l.bottom < l.dpadY - l.dpadR)
            assertTrue(l.rShoulder.bottom < l.a.cy - l.a.r)
            assertTrue(l.select.bottom < l.start.top)
        }
    }

    @Test
    fun aWideStripHasBiggerButtonsThanANarrowOne() {
        for (w in wide) for (n in narrow) assertTrue(w.r / w.margin > n.r / n.margin)   // margin is 20 dp, so this compares dp
    }

    @Test
    fun theFaceButtonsMirrorTheDpad() {
        for (l in wide) assertEquals(l.width - l.dpadX, (l.a.cx + l.b.cx) / 2, 1f)
    }

    @Test
    fun touchesHitTheButtonsWhereTheyAreDrawn() {
        for (l in strips) {
            assertEquals(GbaKeys.A, l.hit(l.a.cx, l.a.cy))
            assertEquals(GbaKeys.B, l.hit(l.b.cx, l.b.cy))
            assertEquals(GbaKeys.UP, l.hit(l.dpadX, l.dpadY - l.dpadR * 0.8f))
            assertEquals(GbaKeys.START, l.hit(l.start.cx, l.start.cy))
            assertEquals(TouchLayout.MENU, l.hit(l.menu.cx, l.menu.cy))
            assertTrue(hypot(l.a.cx - l.b.cx, l.a.cy - l.b.cy) > l.a.r * 2)
        }
    }
}
