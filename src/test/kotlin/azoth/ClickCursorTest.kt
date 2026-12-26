package azoth

import azoth.core.ClickCursor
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

class SelectionRegressionTest {
    @Test fun smallJitterIsStillAClick() {
        kotlin.test.assertTrue(ClickCursor.isPlainClick(10, 10, 14, 13))
        kotlin.test.assertFalse(ClickCursor.isPlainClick(10, 10, 40, 10))
    }

    /** Cause of "cannot select": apps that turn on mouse reporting took the drag away from the terminal. */
    @Test fun mouseReportingNeverStealsSelection() =
        kotlin.test.assertFalse(azoth.colors.AzothSettings().enableMouseReporting())

    @Test fun selectionIsDarkGreenNotYellow() {
        val st = azoth.colors.AzothSettings()
        kotlin.test.assertFalse(st.useInverseSelectionColor())
        assertEquals(azoth.colors.AzothPalette.selection, st.selectionColor.background!!.toColor())
    }

    @Test fun paletteHasNoYellow() {
        for (i in 0..15) {
            val c = azoth.colors.AzothPalette.getForeground(com.jediterm.terminal.TerminalColor.index(i))
            kotlin.test.assertFalse(c.red > 150 && c.green > 130 && c.blue < 120 && c.green > c.red * 0.7 && c.red - c.green < 60, "ansi $i is yellow")
        }
    }

    @Test fun mouseKeysAreOnlyArrows() {
        assertTrue(ClickCursor.isArrowsOnly(ClickCursor.LEFT.repeat(3) + ClickCursor.RIGHT))
        assertTrue(!ClickCursor.isArrowsOnly("\u0002"))
        assertTrue(!ClickCursor.isArrowsOnly(ClickCursor.LEFT + "\u0002"))
        assertTrue(!ClickCursor.isArrowsOnly(""))
    }
}
