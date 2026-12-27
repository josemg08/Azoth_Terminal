package azoth

import azoth.core.Cell
import azoth.core.ClickArrows
import azoth.core.ClickCursor
import azoth.core.Screen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The whole decision behind a click, from screen rows alone (no window). */
class ClickArrowsTest {
    private val left = ClickCursor.LEFT
    private val right = ClickCursor.RIGHT

    private fun screen(vararg lines: String, alternate: Boolean = false, wrapped: Set<Int> = emptySet()) =
        Screen(20, 6, alternate, cells = { r -> lines.getOrElse(r) { "" }.padEnd(20) }, wrapped = { it in wrapped })

    private fun click(s: Screen, col: Int, row: Int, cursor: Cell, tracks: Boolean = false) = ClickArrows.keys(s, Cell(col, row), cursor, tracks)

    @Test fun clickOnThePromptRowMovesThere() {
        val s = screen("PS> hello")
        assertEquals(left.repeat(3), click(s, 6, 0, Cell(9, 0)))
        assertEquals(right.repeat(2), click(s, 8, 0, Cell(6, 0)))
        assertNull(click(s, 9, 0, Cell(9, 0)))
    }

    @Test fun clickPastTheTextStopsAtItsEnd() = assertEquals(right.repeat(3), click(screen("PS> hello"), 18, 0, Cell(6, 0)))

    @Test fun clickBelowAWrappedInputGoesToItsEnd() =
        assertEquals(right.repeat(22), click(screen("PS> aaaaaaaaaaaaaaaa", "bbbbbb", wrapped = setOf(0)), 0, 4, Cell(4, 0)))

    @Test fun aTypedTrailingSpaceNeverMovesLeft() = assertNull(click(screen("PS> hi"), 3, 4, Cell(7, 0)))

    @Test fun aboveTheInputNothingHappens() = assertNull(click(screen("output", "PS> hi"), 2, 0, Cell(6, 1)))

    @Test fun fullScreenProgramsWithoutAnInputBoxKeepTheirMouse() =
        assertNull(click(screen("-- INSERT --", alternate = true), 3, 0, Cell(8, 0), tracks = true))

    @Test fun claudeCodesInputBoxTakesTheClickOnTheAlternateScreen() =
        assertEquals(left.repeat(3), click(screen("\u276F\u00A0hello", alternate = true), 4, 0, Cell(7, 0), tracks = true))
}
