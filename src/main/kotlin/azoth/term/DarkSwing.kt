package azoth.term

import azoth.colors.AzothPalette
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

/** Thin dark scrollbar: black track, grey thumb (brighter on hover/drag). Width is a Fibonacci step (8). */
class DarkScrollBarUI : BasicScrollBarUI() {
    private val grey = awt(AzothPalette.grey)
    override fun createDecreaseButton(orientation: Int) = zeroButton()
    override fun createIncreaseButton(orientation: Int) = zeroButton()
    private fun zeroButton() = JButton().apply { preferredSize = Dimension(0, 0); isFocusable = false }
    override fun getPreferredSize(c: JComponent) = Dimension(WIDTH, WIDTH)

    override fun paintTrack(g: Graphics, c: JComponent, r: Rectangle) {
        g.color = awt(AzothPalette.background)
        g.fillRect(r.x, r.y, r.width, r.height)
    }

    override fun paintThumb(g: Graphics, c: JComponent, r: Rectangle) {
        if (r.isEmpty || !scrollbar.isEnabled) return
        val alpha = if (isDragging || isThumbRollover) 170 else 100
        (g as Graphics2D).color = Color(grey.red, grey.green, grey.blue, alpha)
        g.fillRect(r.x + 2, r.y, r.width - 3, r.height)
    }

    companion object { const val WIDTH = 8 }
}

fun darkScrollBar() = JScrollBar().apply {
    setUI(DarkScrollBarUI())
    background = awt(AzothPalette.background)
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
