package azoth.term

import azoth.core.Cell
import azoth.core.MouseEncoding
import azoth.core.WheelNotches
import azoth.core.WheelReport
import azoth.core.IconGeometry
import azoth.icons.IconRaster
import azoth.core.ClickCursor
import azoth.core.InterruptGuard
import azoth.core.PromptLine
import azoth.core.SelectionClamp
import azoth.core.ShellState
import azoth.core.KeyAction
import azoth.core.KeyPolicy
import azoth.colors.AzothSettings
import azoth.core.TermColors
import com.jediterm.terminal.TerminalColor
import com.jediterm.terminal.TextStyle
import com.jediterm.terminal.emulator.mouse.MouseFormat
import com.jediterm.terminal.emulator.mouse.MouseMode
import com.jediterm.terminal.model.StyleState
import com.jediterm.terminal.model.TerminalTextBuffer
import com.jediterm.terminal.ui.JediTermWidget
import com.jediterm.terminal.ui.TerminalPanel
import com.jediterm.terminal.ui.settings.SettingsProvider
import java.awt.Color
import java.awt.event.InputEvent
import java.awt.event.KeyAdapter
import java.awt.event.KeyEvent
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.awt.event.MouseWheelEvent
import javax.swing.JPopupMenu
import javax.swing.JScrollBar
import javax.swing.SwingUtilities

/** AWT colour from a JediTerm colour. */
internal fun jc(c: com.jediterm.core.Color) = Color(c.red, c.green, c.blue)

/**
 * JediTerm draws the cursor as the inverse of StyleState.current, which is the app's current SGR style
 * (white by default). The panel reads nothing else from current, so it gets this view with a fixed green-on-black one.
 */
private class CursorStyleState(private val real: StyleState, private val colors: () -> AzothSettings) : StyleState() {
    override fun getCurrent(): TextStyle = colors().let { TextStyle(TerminalColor(it.cursor), TerminalColor(it.background)) }
    override fun getDefaultForeground(): TerminalColor = real.defaultForeground
    override fun getDefaultBackground(): TerminalColor = real.defaultBackground
}

/** Terminal panel that exposes the cell size and whether the app asked for mouse reporting. */
class AzothPanel(private val az: AzothSettings, private val buf: TerminalTextBuffer, private val realStyle: StyleState) :
    TerminalPanel(az, buf, CursorStyleState(realStyle) { az }) {
    /** Show [c] now: new default text style, fresh colour caches, repaint (text already on screen is redrawn). */
    fun applyColors(c: TermColors) {
        az.colors = c
        realStyle.setDefaultStyle(TextStyle(TerminalColor(az.foreground), TerminalColor(az.background)))
        JediTermInternals.resetColorCache(this)
        background = jc(az.background)
        repaint()
    }

    @Volatile var mouseReporting = false
    override fun terminalMouseModeSet(mode: MouseMode) {
        mouseReporting = mode != MouseMode.MOUSE_REPORTING_NONE
        super.terminalMouseModeSet(mode)
    }

    @Volatile private var encoding = MouseEncoding.X10
    override fun setMouseFormat(format: MouseFormat) {
        encoding = when (format) {
            MouseFormat.MOUSE_FORMAT_SGR -> MouseEncoding.SGR
            MouseFormat.MOUSE_FORMAT_URXVT -> MouseEncoding.URXVT
            MouseFormat.MOUSE_FORMAT_XTERM_EXT -> MouseEncoding.UTF8
            else -> MouseEncoding.X10
        }
        super.setMouseFormat(format)
    }

    /** Set by the owner: bytes for the program (the terminal's connector). */
    var sendToProgram: (ByteArray) -> Unit = {}
    private val notches = WheelNotches()

    /**
     * Normal screen: the wheel scrolls Azoth's own scrollback. Alternate screen (Claude Code's full-screen UI): never
     * arrow keys (they move its input box); if the program tracks the mouse it gets wheel reports in the encoding it
     * chose, one per notch, and scrolls itself; otherwise nothing. Shift+wheel is ignored there.
     */
    override fun handleMouseWheelEvent(e: MouseWheelEvent, bar: JScrollBar) {
        if (!buf.isUsingAlternateBuffer) return super.handleMouseWheelEvent(e, bar)
        e.consume()
        if (!mouseReporting || e.isShiftDown) return
        val n = notches.add(e.preciseWheelRotation)
        if (n == 0) return
        val (col, row) = WheelReport.cell(e.x, e.y, insetXPx, cellWidth, cellHeight, buf.width, buf.height)
        val mods = (if (e.isControlDown) WheelReport.CTRL else 0) or (if (e.isAltDown) WheelReport.ALT else 0)
        val report = WheelReport.encode(n > 0, col, row, encoding, mods)
        repeat(kotlin.math.abs(n)) { sendToProgram(report.toByteArray(encoding.charset)) }
    }

    /** Right-click pastes (JediTerm would open its menu): paste, then hand back a menu that never shows. */
    override fun createPopupMenu(p: com.jediterm.terminal.ui.TerminalActionProvider): JPopupMenu {
        paste()
        return object : JPopupMenu() { override fun show(invoker: java.awt.Component?, x: Int, y: Int) {} }
    }

    /** JediTerm's own paste path, so bracketed paste works. */
    fun paste() { actions.firstOrNull { it.name == "Paste" }?.actionPerformed(null) }

    /** Draws the normal paint (with the watermark behind the text), then the cursor glyph on top ([CursorGlyphPainter]). */
    override fun paintComponent(g: java.awt.Graphics) {
        val g2 = g as java.awt.Graphics2D
        val img = watermarkImage(g2)
        if (img == null) super.paintComponent(g)
        else {
            val sq = IconGeometry.centered(width, height)
            super.paintComponent(WatermarkGraphics(g2, jc(az.background), width, height, { b -> b.drawImage(img, sq.x, sq.y, sq.size, sq.size, null); b.dispose() }))
        }
        try { glyphPainter.paint(g2) } catch (_: Exception) {}
    }

    /** The picture drawn behind the text, or null: big, centered, square, 60% of the smaller side, in the icon colour. */
    @Volatile var watermark: Watermark? = null

    private fun watermarkImage(g: java.awt.Graphics2D): java.awt.image.BufferedImage? {
        val w = watermark ?: return null
        val size = IconGeometry.squareSize(width, height)
        if (size <= 0) return null
        val px = Math.ceil(size * g.transform.scaleX.coerceAtLeast(1.0)).toInt()      // device pixels, so it stays sharp when scaled
        return IconRaster.renderFile(w.file, px, w.argb)
    }

    private val glyphPainter = CursorGlyphPainter(this, az, buf)

    val cellWidth get() = myCharSize.width
    val cellHeight get() = myCharSize.height
    /** JediTerm's protected metrics and font lookup, for [CursorGlyphPainter]. */
    val insetXPx get() = getInsetX()
    fun fontFor(ch: Char, style: TextStyle): java.awt.Font = getFontToDisplay(charArrayOf(ch), 0, 1, style)
}
