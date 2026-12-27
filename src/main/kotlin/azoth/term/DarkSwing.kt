package azoth.term

import azoth.colors.AzothPalette
import azoth.ui.Fib
import java.awt.Color
import java.awt.Dimension
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.Rectangle
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.JScrollBar
import javax.swing.UIManager
import javax.swing.plaf.basic.BasicScrollBarUI

private fun awt(c: com.jediterm.core.Color) = Color(c.red, c.green, c.blue)

/**
 * Terminal scrollbar: pure black track, grey thumb (lighter on hover and while dragged), no arrow buttons, Fibonacci
 * width (13). The colours are fixed, not part of the palette. No thumb when there is nothing to scroll.
 */
class DarkScrollBarUI : BasicScrollBarUI() {
    override fun createDecreaseButton(orientation: Int) = zeroButton()
    override fun createIncreaseButton(orientation: Int) = zeroButton()
    private fun zeroButton() = JButton().apply { preferredSize = Dimension(0, 0); isFocusable = false }
    override fun getPreferredSize(c: JComponent) = Dimension(WIDTH, WIDTH)

    override fun paintTrack(g: Graphics, c: JComponent, r: Rectangle) {
        g.color = TRACK
        g.fillRect(r.x, r.y, r.width, r.height)
    }

    override fun paintThumb(g: Graphics, c: JComponent, r: Rectangle) {
        if (r.isEmpty || !scrollbar.isEnabled) return
        g.color = if (isDragging || isThumbRollover) THUMB_ACTIVE else THUMB
        g.fillRect(r.x + INSET, r.y, r.width - 2 * INSET, r.height)
    }

    companion object {
        val WIDTH = Fib.d13.value.toInt()
        private const val INSET = 2
        val TRACK = Color(0x000000)
        val THUMB = Color(0x808080)
        val THUMB_ACTIVE = Color(0x9A9A9A)
    }
}

/** A click on the track moves one page (the visible rows less one). */
fun darkScrollBar() = object : JScrollBar() {
    override fun getBlockIncrement(direction: Int) = (model.extent - 1).coerceAtLeast(1)
}.apply {
    setUI(DarkScrollBarUI())
    background = DarkScrollBarUI.TRACK
    isOpaque = true
}

/** Dark defaults for any Swing popup, menu or dialog. Call once before creating Swing components. */
fun installDarkSwing() {
    val bg = awt(AzothPalette.background)
    val fg = awt(AzothPalette.foreground)
    val sel = awt(AzothPalette.grey).let { Color(it.red, it.green, it.blue, 255) }
    val border = javax.swing.BorderFactory.createLineBorder(awt(AzothPalette.grey))
    for (k in listOf(
        "Panel.background", "PopupMenu.background", "Menu.background", "MenuItem.background",
        "CheckBoxMenuItem.background", "OptionPane.background", "Viewport.background", "ScrollPane.background",
        "MenuBar.background", "ToolTip.background", "Button.background", "TextField.background",
    )) UIManager.put(k, bg)
    for (k in listOf(
        "Panel.foreground", "PopupMenu.foreground", "Menu.foreground", "MenuItem.foreground",
        "CheckBoxMenuItem.foreground", "OptionPane.messageForeground", "OptionPane.foreground", "ToolTip.foreground",
        "Button.foreground", "TextField.foreground", "Label.foreground",
    )) UIManager.put(k, fg)
    for (k in listOf("Menu.selectionBackground", "MenuItem.selectionBackground", "CheckBoxMenuItem.selectionBackground"))
        UIManager.put(k, sel)
    for (k in listOf("Menu.selectionForeground", "MenuItem.selectionForeground", "CheckBoxMenuItem.selectionForeground"))
        UIManager.put(k, fg)
    UIManager.put("PopupMenu.border", border)
    UIManager.put("ToolTip.border", border)
    UIManager.put("ScrollBarUI", DarkScrollBarUI::class.java.name)
}
