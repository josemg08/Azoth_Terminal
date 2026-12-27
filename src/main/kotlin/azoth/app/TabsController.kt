package azoth.app

import azoth.core.Platform
import azoth.core.RestorePlan
import azoth.core.TabTitle
import azoth.storage.ColorStore
import azoth.storage.HistoryStore
import azoth.storage.IconStore
import azoth.term.TabTerminal
import azoth.term.TerminalFactory
import azoth.term.terminalTabs
import androidx.compose.runtime.mutableStateMapOf
import java.io.File

/** What the UI talks to: wires the live tabs ([TabSession]), their looks ([LookController]), the saved history ([HistoryController]) and the open dialogs ([DialogState]). */
class TabsController(
    platform: Platform,
    shell: String = TabTitle.shellName(platform.shellCommand()),
    colors: ColorStore = ColorStore(platform.appDir().resolve("colors.json")),
    historyStore: HistoryStore = HistoryStore(platform.appDir().resolve("history.json")),
    icons: IconStore = IconStore(platform.appDir().resolve("icons")),
    exists: (String) -> Boolean = { File(it).isDirectory },
    now: () -> Long = System::currentTimeMillis,
    home: String = platform.homeDir(),
    newTerminal: TerminalFactory = terminalTabs(platform),
) {
    val dialogs = DialogState()
    val terminals = mutableStateMapOf<Int, TabTerminal>()
    val look = LookController(colors, icons, terminals, ::sync)
    private val loaded = historyStore.load()
    private val session = TabSession(
        platform, shell, home, RestorePlan.of(loaded, exists, home), look, terminals, newTerminal, exists,
        onClosing = { history.closed(it); if (dialogs.customizing == it.id) dialogs.customizing = null },
        onChange = ::sync,
    )
    val history: HistoryController = HistoryController(loaded, historyStore, session, look, dialogs, shell, home, exists, now)
    val list get() = session.list
    val host get() = session.host
    /** Tabs where the AI is working now (drives the tab spinner). */
    val busy get() = session.busy

    init {
        look.forgetAll()
        session.start()
        cleanupIcons()
    }

    fun sync() = history.sync()
    fun cleanupIcons() = history.cleanupIcons()
    fun newTab() = session.newTab()
    fun select(id: Int) = session.select(id)
    fun pin(id: Int) = session.pin(id)
    fun unpin(id: Int) = session.unpin(id)

    /** Right-click "Duplicate tab": a new default-look tab in the same folder, right after tab [id]. */
    fun duplicate(id: Int) = session.duplicate(id)

    /** Drag-reorder: the new order is saved by the same sync as any other change. */
    fun move(id: Int, to: Int) = session.move(id, to)

    /** The x button and the menu: a pinned tab goes to the confirm dialog first. */
    fun requestClose(id: Int) { if (list.needsConfirm(id)) dialogs.confirmClose = id else close(id) }
    fun close(id: Int) { dialogs.confirmClose = null; session.close(id) }

    /** App ends: save what is open (it stays marked open, so the next start brings it back), then end the shells. */
    fun closeAll() { sync(); session.closeAll() }
}
