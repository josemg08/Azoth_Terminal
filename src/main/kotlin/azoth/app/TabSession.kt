package azoth.app

import azoth.core.HistoryEntry
import azoth.core.KeyAction
import azoth.core.Palettes
import azoth.core.Platform
import azoth.core.Reopen
import azoth.core.RestorePlan
import azoth.core.RestoreTab
import azoth.core.TabList
import azoth.core.TabState
import azoth.core.TabTitle
import azoth.term.TabTerminal
import azoth.term.TerminalFactory
import azoth.term.TerminalStart
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.UUID

/**
 * The live tabs: the pure [TabList] plus one terminal per tab id (started for each new id, ended for each closed one).
 * [onClosing] runs for a tab about to go, before its terminal and colours are forgotten; [onChange] after every change.
 */
class TabSession(
    private val platform: Platform,
    private val shell: String,
    private val home: String,
    plan: RestorePlan?,
    private val look: LookController,
    val terminals: MutableMap<Int, TabTerminal>,
    private val newTerminal: TerminalFactory,
    private val exists: (String) -> Boolean,
    private val onClosing: (TabState) -> Unit,
    private val onChange: () -> Unit,
) {
    val host = TabHost()
    /** Tab id -> the history entry id it is saved under. */
    val entryIds = mutableMapOf<Int, String>()
    /** Tabs to bring back from the last run, by the tab id they will get. */
    private val specs = mutableMapOf<Int, RestoreTab>()
    /** Duplicated tabs' folders, by the tab id they will get. */
    private val duplicateDirs = mutableMapOf<Int, String>()

    var list by mutableStateOf(
        plan?.let { p ->
            p.tabs.forEachIndexed { i, t -> specs[i] = t }
            TabList.restore(p.tabs.map { title(it.dir) to it.entry.pinned }, p.activeIndex)
        } ?: TabList.first(title(home)),
    )
        private set

    /** Ids of the tabs where the AI is working now (see [azoth.core.TabActivity]). Changes only on the UI thread. */
    var busy by mutableStateOf(emptySet<Int>())
        private set
    /** Runs once a second, only while some tab is busy, so a signal that is never repeated still expires. */
    private val busyTimer = javax.swing.Timer(1000) { refreshBusy() }

    private fun refreshBusy() {
        val now = terminals.filterValues { it.busy }.keys
        if (now != busy) busy = now
        if (now.isEmpty()) busyTimer.stop() else if (!busyTimer.isRunning) busyTimer.start()
    }

    private fun title(dir: String) = TabTitle.from(dir, shell)

    fun start() = apply(list)
    fun newTab() = apply(list.add(title(home)))
    fun select(id: Int) = apply(list.select(id))
    fun pin(id: Int) = apply(list.pin(id))
    fun unpin(id: Int) = apply(list.unpin(id))
    fun move(id: Int, to: Int) { val new = list.move(id, to); if (new !== list) apply(new) }
    fun close(id: Int) = apply(list.close(id, title(home)))

    /** Open [e] in [dir] as a new tab (or switch to it when it is already open). */
    fun open(e: HistoryEntry, dir: String) {
        entryIds.entries.firstOrNull { it.value == e.id }?.let { select(it.key); return }
        val added = list.add(title(dir))
        val id = added.activeId
        specs[id] = RestoreTab(e, dir)
        apply(if (e.pinned) added.pin(id) else added)
    }

    /**
     * New tab right after [id] (unpinned, active): a normal new tab with the default look and a fresh shell in that tab's
     * current folder (its start folder, else home, when that is gone). Only the folder is taken from [id]; its name comes from it.
     */
    fun duplicate(id: Int) {
        val src = terminals[id] ?: return
        val dir = Reopen.startDirectory(src.cwd, src.startDir, home, exists)
        val added = list.duplicate(id, title(dir))
        if (added === list) return
        duplicateDirs[added.activeId] = dir
        apply(added)
    }

    /** App ends: end the shells. */
    fun closeAll() { busyTimer.stop(); for (t in terminals.values) t.close(); terminals.clear() }

    private fun apply(new: TabList) {
        val old = list
        list = new
        val ids = new.tabs.map { it.id }.toSet()
        for (id in ids) if (id !in terminals) startTab(id)
        for (t in old.tabs) if (t.id !in ids) {
            onClosing(t)
            terminals.remove(t.id)?.let { host.remove(t.id, it); it.close() }
            entryIds.remove(t.id)
            look.forget(t.id)
        }
        refreshBusy()
        onChange()
    }

    private fun startTab(id: Int) {
        val spec = specs.remove(id)
        entryIds[id] = spec?.entry?.id ?: UUID.randomUUID().toString()
        terminals[id] = newTerminal(TerminalStart(
            colors = spec?.entry?.colors ?: Palettes.azoth.colors,
            watermark = look.watermarkOf(look.begin(id, spec?.entry)),
            startDir = spec?.dir ?: duplicateDirs.remove(id) ?: home,
            onActivity = { javax.swing.SwingUtilities.invokeLater(::refreshBusy) },
            onCwd = { d -> if (list.tabs.any { it.id == id }) { list = list.rename(id, title(d)); onChange() } },
            onTabKey = { a -> when (a) {
                KeyAction.NewTab -> newTab()
                KeyAction.NextTab -> select(list.next().activeId)
                KeyAction.PrevTab -> select(list.previous().activeId)
                else -> {}
            } },
        ))
    }
}
