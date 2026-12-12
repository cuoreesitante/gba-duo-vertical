package com.khumam.gbaduo.companion

/**
 * Split view on a one-screen device held upright: the game on top, the companion docked below it.
 *
 * Packs are laid out for the Thor's second screen (1240 x 1080), so the companion gets that shape at the
 * screen's full width when it fits, and the game takes the rest. Neither part gets less than
 * [MIN_SHARE] of the height.
 */
object SplitLayout {

    private const val PACK_WIDTH = 1240
    private const val PACK_HEIGHT = 1080
    private const val MIN_SHARE = 0.4f

    /** Split only when the screen is taller than it is wide. */
    fun applies(width: Int, height: Int): Boolean = width > 0 && height > width

    /** The companion's height, in px, on a screen of [width] x [height]; the game gets the rest. */
    fun companionHeight(width: Int, height: Int): Int {
        val ideal = width.toLong() * PACK_HEIGHT / PACK_WIDTH
        val min = (height * MIN_SHARE).toInt()
        val max = height - min
        return ideal.toInt().coerceIn(min, max)
    }
}
