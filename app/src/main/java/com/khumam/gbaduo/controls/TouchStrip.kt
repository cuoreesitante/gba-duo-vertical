package com.khumam.gbaduo.controls

/**
 * The touch controller as a strip between the game and the companion (split view, device held upright).
 *
 * L, the menu button and R make a top row; the D-pad and A/B sit under it, mirrored about the middle and in from the
 * edges where the thumbs of two hands holding the sides reach; Select and Start are stacked in the middle.
 *
 * Wide screens (a tablet, or a Fold unfolded) get a taller strip with bigger buttons; narrow ones (a phone, or a
 * Fold's cover screen), below [NARROW_BELOW_DP], keep the buttons at their smallest.
 */
object TouchStrip {

    const val NARROW_BELOW_DP = 600f
    private const val WIDE_HEIGHT_DP = 240f
    private const val NARROW_HEIGHT_DP = 200f
    private const val WIDE_RADIUS_DP = 34f

    private fun narrow(width: Float, density: Float) = width / density < NARROW_BELOW_DP

    /** The strip's height, in dp, on a screen [widthDp] wide. */
    fun heightDp(widthDp: Float): Float = if (widthDp < NARROW_BELOW_DP) NARROW_HEIGHT_DP else WIDE_HEIGHT_DP

    /** Face-button radius, in px, for a strip of [width] x [height] px; [density] is px per dp. */
    fun radius(width: Float, height: Float, density: Float): Float =
        if (narrow(width, density)) TouchLayout.faceRadius(height, density) else WIDE_RADIUS_DP * density

    /** Button centres for a strip of [width] x [height] px, laid out for [radius] (see TouchLayout's sizes). */
    fun positions(width: Float, height: Float, density: Float): Map<TouchButton, TouchPosition> {
        val r = radius(width, height, density)
        val edge = 12f * density
        val gap = 4f * density
        val shoulderW = r * 3.4f
        val shoulderH = r * 1.5f
        val dpadR = r * 2.3f
        val smallW = r * 2.2f
        val smallH = r * 0.85f

        val topRow = edge + shoulderH / 2
        val shoulderBottom = edge + shoulderH
        val dpadY = height - edge - dpadR
        // Under the shoulders if the strip is tall enough, otherwise beside them; never into the middle column.
        val clearOfShoulder = if (dpadY - dpadR >= shoulderBottom + gap) edge * 2 + dpadR else edge + shoulderW + gap + dpadR
        val dpadX = maxOf(width * 0.24f, clearOfShoulder).coerceAtMost(width / 2 - smallW / 2 - gap - dpadR)
        // A above and right of B, the pair mirroring the D-pad.
        val aX = minOf(width - edge * 2 - r, width - dpadX + r * 1.2f)
        val aY = shoulderBottom + r * 0.6f + r
        val startY = height - edge - smallH / 2 - gap
        val selectY = startY - smallH - r * 0.4f

        fun at(x: Float, y: Float) = TouchPosition(x / width, y / height)
        return mapOf(
            TouchButton.L to at(edge + shoulderW / 2, topRow),
            TouchButton.R to at(width - edge - shoulderW / 2, topRow),
            TouchButton.MENU to at(width / 2, topRow),
            TouchButton.DPAD to at(dpadX, dpadY),
            TouchButton.A to at(aX, aY),
            TouchButton.B to at(aX - r * 2.4f, aY + r * 1.7f),
            TouchButton.SELECT to at(width / 2, selectY),
            TouchButton.START to at(width / 2, startY),
        )
    }
}
