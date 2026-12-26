package azoth.tabs

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import azoth.core.KeyAction
import azoth.core.TabList
import azoth.core.TabTitle
import azoth.platform.ShellLauncher
import azoth.term.TerminalTab

/** Glue between the pure [TabList] and the live terminals: starts a shell for each new id, ends it for each closed id. */
class TabsController(private val shell: String = TabTitle.shellName(ShellLauncher.command())) {
    var list by mutableStateOf(TabList.first(shell))
        private set
    val terminals = mutableStateMapOf<Int, TerminalTab>()
    val host = TabHost()
    /** Pinned tab waiting for the confirm dialog. */
    var confirmClose by mutableStateOf<Int?>(null)

    init { apply(list) }

    private fun apply(new: TabList) {
        val old = list
        list = new
        val ids = new.tabs.map { it.id }.toSet()
        for (id in ids) if (id !in terminals) terminals[id] = TerminalTab(
            onTitle = { raw -> if (id in list.tabs.map { it.id }) list = list.rename(id, TabTitle.from(raw, shell)) },
            onTabKey = { a -> when (a) {
                KeyAction.NewTab -> newTab()
                KeyAction.NextTab -> select(list.next().activeId)
                KeyAction.PrevTab -> select(list.previous().activeId)
                else -> {}
            } },
        )
        for (t in old.tabs) if (t.id !in ids) terminals.remove(t.id)?.let { host.remove(t.id, it); it.close() }
    }

    fun newTab() = apply(list.add(shell))
    fun select(id: Int) = apply(list.select(id))
    fun pin(id: Int) = apply(list.pin(id))
    fun unpin(id: Int) = apply(list.unpin(id))

    /** The x button and the menu: a pinned tab goes to the confirm dialog first. */
    fun requestClose(id: Int) { if (list.needsConfirm(id)) confirmClose = id else close(id) }
    fun close(id: Int) { confirmClose = null; apply(list.close(id, shell)) }

    fun closeAll() { for (t in terminals.values) t.close(); terminals.clear() }
}
