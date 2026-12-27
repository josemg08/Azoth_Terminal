package azoth

import azoth.core.Cell
import azoth.core.SelectionClamp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SelectionClampTest {
    // row 0 "PS> hello" (9), row 1 "" , row 2 "abc" (3), rows 3.. empty
    private val rows = listOf("PS> hello", "", "abc")
    private fun len(y: Int) = rows.getOrElse(y) { "" }.length
    private fun c(x: Int, y: Int) = Cell(x, y)

    @Test fun dragFromEndOfTextIntoEmptyRightSelectsNothing() = assertNull(SelectionClamp.clamp(c(9, 0), c(60, 0), ::len))
    @Test fun dragFromEmptyCellsBackIntoTextStopsAtLastChar() =
        assertEquals(c(4, 0) to c(9, 0), SelectionClamp.clamp(c(60, 0), c(4, 0), ::len))
    @Test fun endPastTextIsClamped() = assertEquals(c(4, 0) to c(9, 0), SelectionClamp.clamp(c(4, 0), c(80, 0), ::len))
    @Test fun clickInEmptyCellsSelectsNothing() { assertNull(SelectionClamp.clamp(c(50, 5), c(50, 5), ::len)); assertNull(SelectionClamp.clamp(c(5, 7), c(60, 9), ::len)) }
    @Test fun dragDownIntoEmptyRowsEndsAtLastText() = assertEquals(c(4, 0) to c(3, 2), SelectionClamp.clamp(c(4, 0), c(40, 20), ::len))
    @Test fun dragEndingOnEmptyRowStepsBackToTextAbove() = assertEquals(c(4, 0) to c(9, 0), SelectionClamp.clamp(c(4, 0), c(10, 1), ::len))
    @Test fun startInEmptyTailOfRowMovesToNextTextRow() = assertEquals(c(0, 2) to c(2, 2), SelectionClamp.clamp(c(70, 0), c(2, 2), ::len))
    @Test fun emptySelectionOfTextCell() = assertNull(SelectionClamp.clamp(c(2, 0), c(2, 0), ::len))

    @Test fun textHasNoBlankLinesOrControlChars() {
        val t = SelectionClamp.text(c(4, 0), c(3, 2), { rows.getOrElse(it) { "" } + "   " }, { false })
        assertEquals("hello\n\nabc", t)
        assertEquals("ab c\tx\n", SelectionClamp.clean("ab\u0002 c\tx\u0003\n\u0000"))
    }
    @Test fun wrappedRowsJoinWithoutBreak() =
        assertEquals("abcdef", SelectionClamp.text(c(0, 0), c(3, 1), { listOf("abc", "def")[it] }, { it == 0 }))
}
