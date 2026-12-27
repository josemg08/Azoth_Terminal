package azoth

import azoth.colors.AzothSettings
import azoth.platform.WindowsPlatform
import azoth.term.AzothWidget
import azoth.term.TerminalSession
import com.jediterm.terminal.TerminalColor
import com.jediterm.terminal.TextStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The real shell prints colour escapes; JediTerm's own cells must hold exactly the colours asked for. */
class ShellColorsTest {
    private fun esc(sgr: String, text: String) = "([char]27+'[${sgr}m$text'+[char]27+'[0m')"

    /** Runs [script] in the real shell and returns the styles of the cells of each word in [words], plus the screen text. */
    private fun run(script: String, words: List<String>): Pair<Map<String, TextStyle>, String> {
        val settings = AzothSettings()
        val session = TerminalSession(WindowsPlatform.shellCommand(), WindowsPlatform.homeDir())
        val w = AzothWidget(settings)
        w.ttyConnector = session.connector
        w.start()
        try {
            session.connector.write("$script\r")
            val buf = w.terminalTextBuffer
            val end = System.currentTimeMillis() + 90_000
            fun text() = (0 until buf.height).joinToString("\n") { buf.getLine(it).text }
            fun seen() = words.all { w -> text().lines().any { it.startsWith(w) } }
            while (System.currentTimeMillis() < end && !seen()) Thread.sleep(100)
            val styles = words.associateWith { word ->
                val y = (0 until buf.height).first { buf.getLine(it).text.startsWith(word) }
                buf.getLine(y).getStyleAt(0)!!
            }
            return styles to text()
        } finally { w.stop(); session.close() }
    }

    private fun rgb(settings: AzothSettings, c: TerminalColor?) = settings.terminalColorPalette.getForeground(c!!).let { "%02X%02X%02X".format(it.red, it.green, it.blue) }

    @Test fun childGetsTruecolorEnvAndColoursSurvive() {
        // BEFORE (winpty, no COLORTERM): ORANGE 6EE86A, IDX208 16C60C, bold lost, dim lost.
        val s = AzothSettings()
        val script = "Write-Host ('E'+\$env:COLORTERM); " +
            "Write-Host ${esc("38;2;217;119;87", "ORANGE")}; Write-Host ${esc("38;5;208", "IDX208")}; " +
            "Write-Host ${esc("1;33", "BOLDYEL")}; Write-Host ${esc("33", "YEL")}; Write-Host ${esc("2;37", "DIMWHITE")}; Write-Host ${esc("7", "INVERSE")}; Write-Host ${esc("4;3", "UNDERLINE")}"
        val (st, screen) = run(script, listOf("Etruecolor", "ORANGE", "IDX208", "BOLDYEL", "YEL", "DIMWHITE", "INVERSE", "UNDERLINE"))
        for ((k, v) in st) if (k != "Etruecolor") println("CELL $k fg=${v.foreground} -> ${v.foreground?.let { rgb(s, it) }} bold=${v.hasOption(TextStyle.Option.BOLD)} dim=${v.hasOption(TextStyle.Option.DIM)} inv=${v.hasOption(TextStyle.Option.INVERSE)} ital=${v.hasOption(TextStyle.Option.ITALIC)} ul=${v.hasOption(TextStyle.Option.UNDERLINED)}")
        assertEquals("D97757", rgb(s, st["ORANGE"]!!.foreground))
        assertEquals("FF8700", rgb(s, st["IDX208"]!!.foreground))
        assertTrue(st["BOLDYEL"]!!.hasOption(TextStyle.Option.BOLD))
        assertTrue(st["DIMWHITE"]!!.hasOption(TextStyle.Option.DIM))
        assertTrue(st["INVERSE"]!!.hasOption(TextStyle.Option.INVERSE))
        assertTrue(st["UNDERLINE"]!!.hasOption(TextStyle.Option.UNDERLINED) && st["UNDERLINE"]!!.hasOption(TextStyle.Option.ITALIC))
    }
}
