package azoth.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import azoth.core.HistoryEntry
import azoth.core.KeyAction
import azoth.core.Palettes
import azoth.core.Reopen
import azoth.core.RestorePlan
import azoth.core.RestoreTab
import azoth.core.TabList
import azoth.core.TabState
import azoth.core.TabTitle
import azoth.term.TabTerminal
import azoth.term.TerminalStart
import java.util.UUID

/** What [TabSession] tells its owner. */
class TabEvents(
    /** A tab is about to go, its terminal and colours still there. */
    val onClosing: (TabState) -> Unit,
    /** A closed tab's terminal is gone from the list: take it off the screen. */
    val onRemoved: (Int, TabTerminal) -> Unit,
    /** Something changed (tabs, order, folder). */
    val onChange: () -> Unit,
)

/** The live tabs: the pure [TabList] plus one terminal per tab id (started for each new id, ended for each closed one). */
class TabSession(
    private val ctx: ShellContext,
    plan: RestorePlan?,
    private val look: LookController,
    val terminals: MutableMap<Int, TabTerminal>,
    private val events: TabEvents,
) {
    /** Tab id -> the history entry id it is saved under. */
    val entryIds = mutableMapOf<Int, String>()
    /** Tabs to bring back from the last run, by the tab id they will get. */
    private val specs = mutableMapOf<Int, RestoreTab>()
    /** Duplicated tabs' folders, by the tab id they will get. */
    private val duplicateDirs = mutableMapOf<Int, String>()
    private val busyTracker = BusyTracker(terminals)

    var list by mutableStateOf(
        plan?.let { p ->
            p.tabs.forEachIndexed { i, t -> specs[i] = t }
            TabList.restore(p.tabs.map { title(it.dir) to it.entry.pinned }, p.activeIndex)
        } ?: TabList.first(title(ctx.home)),
    )
        private set

    /** Ids of the tabs where the AI is working now. */
    val busy: Set<Int> get() = busyTracker.ids

    private fun title(dir: String) = TabTitle.from(dir, ctx.shell)

    fun start() = apply(list)
    fun newTab() = apply(list.add(title(ctx.home)))
    fun select(id: Int) = apply(list.select(id))
    fun pin(id: Int) = apply(list.pin(id))
    fun unpin(id: Int) = apply(list.unpin(id))
    fun move(id: Int, to: Int) { val new = list.move(id, to); if (new !== list) apply(new) }
    fun close(id: Int) = apply(list.close(id, title(ctx.home)))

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
        val dir = Reopen.startDirectory(src.cwd, src.startDir, ctx.home, ctx.exists)
        val added = list.duplicate(id, title(dir))
        if (added === list) return
        duplicateDirs[added.activeId] = dir
        apply(added)
    }

    /** App ends: end the shells. */
    fun closeAll() { busyTracker.stop(); for (t in terminals.values) t.close(); terminals.clear() }

    private fun apply(new: TabList) {
        val old = list
        list = new
        val ids = new.tabs.map { it.id }.toSet()
        for (id in ids) if (id !in terminals) startTab(id)
        for (t in old.tabs) if (t.id !in ids) endTab(t)
        busyTracker.refresh()
        events.onChange()
    }

    private fun startTab(id: Int) {
        val spec = specs.remove(id)
        entryIds[id] = spec?.entry?.id ?: UUID.randomUUID().toString()
        terminals[id] = ctx.newTerminal(TerminalStart(
            colors = spec?.entry?.colors ?: Palettes.azoth.colors,
            watermark = look.watermarkOf(look.begin(id, spec?.entry)),
            startDir = spec?.dir ?: duplicateDirs.remove(id) ?: ctx.home,
            onActivity = { javax.swing.SwingUtilities.invokeLater(busyTracker::refresh) },
            onCwd = { d -> rename(id, d) },
            onTabKey = ::onTabKey,
        ))
    }

    private fun endTab(t: TabState) {
        events.onClosing(t)
        terminals.remove(t.id)?.let { events.onRemoved(t.id, it); it.close() }
        entryIds.remove(t.id)
        look.forget(t.id)
    }

    private fun rename(id: Int, dir: String) {
        if (list.tabs.none { it.id == id }) return
        list = list.rename(id, title(dir))
        events.onChange()
    }

    private fun onTabKey(a: KeyAction) {
        when (a) {
            KeyAction.NewTab -> newTab()
            KeyAction.NextTab -> select(list.next().activeId)
            KeyAction.PrevTab -> select(list.previous().activeId)
            else -> {}
        }
    }
}
