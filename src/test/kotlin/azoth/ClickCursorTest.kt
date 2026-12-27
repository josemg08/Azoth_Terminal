package azoth

import azoth.core.Palettes
import azoth.core.Hex
import azoth.core.ClickCursor
import azoth.term.AzothSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ClickCursorTest {
    private val L = ClickCursor.LEFT
    private val R = ClickCursor.RIGHT

    @Test fun clickLeftOnSameRow() =
        assertEquals(L.repeat(3), ClickCursor.keys(5, 7, 5, 10, 80, 5..5, 10))

    @Test fun clickRightOnSameRow() =
        assertEquals(R.repeat(2), ClickCursor.keys(5, 12, 5, 10, 80, 5..5, 20))

    @Test fun clickOnCursorDoesNothing() = assertNull(ClickCursor.keys(5, 10, 5, 10, 80, 5..5, 20))

    @Test fun clickPastTextStopsAtEnd() =
        assertEquals(R.repeat(2), ClickCursor.keys(5, 60, 5, 10, 80, 5..5, 12))

    @Test fun clickPastTextWhenCursorAtEndDoesNothing() =
        assertNull(ClickCursor.keys(5, 60, 5, 12, 80, 5..5, 12))

    @Test fun wrappedClickOnRowAbove() =
        // block rows 4..5, cursor row 5 col 3, click row 4 col 70: 80-70+3 = 13 left
        assertEquals(L.repeat(13), ClickCursor.keys(4, 70, 5, 3, 80, 4..5, 83))

    @Test fun wrappedClickOnRowBelow() =
        assertEquals(R.repeat(80 - 70 + 5), ClickCursor.keys(5, 5, 4, 70, 80, 4..5, 90))

    @Test fun belowInputGoesToEnd() =
        assertEquals(R.repeat(10), ClickCursor.keys(9, 3, 5, 10, 80, 5..5, 20))

    @Test fun belowWrappedInputGoesToEnd() =
        assertEquals(R.repeat(87), ClickCursor.keys(8, 0, 4, 0, 80, 4..5, 87))

    /** Trailing space typed: text end is trimmed to 17 but the cursor sits at 18; a click below must not step Left. */
    @Test fun belowInputNeverMovesLeftOfCursor() = assertNull(ClickCursor.keys(9, 3, 5, 18, 80, 5..5, 17))

    @Test fun aboveInputIgnored() = assertNull(ClickCursor.keys(2, 5, 5, 10, 80, 5..5, 20))

    @Test fun hidpiToleranceUsesPhysicalPixels() {
        // 6 logical px at 150% = 9 physical: too far; at 100% it is fine.
        kotlin.test.assertTrue(ClickCursor.isPlainClick(0, 0, 6, 0, 1.0))
        kotlin.test.assertFalse(ClickCursor.isPlainClick(0, 0, 6, 0, 1.5))
        kotlin.test.assertTrue(ClickCursor.isPlainClick(0, 0, 2, 1, 1.5))
    }

    @Test fun blockFollowsWrappedChain() {
        val wrapped = setOf(3, 4, 5) // rows 3,4,5 continue onto the next row
        assertEquals(3..6, ClickCursor.inputBlock(5, 30) { it in wrapped })
        assertEquals(3..6, ClickCursor.inputBlock(3, 30) { it in wrapped })
    }

    @Test fun unwrappedBlockIsOneRow() = assertEquals(7..7, ClickCursor.inputBlock(7, 30) { false })
}

/** Click-to-cursor on the row that holds the cursor, for wrapped and continuation-line input. */
class CurrentRowClickTest {
    private val L = ClickCursor.LEFT
    private val R = ClickCursor.RIGHT
    private val W = ClickCursor.Join.WRAP
    private val N = ClickCursor.Join.NEWLINE
    private val X = ClickCursor.Join.NONE
    private fun row(s: Int, e: Int, j: ClickCursor.Join) = ClickCursor.RowInfo(s, e, j)
    private val one = listOf(row(0, 40, X))

    @Test fun sameRowLeftClick() = assertEquals(L.repeat(10), ClickCursor.keys(3, 20, 3, 30, 80, 3..3, one))
    @Test fun sameRowRightClick() = assertEquals(R.repeat(5), ClickCursor.keys(3, 35, 3, 30, 80, 3..3, one))
    @Test fun sameRowClickPastEndStopsAtEnd() = assertEquals(R.repeat(10), ClickCursor.keys(3, 70, 3, 30, 80, 3..3, one))
    @Test fun sameRowClickPastEndAtEndDoesNothing() = assertNull(ClickCursor.keys(3, 70, 3, 40, 80, 3..3, one))

    // 3 wrapped rows of 80 columns, text ends at column 30 of the last row.
    private val wrapped = listOf(row(0, 80, W), row(0, 80, W), row(0, 30, X))

    @Test fun wrappedThreeRowsClickEachRowFromLastRow() {
        // cursor at end: row 2 col 30 (offset 160+30 = 190)
        assertEquals(L.repeat(10), ClickCursor.keys(2, 20, 2, 30, 80, 0..2, wrapped))
        assertEquals(L.repeat(30 + 80 - 50), ClickCursor.keys(1, 50, 2, 30, 80, 0..2, wrapped))
        assertEquals(L.repeat(30 + 160 - 5), ClickCursor.keys(0, 5, 2, 30, 80, 0..2, wrapped))
    }

    @Test fun wrappedThreeRowsClickEachRowFromMiddleRow() {
        // cursor on the middle row, col 40 (offset 120)
        assertEquals(L.repeat(10), ClickCursor.keys(1, 30, 1, 40, 80, 0..2, wrapped))
        assertEquals(R.repeat(20), ClickCursor.keys(1, 60, 1, 40, 80, 0..2, wrapped))
        assertEquals(L.repeat(40 + 80 - 70), ClickCursor.keys(0, 70, 1, 40, 80, 0..2, wrapped))
        assertEquals(R.repeat(80 - 40 + 10), ClickCursor.keys(2, 10, 1, 40, 80, 0..2, wrapped))
    }

    @Test fun wrappedClickBelowGoesToEnd() = assertEquals(R.repeat(150), ClickCursor.keys(15, 3, 0, 40, 80, 0..2, wrapped))

    @Test fun wrappedBlockFromFullRowsWithoutWrapFlag() {
        val rows = listOf("PS C:\\> " + "a".repeat(72), "b".repeat(80), "c".repeat(30), "")
        val join = { r: Int -> ClickCursor.joinOf({ rows.getOrElse(it) { "" } }, { false }, r, 80) }
        assertEquals(0..2, ClickCursor.inputBlockJoined(2, 4, join))
        assertEquals(0..2, ClickCursor.inputBlockJoined(0, 4, join))
    }

    // Multi-line input: "PS> if (1) {", ">> foo", ">> bar" - line breaks count one key, ">> " is not text.
    private val multi = listOf(row(0, 12, N), row(3, 9, N), row(3, 9, X))

    @Test fun continuationClickOnCurrentLineLeftAndRight() {
        // cursor on last line col 9 (end)
        assertEquals(L.repeat(3), ClickCursor.keys(2, 6, 2, 9, 80, 0..2, multi))
        assertEquals(R.repeat(2), ClickCursor.keys(2, 8, 2, 6, 80, 0..2, multi))
        assertNull(ClickCursor.keys(2, 50, 2, 9, 80, 0..2, multi))
    }

    @Test fun continuationClickInPrefixStopsAtLineStart() =
        assertEquals(L.repeat(6), ClickCursor.keys(2, 1, 2, 9, 80, 0..2, multi))

    @Test fun continuationClickOnOtherLines() {
        // to middle line col 5 (2 into its text): back 6 (rest of last line) + 1 break + (6-... ) = 9-3 + 1 + (9-5)
        assertEquals(L.repeat(6 + 1 + 4), ClickCursor.keys(1, 5, 2, 9, 80, 0..2, multi))
        // to first line col 4: 6 + 1 + 6 + 1 + (12-4)
        assertEquals(L.repeat(6 + 1 + 6 + 1 + 8), ClickCursor.keys(0, 4, 2, 9, 80, 0..2, multi))
        // from first line col 4 down to last line col 5: (12-4)+1+6+1+2
        assertEquals(R.repeat(8 + 1 + 6 + 1 + 2), ClickCursor.keys(2, 5, 0, 4, 80, 0..2, multi))
    }

    @Test fun continuationRowsAreDetectedFromScreenText() {
        val rows = listOf("PS C:\\> if (1) {", ">> foo", ">> bar", "")
        val join = { r: Int -> ClickCursor.joinOf({ rows.getOrElse(it) { "" } }, { false }, r, 95) }
        assertEquals(0..2, ClickCursor.inputBlockJoined(2, 4, join))
        assertEquals(3, ClickCursor.continuationWidth(">> foo"))
        assertEquals(0, ClickCursor.continuationWidth("PS C:\\> x"))
    }

    @Test fun clicksAboveBlockIgnored() = assertNull(ClickCursor.keys(2, 5, 5, 10, 80, 5..5, one))
}

class SelectionRegressionTest {
    @Test fun smallJitterIsStillAClick() {
        kotlin.test.assertTrue(ClickCursor.isPlainClick(10, 10, 14, 13))
        kotlin.test.assertFalse(ClickCursor.isPlainClick(10, 10, 40, 10))
    }

    /** Cause of "cannot select": apps that turn on mouse reporting took the drag away from the terminal. */
    @Test fun mouseReportingNeverStealsSelection() =
        kotlin.test.assertFalse(AzothSettings().enableMouseReporting())

    @Test fun selectionIsDarkGreenNotYellow() {
        val st = AzothSettings()
        kotlin.test.assertFalse(st.useInverseSelectionColor())
        assertEquals(Hex.parse(Palettes.azoth.colors.selection), st.selectionColor.background!!.toColor().let { (it.red shl 16) or (it.green shl 8) or it.blue })
    }

    @Test fun mouseKeysAreOnlyArrows() {
        assertTrue(ClickCursor.isArrowsOnly(ClickCursor.LEFT.repeat(3) + ClickCursor.RIGHT))
        assertTrue(!ClickCursor.isArrowsOnly("\u0002"))
        assertTrue(!ClickCursor.isArrowsOnly(ClickCursor.LEFT + "\u0002"))
        assertTrue(!ClickCursor.isArrowsOnly(""))
    }

    @Test fun alternateScreenInputRowNeedsMouseTrackingAndPrompt() {
        assertTrue(ClickCursor.isAppInputRow(true, "\u276F hello"))
        assertTrue(ClickCursor.isAppInputRow(true, "\u276F\u00A0hello"))
        assertTrue(ClickCursor.isAppInputRow(true, "> hello"))
        assertTrue(!ClickCursor.isAppInputRow(false, "\u276F hello"))
        assertTrue(!ClickCursor.isAppInputRow(true, "~ vim line"))
    }
}
