package azoth.core

import azoth.core.TabColors
import azoth.core.TermColors
import kotlinx.serialization.Serializable

/**
 * One terminal the user has had. [id] is unique forever (unlike a tab id, which restarts every run); the same entry is
 * updated while the tab is open and kept after it closes. [open] is true while a tab shows it, and stays true when the
 * app ends, which is how the next start knows what to bring back.
 */
@Serializable
data class HistoryEntry(
    val id: String,
    val title: String,
    val cwd: String,
    val colors: TermColors,
    val paletteName: String? = null,
    val basedOn: String? = null,
    val pinned: Boolean = false,
    val lastUsed: Long,
    val open: Boolean = false,
    /** Tab bar colours and icon; older files have none, which means the default look. */
    val look: TabLook = TabLook(),
) {
    /** The colours as [TabColors] for tab [tabId]. */
    fun tabColors(tabId: Int) = TabColors(tabId, paletteName, basedOn, colors, look)
}

/** The whole saved history: [entries], plus the tab order and active tab of the last session. */
@Serializable
data class HistoryLog(
    val entries: List<HistoryEntry> = emptyList(),
    val order: List<String> = emptyList(),
    val active: String? = null,
) {
    fun get(id: String): HistoryEntry? = entries.firstOrNull { it.id == id }

    /** Insert or replace the entry with the same id, then apply the cap. */
    fun upsert(e: HistoryEntry, max: Int = MAX_ENTRIES): HistoryLog {
        val has = entries.any { it.id == e.id }
        val list = if (has) entries.map { if (it.id == e.id) e else it } else entries + e
        return copy(entries = list).capped(max)
    }

    /** Which tabs are open now, in tab order, and which one is active. Everything else counts as closed. */
    fun withSession(openIds: List<String>, activeId: String?): HistoryLog {
        val set = openIds.toSet()
        return copy(
            entries = entries.map { if ((it.id in set) != it.open) it.copy(open = it.id in set) else it },
            order = openIds, active = activeId,
        )
    }

    /** Icon files any entry still uses. */
    fun iconNames(): Set<String> = entries.mapNotNull { it.look.icon }.toSet()

    /** Previous terminals for the panel: not open, newest first. */
    fun closedNewestFirst(): List<HistoryEntry> =
        entries.withIndex().filter { !it.value.open }
            .sortedWith(compareByDescending<IndexedValue<HistoryEntry>> { it.value.lastUsed }.thenByDescending { it.index })
            .map { it.value }

    /** "Clear history": removes the closed entries; terminals that are open stay. */
    fun clearClosed(): HistoryLog = copy(entries = entries.filter { it.open })

    /** Over [max] entries, the oldest closed ones go first. Open entries are never dropped. */
    fun capped(max: Int = MAX_ENTRIES): HistoryLog {
        val extra = entries.size - max
        if (extra <= 0) return this
        val drop = entries.withIndex().filter { !it.value.open }
            .sortedWith(compareBy<IndexedValue<HistoryEntry>> { it.value.lastUsed }.thenBy { it.index })
            .take(extra).map { it.index }.toSet()
        return copy(entries = entries.filterIndexed { i, _ -> i !in drop })
    }

    companion object { const val MAX_ENTRIES = 200 }
}

/** Where a reopened terminal starts. */
sealed interface StartDir {
    /** The saved folder still exists. */
    data class Same(val path: String) : StartDir
    /** The saved folder is gone; [home] is the offer. */
    data class Missing(val wanted: String, val home: String) : StartDir
}

object Reopen {
    fun pickDirectory(cwd: String, exists: (String) -> Boolean, home: String): StartDir =
        if (cwd.isNotBlank() && exists(cwd)) StartDir.Same(cwd) else StartDir.Missing(cwd, home)

    /** Where a duplicated tab's shell starts: its current folder, else the folder it was started in, else [home]. Never throws. */
    fun startDirectory(cwd: String, startDir: String, home: String, exists: (String) -> Boolean): String =
        listOf(cwd, startDir).firstOrNull { it.isNotBlank() && runCatching { exists(it) }.getOrDefault(false) } ?: home
}

/** One tab to bring back at startup. [dir] is where its shell starts (home when the saved folder is gone). */
data class RestoreTab(val entry: HistoryEntry, val dir: String)

data class RestorePlan(val tabs: List<RestoreTab>, val activeIndex: Int) {
    companion object {
        /** The tabs that were open when the app last closed, pinned ones first; null when there were none (start one default tab). */
        fun of(log: HistoryLog, exists: (String) -> Boolean, home: String): RestorePlan? {
            val open = log.order.mapNotNull { id -> log.get(id)?.takeIf { it.open } }.distinctBy { it.id }
            if (open.isEmpty()) return null
            val sorted = open.filter { it.pinned } + open.filterNot { it.pinned }
            val tabs = sorted.map { e -> RestoreTab(e, if (e.cwd.isNotBlank() && exists(e.cwd)) e.cwd else home) }
            val active = tabs.indexOfFirst { it.entry.id == log.active }.takeIf { it >= 0 } ?: 0
            return RestorePlan(tabs, active)
        }
    }
}

/** "5 min ago" style text for the history list. */
object TimeAgo {
    fun format(now: Long, then: Long): String {
        val s = (now - then).coerceAtLeast(0) / 1000
        return when {
            s < 60 -> "just now"
            s < 3600 -> "${s / 60} min ago"
            s < 86400 -> "${s / 3600} h ago"
            s < 2 * 86400 -> "yesterday"
            s < 30 * 86400 -> "${s / 86400} days ago"
            else -> java.time.Instant.ofEpochMilli(then).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString()
        }
    }
}
