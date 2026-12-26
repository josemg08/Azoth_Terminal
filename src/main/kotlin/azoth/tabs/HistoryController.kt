package azoth.tabs

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import azoth.core.HistoryEntry
import azoth.core.HistoryLog
import azoth.core.Reopen
import azoth.core.StartDir
import azoth.core.TabState
import azoth.core.TabTitle
import azoth.history.HistoryStore

/** Keeps the saved history in step with the open tabs, and runs reopen, restore and clear. */
class HistoryController(
    private var log: HistoryLog,
    private val store: HistoryStore,
    private val session: TabSession,
    private val look: LookController,
    private val dialogs: DialogState,
    private val shell: String,
    private val home: String,
    private val exists: (String) -> Boolean,
    private val now: () -> Long,
) {
    private var saved = log

    /** Previous terminals, newest first (tabs that are open are not listed). */
    var previous by mutableStateOf(log.closedNewestFirst())
        private set

    private fun record(t: TabState, open: Boolean, lastUsed: Long) {
        val c = look.colorsOf(t.id)
        val cwd = session.terminals[t.id]?.cwd ?: home
        log = log.upsert(HistoryEntry(session.entryIds.getValue(t.id), TabTitle.from(cwd, shell), cwd, c.colors, c.paletteName, c.basedOn, t.pinned, lastUsed, open, c.look))
    }

    /** A tab is closing: keep it as a previous terminal (before its colours are forgotten). */
    fun closed(t: TabState) = record(t, open = false, lastUsed = now())

    /** Write every open tab into the history (folder, title, colours, pinned) and save when something changed. Cheap; safe to call often. */
    fun sync() {
        val list = session.list
        val t = now()
        for (tab in list.tabs) {
            val before = log.get(session.entryIds[tab.id] ?: continue)
            val stamp = if (tab.id == list.activeId && (before == null || t - before.lastUsed >= REFRESH_MS)) t else before?.lastUsed ?: t
            record(tab, open = true, lastUsed = stamp)
        }
        log = log.withSession(list.tabs.mapNotNull { session.entryIds[it.id] }, session.entryIds[list.activeId])
        if (log != saved && store.save(log)) saved = log
        val closed = log.closedNewestFirst()
        if (closed != previous) previous = closed
    }

    /** History row clicked: ask first. */
    fun requestReopen(e: HistoryEntry) { dialogs.reopenAsk = e }

    /** "Open" in the confirm: same folder when it still exists, else ask about the home folder. */
    fun confirmReopen() {
        val e = dialogs.reopenAsk ?: return
        dialogs.reopenAsk = null
        when (val d = Reopen.pickDirectory(e.cwd, exists, home)) {
            is StartDir.Same -> open(e, d.path)
            is StartDir.Missing -> dialogs.missingFolder = e
        }
    }

    fun openInHome() { dialogs.missingFolder?.let { open(it, home) }; dialogs.missingFolder = null }

    fun confirmClear() { dialogs.clearAsk = false; log = log.clearClosed(); sync(); cleanupIcons() }

    /** Delete icon files nothing uses (see [LookController.cleanupIcons]). */
    fun cleanupIcons() = look.cleanupIcons(log.iconNames())

    private fun open(e: HistoryEntry, dir: String) { dialogs.historyOpen = false; session.open(e, dir) }

    private companion object { const val REFRESH_MS = 60_000L }
}
