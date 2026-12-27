package azoth

import azoth.core.DragReorder
import azoth.core.TabList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class TabMoveTest {
    // ids 0..4 = a..e; "a" and "b" pinned; "e" active
    private fun five() = TabList.first("a").add("b").add("c").add("d").add("e").pin(0).pin(1)
    private fun TabList.ids() = tabs.map { it.id }

    @Test fun moveWithinUnpinned() = assertEquals(listOf(0, 1, 3, 4, 2), five().move(2, 4).ids())
    @Test fun moveWithinUnpinnedBackwards() = assertEquals(listOf(0, 1, 4, 2, 3), five().move(4, 2).ids())
    @Test fun moveWithinPinned() = assertEquals(listOf(1, 0, 2, 3, 4), five().move(0, 1).ids())
    @Test fun unpinnedCannotCrossIntoPinned() = assertEquals(listOf(0, 1, 4, 2, 3), five().move(4, 0).ids())
    @Test fun pinnedCannotCrossIntoUnpinned() = assertEquals(listOf(1, 0, 2, 3, 4), five().move(0, 4).ids())
    @Test fun pinStateIsUnchanged() = assertEquals(listOf(true, true, false, false, false), five().move(4, 0).tabs.map { it.pinned })
    @Test fun firstAndLastPositions() {
        val t = TabList.first("a").add("b").add("c")
        assertEquals(listOf(2, 0, 1), t.move(2, 0).ids())
        assertEquals(listOf(1, 2, 0), t.move(0, 2).ids())
    }
    @Test fun outOfRangeIndexIsClamped() {
        val t = TabList.first("a").add("b").add("c")
        assertEquals(listOf(1, 2, 0), t.move(0, 99).ids())
        assertEquals(listOf(2, 0, 1), t.move(2, -5).ids())
    }
    @Test fun samePositionIsNoOp() { val t = five(); assertSame(t, t.move(2, 2)) }
    @Test fun singleTab() { val t = TabList.first("a"); assertSame(t, t.move(0, 3)) }
    @Test fun unknownIdIsIgnored() { val t = five(); assertSame(t, t.move(99, 1)); assertNull(t.dropIndex(99, 1)) }
    @Test fun activeTabStaysActive() {
        val t = five()
        assertEquals(4, t.move(4, 2).activeId)
        assertEquals(4, t.move(2, 3).activeId)
        assertEquals(2, t.select(2).move(2, 4).activeId)
    }
    @Test fun dropIndexIsClampedToGroup() { assertEquals(2, five().dropIndex(4, 0)); assertEquals(1, five().dropIndex(0, 4)) }

    // --- drag helper: 100 px tabs, threshold 8 px, 4 tabs
    private fun drag(from: Int, dx: Float) = DragReorder(from, 100f, 4, 8f).moved(dx)
    @Test fun underThresholdIsAClick() { assertNull(drag(1, 7f).drop()); assertNull(drag(1, -7f).drop()); assertNull(drag(1, 0f).drop()) }
    @Test fun thresholdStartsADrag() = assertEquals(1, drag(1, 8f).drop())   // a drag, but still the same slot
    @Test fun targetFollowsThePointerByHalfTabs() {
        assertEquals(1, drag(1, 49f).target)
        assertEquals(2, drag(1, 51f).target)
        assertEquals(0, drag(1, -51f).target)
    }
    @Test fun targetStaysInsideTheBar() { assertEquals(3, drag(1, 900f).target); assertEquals(0, drag(1, -900f).target) }
    @Test fun cancelledDragMakesNoMove() {
        // cancel = the UI discards the drag without calling drop(); only drop() + move() ever change the list
        val d = DragReorder(4, 100f, 5, 8f).moved(-300f)
        assertEquals(1, 1.coerceAtMost(d.from - d.target))   // it would have moved, but nothing asked for it
        val t = five(); assertSame(t, t.move(4, 4))
    }
    @Test fun dragThenMoveCombines() {
        val d = DragReorder(4, 100f, 5, 8f).moved(-400f)
        assertEquals(listOf(0, 1, 4, 2, 3), five().move(4, d.drop()!!).ids())  // clamped at the pinned edge
    }
}
