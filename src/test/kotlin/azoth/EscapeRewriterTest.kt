package azoth

import azoth.core.EscapeRewriter
import kotlin.test.Test
import kotlin.test.assertEquals

class EscapeRewriterTest {
    private val rules = mapOf("\u001B[37m\u001B[40m" to "\u001B[39m\u001B[49m")

    @Test fun rewritesTheExactPair() =
        assertEquals("a\u001B[39m\u001B[49mb", EscapeRewriter(rules).feed("a\u001B[37m\u001B[40mb"))

    @Test fun leavesSingleColoursAndOtherEscapesAlone() {
        val s = "\u001B[37mx\u001B[40my\u001B[1;37m\u001B[38;2;1;2;3m"
        assertEquals(s, EscapeRewriter(rules).feed(s))
    }

    @Test fun joinsAPairSplitAcrossChunks() {
        val r = EscapeRewriter(rules)
        val out = listOf("ab\u001B[3", "7m\u001B", "[40mcd", "\u001B[37", "m").joinToString("") { r.feed(it) } + r.feed("e")
        assertEquals("ab\u001B[39m\u001B[49mcd\u001B[37me", out)
    }
}
