package azoth.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.SwingPanel
import androidx.compose.ui.graphics.Color
import azoth.term.TerminalTab
import azoth.ui.Fib
import java.awt.CardLayout
import java.awt.Color as AwtColor
import javax.swing.JPanel
import javax.swing.SwingUtilities

/**
 * Holds every tab's widget in one card panel: the active one shows, the others stay alive (shell and scrollback intact).
 * [tabs] maps tab id to its terminal; [activeId] is the one to show.
 */
class TabHost {
    private val cards = CardLayout()
    val panel = JPanel(cards).apply { background = AwtColor.BLACK }
    private val known = mutableSetOf<Int>()

    fun sync(tabs: Map<Int, TerminalTab>, activeId: Int) {
        for ((id, t) in tabs) if (known.add(id)) panel.add(t.widget, id.toString())
        cards.show(panel, activeId.toString())
        tabs[activeId]?.widget?.let { w -> SwingUtilities.invokeLater { w.terminalPanel.requestFocusInWindow() } }
        panel.revalidate(); panel.repaint()
    }

    /** Take a closed tab's widget out of the panel. */
    fun remove(id: Int, t: TerminalTab) {
        known.remove(id)
        panel.remove(t.widget)
        panel.revalidate(); panel.repaint()
    }
}

@Composable
fun TabHostView(host: TabHost, tabs: Map<Int, TerminalTab>, activeId: Int, modifier: Modifier = Modifier) {
    SwingPanel(
        factory = { host.panel },
        modifier = modifier.fillMaxSize().background(Color.Black).padding(Fib.d5),
        background = Color.Black,
        update = { host.sync(tabs, activeId) },
    )
}
