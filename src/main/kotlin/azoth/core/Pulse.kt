package azoth.core

import kotlin.math.PI
import kotlin.math.cos

/** The busy dot's fade: opacity between [min] and 1 along a cosine, so it eases in and out. */
object Pulse {
    const val PERIOD_MS = 1200L
    const val MIN_ALPHA = 0.25f

    /** Opacity at [timeMs]: 1 at the start of each period, [min] half a period later, smooth in between. */
    fun alphaAt(timeMs: Long, periodMs: Long = PERIOD_MS, min: Float = MIN_ALPHA): Float {
        val phase = (timeMs % periodMs).toDouble() / periodMs
        val mid = (1f + min) / 2
        return (mid + (1f - min) / 2 * cos(2 * PI * phase)).toFloat()
    }
}
