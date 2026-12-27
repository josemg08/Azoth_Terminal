package azoth

import azoth.colors.AzothSettings
import azoth.term.AzothPanel
import azoth.term.AzothWidget
import azoth.term.DarkScrollBarUI
import com.jediterm.terminal.TtyConnector
import com.jediterm.terminal.emulator.mouse.MouseFormat
import com.jediterm.terminal.emulator.mouse.MouseMode
import java.awt.event.MouseWheelEvent
import java.awt.image.BufferedImage
import javax.swing.JFrame
import javax.swing.JScrollBar
import javax.swing.SwingUtilities
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** The terminal's scrollbar in a real widget: black track, grey thumb, follows the local scrollback, empty on the alternate screen. */
class ScrollBarTest {
    private fun <T> ui(f: () -> T): T { var r: Result<T>? = null; SwingUtilities.invokeAndWait { r = runCatching(f) }; return r!!.getOrThrow() }

    private class Idle : TtyConnector {
        override fun read(b: CharArray, o: Int, l: Int): Int { Thread.sleep(Long.MAX_VALUE); return -1 }
        override fun write(b: ByteArray) {}
        override fun write(s: String) {}
        override fun isConnected() = true
        override fun waitFor() = 0
        override fun ready() = false
        override fun getName() = "idle"
        override fun close() {}
    }

    private fun bar(w: AzothWidget) = ui { generateSequence(listOf<java.awt.Component>(w)) { it.flatMap { c -> (c as? java.awt.Container)?.components?.toList().orEmpty() } }
        .takeWhile { it.isNotEmpty() }.flatten().filterIsInstance<JScrollBar>().single() }

    /** Pixel colours (RGB) down the middle of the bar's column. */
    private fun column(b: JScrollBar): List<Int> = ui {
        val img = BufferedImage(b.width, b.height, BufferedImage.TYPE_INT_RGB)
        b.paint(img.graphics)
        (0 until b.height).map { img.getRGB(b.width / 2, it) and 0xFFFFFF }
    }

    private fun <T> withWidget(alt: Boolean = false, f: (AzothWidget, JScrollBar) -> T): T {
        val w = ui { AzothWidget(AzothSettings()) }
        val frame = ui { JFrame().apply { add(w); setSize(600, 300); isVisible = true } }
        try {
            ui { w.ttyConnector = Idle() }
            ui { for (i in 1..300) w.terminal.writeCharacters("line $i\r\n") }
            if (alt) ui { w.terminal.useAlternateBuffer(true); w.terminal.writeCharacters("full screen"); w.terminal.setMouseMode(MouseMode.MOUSE_REPORTING_ALL_MOTION); w.terminal.setMouseFormat(MouseFormat.MOUSE_FORMAT_SGR) }
            Thread.sleep(1200)
            ui { w.doLayout() }
            return f(w, bar(w))
        } finally { ui { frame.dispose() } }
    }

    @Test fun trackIsBlackThumbIsGreyAtTheBottom() = withWidget { _, b ->
        val col = column(b)
        assertEquals(13, b.width)
        assertEquals(0x000000, col.first(), "track")
        assertEquals(0x808080, col.last(), "thumb at the bottom while following the output")
        assertTrue(col.all { it == 0x000000 || it == 0x808080 }, col.toSet().toString())
    }

    @Test fun wheelMovesTheThumbUp() = withWidget { w, b ->
        val before = column(b).indexOf(0x808080)
        val p = w.terminalPanel as AzothPanel
        ui { p.dispatchEvent(MouseWheelEvent(p, MouseWheelEvent.MOUSE_WHEEL, System.currentTimeMillis(), 0, 40, 40, 0, false, MouseWheelEvent.WHEEL_UNIT_SCROLL, 3, -5)) }
        Thread.sleep(300)
        val after = column(b).indexOf(0x808080)
        println("thumb top $before -> $after (model ${ui { p.verticalScrollModel.value }})")
        assertTrue(after < before, "thumb did not move up: $before -> $after")
    }

    @Test fun trackClickPagesUp() = withWidget { w, b ->
        val p = w.terminalPanel as AzothPanel
        val before = ui { p.verticalScrollModel.value }
        ui { b.dispatchEvent(java.awt.event.MouseEvent(b, java.awt.event.MouseEvent.MOUSE_PRESSED, System.currentTimeMillis(), java.awt.event.InputEvent.BUTTON1_DOWN_MASK, 6, 2, 1, false, java.awt.event.MouseEvent.BUTTON1)) }
        ui { b.dispatchEvent(java.awt.event.MouseEvent(b, java.awt.event.MouseEvent.MOUSE_RELEASED, System.currentTimeMillis(), 0, 6, 2, 1, false, java.awt.event.MouseEvent.BUTTON1)) }
        val after = ui { p.verticalScrollModel.value }
        println("page up $before -> $after")
        assertTrue(after < before, "track click did not page up: $before -> $after")
    }

    @Test fun alternateScreenHasAnEmptyTrack() = withWidget(alt = true) { w, b ->
        val col = column(b)
        println("alt model min=${ui { (w.terminalPanel as AzothPanel).verticalScrollModel.minimum }}")
        assertEquals(setOf(0x000000), col.toSet(), "no thumb on the alternate screen")
    }

    @Test fun colorsAreFixed() {
        assertEquals(0x000000, DarkScrollBarUI.TRACK.rgb and 0xFFFFFF)
        assertEquals(0x808080, DarkScrollBarUI.THUMB.rgb and 0xFFFFFF)
        assertEquals(0x9A9A9A, DarkScrollBarUI.THUMB_ACTIVE.rgb and 0xFFFFFF)
        assertNotEquals(DarkScrollBarUI.THUMB, DarkScrollBarUI.THUMB_ACTIVE)
    }
}
