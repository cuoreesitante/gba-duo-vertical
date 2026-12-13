package com.khumam.gbaduo.companion

/**
 * Split view on a one-screen device held upright: from the top, the game, the touch control strip (none while a
 * controller is connected) and the companion.
 *
 * The game gets the GBA's 3:2 at the screen's full width, but never more than [MAX_GAME_SHARE] of what the strip
 * leaves; the companion takes the rest and scales its pack into it.
 */
object SplitLayout {

    private const val MAX_GAME_SHARE = 0.55f

    /** Heights, in px, from the top: game, control strip, companion. */
    data class Parts(val game: Int, val strip: Int, val companion: Int)

    /** Split only when the screen is taller than it is wide. */
    fun applies(width: Int, height: Int): Boolean = width > 0 && height > width

    /** The parts of a [width] x [height] px screen, with a control strip of [strip] px (0 for none). */
    fun parts(width: Int, height: Int, strip: Int): Parts {
        val stripHeight = strip.coerceIn(0, height / 3)
        val available = height - stripHeight
        val game = minOf(width.toLong() * 2 / 3, (available * MAX_GAME_SHARE).toLong()).toInt()
        return Parts(game, stripHeight, available - game)
    }
}
