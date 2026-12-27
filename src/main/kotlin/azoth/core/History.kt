package azoth.core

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
