package azoth.core

import kotlin.math.min
import kotlin.math.roundToInt

/** Where and how big the background icon is drawn. */
object IconGeometry {
    const val SHARE = 0.6

    /** Side of the square: 60% of the smaller of width and height (0 when there is no room). */
    fun squareSize(w: Int, h: Int): Int = if (w <= 0 || h <= 0) 0 else (SHARE * min(w, h)).roundToInt()

    data class Square(val x: Int, val y: Int, val size: Int)

    /** The square, centered in a [w] x [h] area. */
    fun centered(w: Int, h: Int): Square {
        val s = squareSize(w, h)
        return Square((w - s) / 2, (h - s) / 2, s)
    }

    /** An image of [w] x [h] scaled to fit a [box] square, aspect kept, centered: its size and offset inside the square. */
    data class Fit(val w: Float, val h: Float, val x: Float, val y: Float)

    fun fit(w: Float, h: Float, box: Int): Fit {
        if (w <= 0f || h <= 0f) return Fit(box.toFloat(), box.toFloat(), 0f, 0f)
        val k = min(box / w, box / h)
        val fw = w * k
        val fh = h * k
        return Fit(fw, fh, (box - fw) / 2f, (box - fh) / 2f)
    }
}
