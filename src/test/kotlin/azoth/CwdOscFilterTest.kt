package azoth

import azoth.core.CwdOscFilter
import kotlin.test.Test
import kotlin.test.assertEquals

class CwdOscFilterTest {
    private val esc = "\u001B"
    private val bel = "\u0007"

    /** Feeds [chunks] and returns what is shown plus the folders found. */
    private fun run(vararg chunks: String): Pair<String, List<String>> {
        val found = mutableListOf<String>()
        val f = CwdOscFilter { found += it }
        return chunks.joinToString("") { f.feed(it) } to found
    }

    @Test fun conEmuFormWithQuotesAndEsBackslash() =
        assertEquals("PS> " to listOf("C:\\Users\\me"), run("$esc]9;9;\"C:\\Users\\me\"$esc\\PS> "))

    @Test fun conEmuFormWithBelAndNoQuotes() =
        assertEquals("x" to listOf("D:\\a b"), run("$esc]9;9;D:\\a b${bel}x"))

    @Test fun osc7FileUrlWithDriveAndPercent() =
        assertEquals("" to listOf("C:/My Docs"), run("$esc]7;file://PC/C:/My%20Docs$bel"))

    @Test fun osc7UnixPath() =
        assertEquals("" to listOf("/home/me"), run("$esc]7;file:///home/me$esc\\"))

    @Test fun titleMarkerForm() =
        assertEquals("ok" to listOf("C:\\Windows"), run("$esc]0;AZOTHCWD:C:\\Windows${bel}ok"))

    @Test fun partialChunksAreHeldUntilComplete() {
        val whole = "ab$esc]9;9;\"C:\\x\"$esc\\cd"
        for (cut in 1 until whole.length) {
            val r = run(whole.substring(0, cut), whole.substring(cut))
            assertEquals("abcd" to listOf("C:\\x"), r, "cut at $cut")
        }
    }

    @Test fun oneCharAtATime() {
        val whole = "1$esc]7;file:///a/b${bel}2$esc]9;9;C:\\z$esc\\3"
        assertEquals("123" to listOf("/a/b", "C:\\z"), run(*whole.map { it.toString() }.toTypedArray()))
    }

    @Test fun otherSequencesPassThroughUntouched() {
        val s = "$esc[31mred$esc[0m $esc]0;My title$bel $esc]8;;http://x$esc\\link$esc]8;;$esc\\ $esc[2J"
        assertEquals(s to emptyList(), run(s))
        assertEquals(s to emptyList(), run(*s.map { it.toString() }.toTypedArray()))
    }

    @Test fun loneEscapeBeforeTextPasses() =
        assertEquals("$esc[Ax" to emptyList(), run("$esc[A", "x", esc)) // a trailing ESC waits for the next chunk

    @Test fun unterminatedReportIsReleasedWhenTooLong() {
        val junk = "$esc]9;9;" + "x".repeat(5000)
        val (shown, found) = run(junk)
        assertEquals(junk, shown)
        assertEquals(emptyList(), found)
    }
}
