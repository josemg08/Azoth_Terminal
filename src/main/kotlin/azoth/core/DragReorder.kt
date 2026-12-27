package azoth.core

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * One tab drag, as plain data: the pointer went [dx] px sideways from the tab at [from]; tabs are [width] px wide, [count] of them.
 * Under [threshold] px it is still a click (nothing moves, the tab is selected as usual). A cancelled drag is simply dropped
 * without calling [drop]. Group limits (pinned stay left) are applied by [TabList.move], not here.
 */
data class DragReorder(val from: Int, val width: Float, val count: Int, val threshold: Float, val dx: Float = 0f) {
    fun moved(dx: Float) = copy(dx = dx)

    /** True once the pointer went far enough for this to be a drag and not a click. */
    val isDrag: Boolean get() = abs(dx) >= threshold

    /** The index the tab would take: the nearest slot to where its centre is now. */
    val target: Int get() = (from + (dx / width).roundToInt()).coerceIn(0, count - 1)

    /** The index to move to on release, or null when it was only a click. */
    fun drop(): Int? = if (isDrag) target else null
}
