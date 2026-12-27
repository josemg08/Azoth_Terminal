package azoth

import azoth.colors.AzothSettings
import azoth.colors.Palettes
import azoth.platform.WindowsPlatform
import azoth.term.AzothWidget
import azoth.term.TerminalSession
import com.jediterm.terminal.TerminalColor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The first prompt of a real shell, in JediTerm's own cells: default colours, and they follow the palette. */
class StartupColorsTest {
    private fun hex(c: com.jediterm.core.Color) = "%02X%02X%02X".format(c.red, c.green, c.blue)

    @Test fun firstPromptUsesThePaletteDefaultsAndFollowsPaletteChanges() {
        val settings = AzothSettings()
        val session = TerminalSession(WindowsPlatform.shellCommand(), WindowsPlatform.homeDir(), platform = WindowsPlatform)
        val w = AzothWidget(settings)
        w.ttyConnector = session.connector
        w.start()
        try {
            val buf = w.terminalTextBuffer
            val end = System.currentTimeMillis() + 90_000
            while (System.currentTimeMillis() < end && !buf.getLine(0).text.startsWith("PS ")) Thread.sleep(100)
            Thread.sleep(500)
            val style = buf.getLine(0).getStyleAt(0)
            println("PROMPT CELL fg=${style?.foreground} bg=${style?.background}")
            assertTrue(buf.getLine(0).text.startsWith("PS "), buf.getLine(0).text)
            // Default colours are stored as "no colour of its own": the palette decides at paint time, now and after a change.
            assertNull(style?.foreground, "fg baked in: ${style?.foreground}")
            assertNull(style?.background, "bg baked in: ${style?.background}")
            val dracula = Palettes.dracula.colors
            w.applyColors(dracula)
            assertEquals("F8F8F2", hex(settings.foreground))
            assertEquals(TerminalColor(settings.background), w.terminalPanel.let { settings.defaultBackground })
            assertNull(buf.getLine(0).getStyleAt(0)?.foreground)
        } finally { w.stop(); session.close() }
    }

    @Test fun typedCommandKeepsTheDefaultColours() {
        val settings = AzothSettings()
        val session = TerminalSession(WindowsPlatform.shellCommand(), WindowsPlatform.homeDir(), platform = WindowsPlatform)
        val w = AzothWidget(settings)
        w.ttyConnector = session.connector
        w.start()
        try {
            val buf = w.terminalTextBuffer
            val end = System.currentTimeMillis() + 90_000
            while (System.currentTimeMillis() < end && !buf.getLine(0).text.startsWith("PS ")) Thread.sleep(100)
            Thread.sleep(1500)
            session.connector.write("ls C:\\Windows")
            while (System.currentTimeMillis() < end && !buf.getLine(0).text.contains("Windows")) Thread.sleep(100)
            Thread.sleep(500)
            val line = buf.getLine(0)
            val col = line.text.indexOf("ls ")
            for (x in listOf(col, col + 1, col + 3, col + 5, col + 10)) {
                val st = line.getStyleAt(x)
                println("TYPED '${line.text[x]}' fg=${st?.foreground?.let { if (it.isIndexed) "idx${it.colorIndex}" else "rgb" }} bg=${st?.background?.let { if (it.isIndexed) "idx${it.colorIndex}" else "rgb" }}")
                assertNull(st?.foreground, "typed '${line.text[x]}' has its own fg")
                assertNull(st?.background, "typed '${line.text[x]}' has its own bg")
            }
        } finally { w.stop(); session.close() }
    }
}
