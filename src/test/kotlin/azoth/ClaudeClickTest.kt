package azoth

import azoth.core.ClaudeClick
import azoth.core.ClickCursor
import azoth.term.cells
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The maths for clicks in Claude Code's input box, on rows shaped like the real screen (see ClaudeClick). */
class ClaudeClickTest {
    private val L = ClickCursor.LEFT
    private val R = ClickCursor.RIGHT
    private val U = ClickCursor.UP
    private val D = ClickCursor.DOWN
    private val cols = 121
    private val border = "─".repeat(cols)
    private val tail = ClickCursor.WIDE_TAIL

    // Screen: 0 transcript, 1 border, 2-4 the input, 5 border, 6 footer
    private val screen = listOf(
        "some answer", border, "❯\u00A0first line", "  second line longer", "  third", border, "  Sonnet 5.6",
    )
    private val text = { r: Int -> screen.getOrElse(r) { "" } }
    private val rows = screen.size
    private val box = 2..4
    private val cells = screen.subList(2, 5)

    private fun keys(clickRow: Int, clickCol: Int, cursorRow: Int, cursorCol: Int, c: List<String> = cells, b: IntRange = box) =
        ClaudeClick.keys(clickRow, clickCol, cursorRow, cursorCol, cols, b, c)

    // ---- finding the box
    @Test fun boxFromMarkerRowToBorder() {
        assertEquals(box, ClaudeClick.block(4, rows, text))
        assertEquals(box, ClaudeClick.block(2, rows, text))
        assertEquals(box, ClaudeClick.block(3, rows, text))
    }
    @Test fun cursorOutsideBoxIsNoBox() {
        assertNull(ClaudeClick.block(0, rows, text))
        assertNull(ClaudeClick.block(6, rows, text))
        assertNull(ClaudeClick.block(5, rows, text))
    }
    @Test fun markerWithoutBordersIsASingleRow() {
        val t = { r: Int -> listOf("answer", "\u276F\u00A0hello").getOrElse(r) { "" } }
        assertEquals(1..1, ClaudeClick.block(1, 3, t))
    }
    @Test fun lowerRowWithoutBordersIsNoBox() {
        val t = { r: Int -> listOf("answer", "\u276F\u00A0hello", "  more").getOrElse(r) { "" } }
        assertNull(ClaudeClick.block(2, 4, t))
    }
    @Test fun menuRowsWithoutTopBorderAreNoBox() {
        // a "❯ choice" list below a border must not take Up/Down
        val s = listOf("Pick one", "\u276F 1. yes", "  2. no", border)
        assertNull(ClaudeClick.block(2, 4) { s.getOrElse(it) { "" } })
    }
    @Test fun scrolledBoxStartsBelowItsTopBorder() {
        val s = listOf("answer", "─── ↑ 17 more ─────", "  row a", "  row b", border)
        assertEquals(2..3, ClaudeClick.block(3, 5) { s.getOrElse(it) { "" } })
    }

    // ---- same row: Left/Right only
    @Test fun sameRowLeft() = assertEquals(L.repeat(3), keys(4, 4, 4, 7))
    @Test fun sameRowRight() = assertEquals(R.repeat(2), keys(4, 5, 4, 3))
    @Test fun sameRowPastEndStopsAtEnd() = assertEquals(R.repeat(2), keys(4, 90, 4, 5))
    @Test fun clickOnCursorDoesNothing() = assertNull(keys(4, 7, 4, 7))
    @Test fun clickOnIndentStopsAtTextStart() = assertEquals(L.repeat(5), keys(4, 0, 4, 7))
    @Test fun clickOnMarkerRowMarkerStopsAtTextStart() = assertEquals(L.repeat(4), keys(2, 1, 2, 6))

    // ---- other rows: Left to row start, Up/Down, Right
    @Test fun upTwoRows() = assertEquals(L.repeat(5) + U.repeat(2) + R.repeat(3), keys(2, 5, 4, 7))
    @Test fun upOneRow() = assertEquals(L.repeat(5) + U + R.repeat(8), keys(3, 10, 4, 7))
    @Test fun downTwoRows() = assertEquals(L.repeat(4) + D.repeat(2) + R.repeat(2), keys(4, 4, 2, 6))
    @Test fun clickPastEndOfAnotherRowClampsToItsEnd() = assertEquals(L.repeat(5) + U + R.repeat(18), keys(3, 100, 4, 7))
    @Test fun clickOnIndentOfOtherRowGoesToItsTextStart() = assertEquals(L.repeat(5) + U + R.repeat(0), keys(3, 0, 4, 7))
    @Test fun cursorAtRowStartUsesLeftRightPairToResetGoalColumn() = assertEquals(L + R + U + R.repeat(4), keys(3, 6, 4, 2))
    @Test fun cursorAtInputStartUsesRightLeftPair() = assertEquals(R + L + D + R.repeat(4), keys(3, 6, 2, 2))

    // ---- outside the box
    @Test fun aboveBoxIgnored() = assertNull(keys(1, 5, 4, 7))
    @Test fun belowBoxIgnored() = assertNull(keys(6, 5, 4, 7))
    @Test fun cursorOutsideBoxIgnored() = assertNull(keys(3, 5, 9, 7))

    // ---- wrapped rows
    private val longWord = "x".repeat(cols - ClaudeClick.INDENT - ClaudeClick.MARGIN)  // hard wrapped: cut in the middle of a word

    @Test fun hardWrappedRowEndsOnItsLastCharacter() {
        val c = listOf("❯\u00A0$longWord", "  rest")
        // cursor on row 1 col 4 (2 chars in); click far right of row 0: last char of the row = longWord.length - 1
        assertEquals(L.repeat(2) + U + R.repeat(longWord.length - 1), keys(2, 120, 3, 4, c, 2..3))
    }
    @Test fun softWrappedRowCanBeClickedAtItsEnd() {
        val c = listOf("❯\u00A0" + "word ".repeat(22).trim(), "  more")   // ends before the margin: a wrap at a space
        assertEquals(L.repeat(2) + U + R.repeat(109), keys(2, 120, 3, 4, c, 2..3))
    }

    // ---- wide characters and emoji count once
    @Test fun wideCharacterIsOneKey() {
        val c = listOf("❯\u00A0a日${tail}b", "  x")
        // cells: 2 'a', 3 日, 4 tail, 5 'b'; cursor at end of row 1 (col 3, 1 char), click on 'b' (col 5): Left 1, Up, Right 2
        assertEquals(L + U + R.repeat(2), keys(2, 5, 3, 3, c, 2..3))
    }
    @Test fun clickOnRightHalfOfWideCharacterLandsBeforeIt() {
        val c = listOf("❯\u00A0a日${tail}b", "  x")
        assertEquals(L + U + R, keys(2, 4, 3, 3, c, 2..3))
    }
    @Test fun emojiIsOneKey() {
        val c = listOf("❯\u00A0a\uD83D\uDE00b", "  x")   // 😀 takes cells 3 and 4
        assertEquals(L + U + R.repeat(3), keys(2, 6, 3, 3, c, 2..3))
    }
    @Test fun sameRowWithWideCharacters() {
        val c = listOf("❯\u00A0日${tail}日${tail}x")
        assertEquals(L.repeat(2), keys(2, 4, 2, 7, c, 2..2))   // end of text (after x) to before the second 日
    }

    // ---- blank rows and trailing spaces
    @Test fun emptyRowInTheMiddle() {
        val c = listOf("❯\u00A0one", "  ", "  three")
        assertEquals(L.repeat(5) + U.repeat(2) + R.repeat(2), keys(2, 4, 4, 7, c, 2..4))
        assertEquals(L.repeat(5) + U + R.repeat(0), keys(3, 10, 4, 7, c, 2..4))
    }
    @Test fun trailingSpacesOfOtherRowsDoNotCount() {
        val c = listOf("❯\u00A0one      ", "  two")
        assertEquals(L.repeat(3) + U + R.repeat(3), keys(2, 30, 3, 5, c, 2..3))
    }
    @Test fun cellsOfWrongSizeIgnored() = assertNull(ClaudeClick.keys(2, 5, 4, 7, cols, box, cells.drop(1)))
}

/** Character counting on screen cells, shared by the PowerShell and Claude paths. */
class ClickCursorCellsTest {
    private val tail = ClickCursor.WIDE_TAIL
    @Test fun wideCharacterAndEmojiCountOnce() = assertEquals(3, ClickCursor.charsBetween("a日${tail}\uD83D\uDE00", 0, 5))
    @Test fun plainCellsCountEach() = assertEquals(4, ClickCursor.charsBetween("abcdef", 1, 5))
    @Test fun cellsPastTheEndCountAsSpaces() = assertEquals(3, ClickCursor.charsBetween("ab", 1, 4))
    @Test fun arrowsOnlyAcceptsUpAndDownButNothingElse() {
        assertEquals(true, ClickCursor.isArrowsOnly(ClickCursor.LEFT + ClickCursor.UP + ClickCursor.DOWN + ClickCursor.RIGHT))
        assertEquals(false, ClickCursor.isArrowsOnly(ClickCursor.UP + "\r"))
    }
    @Test fun powerShellRowWithWideCharacterCountsCharacters() {
        // "a日b": cells a,日,tail,b; cursor after b (col 4); click before 日 (col 1): one key left of "日b" = 2
        val info = listOf(ClickCursor.RowInfo(0, 4, ClickCursor.Join.NONE, "a日${tail}b"))
        assertEquals(ClickCursor.LEFT.repeat(2), ClickCursor.keys(0, 1, 0, 4, 80, 0..0, info))
    }
}
