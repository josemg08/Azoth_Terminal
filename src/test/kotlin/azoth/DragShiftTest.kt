package azoth

import azoth.core.DragReorder
import azoth.core.TabList
import azoth.core.shiftOf
import kotlin.test.Test
import kotlin.test.assertEquals

class DragShiftTest {
    private val three = TabList.first("a").add("b").add("c")
    private fun drag(from: Int, dx: Float) = DragReorder(from, width = 100f, count = 3, threshold = 8f, dx = dx)
    private fun shifts(d: DragReorder, list: TabList) = (0..2).map { d.shiftOf(it, list) }

    @Test fun aSmallMoveShiftsNothing() = assertEquals(listOf(0f, 0f, 0f), shifts(drag(0, 5f), three))

    @Test fun neighboursSlideAsideAsTheTabPasses() {
        assertEquals(listOf(160f, -100f, -100f), shifts(drag(0, 160f), three))
        assertEquals(listOf(100f, 100f, -160f), shifts(drag(2, -160f), three))
    }

    @Test fun aPinnedTabStaysInItsGroup() {
        val pinned = three.pin(0)
        assertEquals(listOf(0f, 0f, 0f), shifts(drag(0, 250f), pinned))
    }
}
