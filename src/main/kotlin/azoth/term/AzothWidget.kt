package azoth.term

import azoth.core.Cell
import azoth.core.IconGeometry
import azoth.icons.IconRaster
import azoth.core.ClickCursor
import azoth.core.InterruptGuard
import azoth.core.PromptLine
import azoth.core.SelectionClamp
import azoth.core.ShellState
import azoth.core.KeyAction
import azoth.core.KeyChord
import azoth.core.KeyPolicy
import azoth.colors.AzothSettings
import azoth.colors.TermColors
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
        runCatching {
            TerminalPanel::class.java.getDeclaredMethod("resetColorCache").apply { isAccessible = true }.invoke(this)
        }
        background = jc(az.background)
        repaint()
    }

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

    /** Replace the selection (JediTerm keeps it in a private field). */
    fun setSelection(sel: com.jediterm.terminal.model.TerminalSelection?) {
        val f = TerminalPanel::class.java.getDeclaredField("mySelection")
        f.isAccessible = true
        f.set(this, sel)
        repaint()
    }

    /** Cut the selection back to real text: nothing after the last character of a row, nothing on empty rows. */
    fun clampSelection() {
        val sel = selection ?: return
        buf.lock()
        try {
            val r = SelectionClamp.clamp(Cell(sel.start.x, sel.start.y), Cell(sel.end.x, sel.end.y)) { y -> lineLen(y) }
            val clamped = r?.let { (a, b) -> com.jediterm.terminal.model.TerminalSelection(
                com.jediterm.core.compatibility.Point(a.x, a.y), com.jediterm.core.compatibility.Point(b.x, b.y)) }
            val same = clamped != null && clamped.start == sel.start && clamped.end == sel.end
            if (!same) setSelection(clamped)
        } finally { buf.unlock() }
    }

    private fun lineLen(y: Int): Int =
        if (y < -buf.historyLinesCount || y >= buf.height) 0 else buf.getLine(y).text.trimEnd(' ', '\u0000').length

    /** Copy the (clamped) selection as clean text, then clear it. Never copies empty cells or control characters. */
    fun copyAndClear() {
        clampSelection()
        val sel = selection
        if (sel != null) {
            val text = buf.run {
                lock()
                try {
                    val (a, b) = if (sel.start.y < sel.end.y || (sel.start.y == sel.end.y && sel.start.x <= sel.end.x)) sel.start to sel.end else sel.end to sel.start
                    SelectionClamp.text(Cell(a.x, a.y), Cell(b.x, b.y), { y -> if (y < -historyLinesCount || y >= height) "" else getLine(y).text }, { y -> getLine(y).isWrapped })
                } finally { unlock() }
            }
            if (text.isNotEmpty()) java.awt.Toolkit.getDefaultToolkit().systemClipboard
                .setContents(java.awt.datatransfer.StringSelection(text), null)
        }
        dropSelection()
    }

    /** Remove the selection. */
    fun dropSelection() = setSelection(null)

    /**
     * JediTerm draws the cursor cell from that cell's own style (PSReadLine colours, bold...), so the glyph under the
     * block keeps its own colour. After the normal paint, redraw that one cell: cursor colour block, background-colour glyph.
     * Only while the cursor block is showing (the unfocused hollow outline is untouched).
     */
    override fun paintComponent(g: java.awt.Graphics) {
        val g2 = g as java.awt.Graphics2D
        val img = watermarkImage(g2)
        if (img == null) super.paintComponent(g)
        else {
            val sq = IconGeometry.centered(width, height)
            super.paintComponent(WatermarkGraphics(g2, jc(az.background), width, height, { b -> b.drawImage(img, sq.x, sq.y, sq.size, sq.size, null); b.dispose() }))
        }
        try { paintCursorGlyph(g2) } catch (_: Exception) {}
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
        g.color = jc(az.cursor)
        g.fillRect(x, y, myCharSize.width, myCharSize.height)
        if (ch == ' ' || ch.code < 32) return
        val style = cell ?: TextStyle(null, null)
        g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
        g.font = getFontToDisplay(charArrayOf(ch), 0, 1, style)
        g.color = jc(az.background)
        g.drawString(ch.toString(), x, y + myCharSize.height - g.fontMetrics.descent)
    }

    val cellWidth get() = myCharSize.width
    val cellHeight get() = myCharSize.height
}

/** JediTerm widget with a dark scrollbar and click-to-cursor at the prompt. */
class AzothWidget(private val azSettings: AzothSettings) : JediTermWidget(azSettings) {
    /** Change this terminal's colours live (call on the UI thread). */
    fun applyColors(c: TermColors) {
        (terminalPanel as AzothPanel).applyColors(c)
        background = jc(azSettings.background)
        repaint()
    }

    /** Set or remove the background icon (call on the UI thread). */
    fun applyWatermark(w: Watermark?) {
        (terminalPanel as AzothPanel).watermark = w
        terminalPanel.repaint()
    }

    /** Set by the owner: called when Enter is pressed after the shell ended. */
    var onRestart: (() -> Unit)? = null
    @Volatile var shellEnded = false

    /** Set by the owner: Ctrl+T / Ctrl+Tab / Ctrl+Shift+Tab were pressed in this terminal. */
    var onTabKey: ((KeyAction) -> Unit)? = null

    /** Print the notice in the terminal itself; Enter then restarts. */
    fun showEnded() {
        shellEnded = true
        terminal.writeCharacters("\r\n[Process ended. Press Enter to restart.]\r\n")
        terminalPanel.repaint()
    }

    /** Set by the owner: is a command (child process of the shell) running right now? */
    var commandRunning: () -> Boolean = { true }
    private val guard = InterruptGuard()

    private fun interrupt() { ttyConnector?.write(byteArrayOf(3)) }

    /** Running command, and whether the input line holds typed text (only read from the cursor row block). */
    private fun shellState(): ShellState {
        val running = runCatching { commandRunning() }.getOrDefault(true)
        val buf = terminalTextBuffer
        val typed = buf.run {
            lock()
            try {
                val row = (terminal.cursorY - 1).coerceIn(0, height - 1)
                val block = ClickCursor.inputBlock(row, height) { r -> getLine(r).isWrapped }
                // The block's last row ends the typed text; a wrapped block means text is there.
                block.first != block.last || PromptLine.hasTypedText(getLine(block.last).text)
            } finally { unlock() }
        }
        return ShellState(running, typed)
    }

    init {
        background = jc(azSettings.background)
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
                panel.clampSelection() // nothing after the end of the text stays selected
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
                val chord = KeyChord(e.keyCode, e.isControlDown, e.isShiftDown, e.isAltDown)
                KeyPolicy.decide(chord, false).takeIf { it == KeyAction.NewTab || it == KeyAction.NextTab || it == KeyAction.PrevTab }?.let {
                    onTabKey?.invoke(it); e.consume(); return
                }
                if (shellEnded) {
                    if (e.keyCode == KeyEvent.VK_ENTER) onRestart?.invoke()
                    e.consume(); return
                }
                if (e.isControlDown) panel.clampSelection()
                when (guard.decide(chord, panel.selection != null, shellState(), System.currentTimeMillis())) {
                    KeyAction.Copy -> panel.copyAndClear()
                    KeyAction.Paste -> panel.paste()
                    KeyAction.Interrupt -> interrupt()
                    KeyAction.Block -> {}
                    KeyAction.PassThrough, KeyAction.NewTab, KeyAction.NextTab, KeyAction.PrevTab -> return
                }
                e.consume()
            }
            override fun keyTyped(e: KeyEvent) {
                if (shellEnded || KeyPolicy.swallowTyped(e.keyChar) || (e.isControlDown && e.keyChar == '\t')) e.consume()
            }
        })
    }

    override fun createTerminalPanel(s: SettingsProvider, st: StyleState, b: TerminalTextBuffer): TerminalPanel =
        AzothPanel(s as AzothSettings, b, st)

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
                val text = { r: Int -> if (r in 0 until rows) getLine(r).text else "" }
                val join = { r: Int -> ClickCursor.joinOf(text, { x -> getLine(x).isWrapped }, r, cols) }
                val block = ClickCursor.inputBlockJoined(cursorRow, rows, join)
                val info = block.map { r ->
                    val t = text(r).trimEnd(' ', '\u0000')
                    val start = if (r > block.first && join(r - 1) == ClickCursor.Join.NEWLINE) ClickCursor.continuationWidth(t) else 0
                    ClickCursor.RowInfo(start, maxOf(t.length, if (r == cursorRow) cursorCol else 0), if (r == block.last) ClickCursor.Join.NONE else join(r))
                }
                MouseLog.log("  block=$block info=$info")
                ClickCursor.keys(clickRow, clickCol, cursorRow, cursorCol, cols, block, info)
            } finally { unlock() }
        }
        MouseLog.log("  cell=${panel.cellWidth}x${panel.cellHeight} click=$clickRow,$clickCol cursor=$cursorRow,$cursorCol cols=$cols rows=$rows -> " +
            if (keys == null) "no move" else "${keys.length / 3} x ${if (keys.startsWith(ClickCursor.LEFT)) "Left" else "Right"} (${keys.length} chars)")
        if (keys == null || !ClickCursor.isArrowsOnly(keys)) return
        ttyConnector?.write(keys)
    }
}
