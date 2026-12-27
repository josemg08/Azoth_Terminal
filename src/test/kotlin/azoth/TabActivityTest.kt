package azoth

import azoth.core.CwdOscFilter
import azoth.core.TabActivity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TabActivityTest {
    private var t = 0L
    private fun activity() = TabActivity({ t })

    @Test fun idleAtStart() = assertFalse(activity().busy)

    @Test fun brailleTitleMakesBusyAndIdleGlyphStops() {
        val a = activity()
        a.onTitle("⠂ Claude Code"); assertTrue(a.busy)
        a.onTitle("✳ Claude Code"); assertFalse(a.busy)
    }

    @Test fun rotatingCircleAndPlainTitles() {
        val a = activity()
        a.onTitle(" ◑ Fix bug"); assertTrue(a.busy)
        a.onTitle("PS C:\\Users\\me"); assertFalse(a.busy)
        a.onTitle("⠀ blank braille"); assertFalse(a.busy)
        a.onTitle(""); assertFalse(a.busy)
    }

    @Test fun staleTitleExpires() {
        val a = activity()
        a.onTitle("⠐ x"); t = 4_999; assertTrue(a.busy)
        t = 5_000; assertFalse(a.busy)
    }

    @Test fun repeatedTitleKeepsBusy() {
        val a = activity()
        a.onTitle("⠂ x"); t = 4_000; a.onTitle("⠐ x"); t = 8_000; assertTrue(a.busy)
        t = 9_000; assertFalse(a.busy)
    }

    @Test fun progressStates() {
        val a = activity()
        a.onProgress(3); assertTrue(a.busy)
        a.onProgress(0); assertFalse(a.busy)
        a.onProgress(1); assertTrue(a.busy)
        a.onProgress(4); assertFalse(a.busy)     // paused: waiting for the user
        a.onProgress(1); a.onProgress(2); assertFalse(a.busy)   // error
    }

    @Test fun staleProgressExpiresLaterThanTitle() {
        val a = activity()
        a.onProgress(3); t = 59_999; assertTrue(a.busy)
        t = 60_000; assertFalse(a.busy)
    }

    @Test fun progressOffDoesNotEndTitleSpinner() {
        val a = activity()
        a.onTitle("⠂ x"); a.onProgress(3); a.onProgress(0); assertTrue(a.busy)
    }

    @Test fun tabsAreIndependent() {
        val a = activity(); val b = activity()
        a.onProgress(3); assertTrue(a.busy); assertFalse(b.busy)
    }

    @Test fun progressStateParsing() {
        assertEquals(3, TabActivity.progressState("9;4;3"))
        assertEquals(1, TabActivity.progressState("9;4;1;40"))
        assertEquals(0, TabActivity.progressState("9;4;0;"))
        assertNull(TabActivity.progressState("9;4;7"))
        assertNull(TabActivity.progressState("9;4;x"))
        assertNull(TabActivity.progressState("9;9;C:\\"))
    }

    private val esc = "\u001B"
    private val bel = "\u0007"

    private class Seen { val titles = mutableListOf<String>(); val states = mutableListOf<Int>() }

    private fun run(vararg chunks: String): Pair<String, Seen> {
        val s = Seen()
        val f = CwdOscFilter(onTitle = { s.titles += it }, onProgress = { s.states += it }, onCwd = {})
        return chunks.joinToString("") { f.feed(it) } to s
    }

    @Test fun filterHidesProgressWithBothTerminators() {
        val (shown, s) = run("a$esc]9;4;3${bel}b$esc]9;4;1;40$esc\\c$esc]9;4;0${bel}d")
        assertEquals("abcd", shown); assertEquals(listOf(3, 1, 0), s.states)
    }

    @Test fun filterHandlesProgressSplitAcrossChunks() {
        val (shown, s) = run("x$esc", "]9;", "4;", "3", bel, "y")
        assertEquals("xy", shown); assertEquals(listOf(3), s.states)
    }

    @Test fun filterReportsTitlesAndStillShowsThem() {
        val (shown, s) = run("$esc]0;✳ Claude Code$esc\\", "$esc]2;⠂ Claude Code$bel")
        assertEquals("$esc]0;✳ Claude Code$esc\\$esc]2;⠂ Claude Code$bel", shown)
        assertEquals(listOf("✳ Claude Code", "⠂ Claude Code"), s.titles)
    }

    @Test fun filterTitleSplitAcrossChunks() {
        val (shown, s) = run("$esc]0;⠂ Cla", "ude$bel")
        assertEquals("$esc]0;⠂ Claude$bel", shown); assertEquals(listOf("⠂ Claude"), s.titles)
    }

    @Test fun cwdTitleMarkerIsNotATitle() {
        val (shown, s) = run("$esc]0;AZOTHCWD:C:\\a$bel")
        assertEquals("", shown); assertTrue(s.titles.isEmpty())
    }
}
