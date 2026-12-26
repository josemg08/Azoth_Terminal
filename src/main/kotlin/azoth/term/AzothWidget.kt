package azoth.term

import azoth.core.ClickCursor
import azoth.core.KeyAction
import azoth.core.KeyChord
import azoth.core.KeyPolicy
import azoth.colors.AzothPalette
import com.jediterm.terminal.TerminalColor
import com.jediterm.terminal.TextStyle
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
import javax.swing.JPopupMenu
import javax.swing.JScrollBar
import javax.swing.SwingUtilities

/**
 * JediTerm draws the cursor as the inverse of StyleState.current, which is the app's current SGR style
 * (white by default). The panel reads nothing else from current, so it gets this view with a fixed green-on-black one.
 */
private fun jc(c: com.jediterm.core.Color) = Color(c.red, c.green, c.blue)

private class CursorStyleState(private val real: StyleState) : StyleState() {
    private val cursorStyle = TextStyle(TerminalColor(AzothPalette.cursor), TerminalColor(AzothPalette.background))
    override fun getCurrent(): TextStyle = cursorStyle
    override fun getDefaultForeground(): TerminalColor = real.defaultForeground
    override fun getDefaultBackground(): TerminalColor = real.defaultBackground
}

/** Terminal panel that exposes the cell size and whether the app asked for mouse reporting. */
class AzothPanel(s: SettingsProvider, private val buf: TerminalTextBuffer, st: StyleState) : TerminalPanel(s, buf, st) {
    @Volatile var mouseReporting = false
    override fun terminalMouseModeSet(mode: MouseMode) {
        mouseReporting = mode != MouseMode.MOUSE_REPORTING_NONE
        super.terminalMouseModeSet(mode)
    }
    /** Right-click pastes (JediTerm would open its menu): paste, then hand back a menu that never shows. */
    override fun createPopupMenu(p: com.jediterm.terminal.ui.TerminalActionProvider): JPopupMenu {
        paste()
        return object : JPopupMenu() { override fun show(invoker: java.awt.Component?, x: Int, y: Int) {} }
    }

    /** JediTerm's own paste path, so bracketed paste works. */
    fun paste() { actions.firstOrNull { it.name == "Paste" }?.actionPerformed(null) }

    /** Copy the selection to the system clipboard and clear it (JediTerm's private handleCopy(unselect, systemSelection)). */
    fun copyAndClear() {
        val m = TerminalPanel::class.java.getDeclaredMethod("handleCopy", Boolean::class.javaPrimitiveType, Boolean::class.javaPrimitiveType)
        m.isAccessible = true
        m.invoke(this, true, false)
    }

    /** Remove the selection (JediTerm keeps it in a private field). */
    fun dropSelection() {
        val f = TerminalPanel::class.java.getDeclaredField("mySelection")
        f.isAccessible = true
        f.set(this, null)
        repaint()
    }

    /**
     * JediTerm draws the cursor cell from that cell's own style (PSReadLine colours, bold...), so the glyph under the
     * block keeps its own colour. After the normal paint, redraw that one cell: cursor colour block, background-colour glyph.
     * Only while the cursor block is showing (the unfocused hollow outline is untouched).
     */
    override fun paintComponent(g: java.awt.Graphics) {
        super.paintComponent(g)
        try { paintCursorGlyph(g as java.awt.Graphics2D) } catch (_: Exception) {}
    }

    private fun paintCursorGlyph(g: java.awt.Graphics2D) {
        val cursor = TerminalPanel::class.java.getDeclaredField("myCursor").apply { isAccessible = true }.get(this)
        val cc = cursor.javaClass
        fun call(n: String) = cc.getDeclaredMethod(n).apply { isAccessible = true }.invoke(cursor)
        if ((call("computeCursorState") as Enum<*>).name != "SHOWING") return
        if (!(call("getEffectiveShape") as Enum<*>).name.endsWith("BLOCK")) return
        val col = call("getCoordX") as Int
        val row = call("getCoordY") as Int
        if (row < 0 || row >= buf.height) return
        buf.lock()
        val (ch, cell) = try { buf.getStyledCharAt(col, row) } finally { buf.unlock() }
        val x = col * myCharSize.width + getInsetX()
        val y = row * myCharSize.height
        g.color = jc(AzothPalette.cursor)
        g.fillRect(x, y, myCharSize.width, myCharSize.height)
        if (ch == ' ' || ch.code < 32) return
        val style = cell ?: TextStyle(null, null)
        g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
        g.font = getFontToDisplay(charArrayOf(ch), 0, 1, style)
        g.color = jc(AzothPalette.background)
        g.drawString(ch.toString(), x, y + myCharSize.height - g.fontMetrics.descent)
    }

    val cellWidth get() = myCharSize.width
    val cellHeight get() = myCharSize.height
}

/** JediTerm widget with a dark scrollbar and click-to-cursor at the prompt. */
class AzothWidget(settings: SettingsProvider) : JediTermWidget(settings) {
    /** Set by the owner: called when Enter is pressed after the shell ended. */
    var onRestart: (() -> Unit)? = null
    @Volatile var shellEnded = false

    /** Print the notice in the terminal itself; Enter then restarts. */
    fun showEnded() {
        shellEnded = true
        terminal.writeCharacters("\r\n[Process ended. Press Enter to restart.]\r\n")
        terminalPanel.repaint()
    }

    private fun interrupt() { ttyConnector?.write(byteArrayOf(3)) }

    init {
        background = Color(0, 0, 0)
        val panel = terminalPanel as AzothPanel
        val click = object : MouseAdapter() {
            private var pressed: java.awt.Point? = null
            private fun desc(tag: String, e: MouseEvent) =
                "$tag x=${e.x} y=${e.y} btn=${e.button} clicks=${e.clickCount} mods=${e.modifiersEx} sel=${panel.selection != null} src=${e.source.javaClass.simpleName}"
            override fun mousePressed(e: MouseEvent) {
                MouseLog.log(desc("pressed", e))
                pressed = if (SwingUtilities.isLeftMouseButton(e)) e.point else null
            }
            override fun mouseClicked(e: MouseEvent) { MouseLog.log(desc("clicked", e)) }
            override fun mouseReleased(e: MouseEvent) {
                MouseLog.log(desc("released", e))
                val p = pressed ?: return MouseLog.log("  skip: no left press recorded")
                pressed = null
                if (!SwingUtilities.isLeftMouseButton(e)) return MouseLog.log("  skip: not left button")
                if (e.clickCount != 1) return MouseLog.log("  skip: double/triple click selects a word or line")
                val plain = e.modifiersEx and (InputEvent.SHIFT_DOWN_MASK or InputEvent.CTRL_DOWN_MASK or InputEvent.ALT_DOWN_MASK) == 0
                if (!plain) return MouseLog.log("  skip: modifier held")
                val scale = panel.graphicsConfiguration?.defaultTransform?.scaleX ?: 1.0
                if (!ClickCursor.isPlainClick(p.x, p.y, e.x, e.y, scale)) return MouseLog.log("  skip: drag (press ${p.x},${p.y} scale $scale)")
                // A click is not a selection: drop any zero-length selection JediTerm started on press.
                panel.selection?.let { sel ->
                    if (sel.start == sel.end) { MouseLog.log("  cleared zero-length selection"); panel.dropSelection() }
                }
                moveCursorTo(panel, e.x, e.y)
            }
        }
        panel.addMouseListener(click)
        panel.addCustomKeyListener(object : KeyAdapter() {
            override fun keyPressed(e: KeyEvent) {
                if (shellEnded) {
                    if (e.keyCode == KeyEvent.VK_ENTER) onRestart?.invoke()
                    e.consume(); return
                }
                val chord = KeyChord(e.keyCode, e.isControlDown, e.isShiftDown, e.isAltDown)
                when (KeyPolicy.decide(chord, panel.selection != null)) {
                    KeyAction.Copy -> panel.copyAndClear()
                    KeyAction.Paste -> panel.paste()
                    KeyAction.Interrupt -> interrupt()
                    KeyAction.Block -> {}
                    KeyAction.PassThrough -> return
                }
                e.consume()
            }
            override fun keyTyped(e: KeyEvent) {
                if (shellEnded || KeyPolicy.swallowTyped(e.keyChar)) e.consume()
            }
        })
    }

    override fun createTerminalPanel(s: SettingsProvider, st: StyleState, b: TerminalTextBuffer): TerminalPanel =
        AzothPanel(s, b, CursorStyleState(st))

    override fun createScrollBar(): JScrollBar = darkScrollBar()

    private fun moveCursorTo(panel: AzothPanel, x: Int, y: Int) {
        val buf = terminalTextBuffer
        if (buf.isUsingAlternateBuffer) return MouseLog.log("  skip: alternate buffer")
        if (panel.verticalScrollModel.value != 0) return MouseLog.log("  skip: scrolled back (${panel.verticalScrollModel.value})")
        if (panel.cellWidth <= 0 || panel.cellHeight <= 0) return MouseLog.log("  skip: no cell size")
        val cols = buf.width
        val rows = buf.height
        val clickRow = y / panel.cellHeight
        val clickCol = x / panel.cellWidth
        val cursorRow = terminal.cursorY - 1
        val cursorCol = terminal.cursorX - 1
        val keys: String? = buf.run {
            lock()
            try {
                val block = ClickCursor.inputBlock(cursorRow, rows) { r -> getLine(r).isWrapped }
                val last = getLine(block.last).text.trimEnd(' ', '\u0000')
                val textEnd = (block.last - block.first) * cols + last.length
                ClickCursor.keys(clickRow, clickCol, cursorRow, cursorCol, cols, block, textEnd)
            } finally { unlock() }
        }
        MouseLog.log("  cell=${panel.cellWidth}x${panel.cellHeight} click=$clickRow,$clickCol cursor=$cursorRow,$cursorCol cols=$cols rows=$rows -> " +
            if (keys == null) "no move" else "${keys.length / 3} x ${if (keys.startsWith(ClickCursor.LEFT)) "Left" else "Right"} (${keys.length} chars)")
        if (keys == null) return
        ttyConnector?.write(keys)
    }
}
