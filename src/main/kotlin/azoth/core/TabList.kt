package azoth.core

/** One tab: [id] never changes and is never reused; [title] is what the bar shows. */
data class TabState(val id: Int, val title: String, val pinned: Boolean = false)

/**
 * The tab bar as plain data: order, pinned group first, which tab is active. Every change returns a new list.
 * The UI keeps one terminal per id; it starts one for ids that appear and ends one for ids that vanish.
 */
data class TabList(val tabs: List<TabState>, val activeId: Int, private val nextId: Int) {
    init { require(tabs.isNotEmpty() && tabs.any { it.id == activeId }) }

    val active: TabState get() = tabs.first { it.id == activeId }
    private val pinnedCount get() = tabs.count { it.pinned }
    private fun find(id: Int) = tabs.firstOrNull { it.id == id }

    /** New tab at the end (after the pinned group, after the other tabs), made active. */
    fun add(title: String): TabList =
        TabList(tabs + TabState(nextId, title), nextId, nextId + 1)

    /**
     * A new tab called [title] right after tab [id], unpinned and active (the source's pin state is not copied).
     * A pinned source puts it first in the unpinned group, so the pinned group stays on the left. Unknown id: no change.
     */
    fun duplicate(id: Int, title: String): TabList {
        val i = tabs.indexOfFirst { it.id == id }
        if (i < 0) return this
        val at = maxOf(i + 1, pinnedCount)
        return TabList(tabs.take(at) + TabState(nextId, title) + tabs.drop(at), nextId, nextId + 1)
    }

    fun select(id: Int): TabList = if (find(id) == null) this else copy(activeId = id)

    fun rename(id: Int, title: String): TabList =
        copy(tabs = tabs.map { if (it.id == id) it.copy(title = title) else it })

    /** Closing a pinned tab must be confirmed first. */
    fun needsConfirm(id: Int): Boolean = find(id)?.pinned == true

    /**
     * Remove the tab. If it was the active one, the tab that took its place (the right neighbour, else the left) is
     * active. Closing the last tab replaces it with a fresh one called [newTitle]; the app never ends from here.
     */
    fun close(id: Int, newTitle: String): TabList {
        val i = tabs.indexOfFirst { it.id == id }
        if (i < 0) return this
        if (tabs.size == 1) return TabList(listOf(TabState(nextId, newTitle)), nextId, nextId + 1)
        val rest = tabs.filterIndexed { j, _ -> j != i }
        val active = if (id != activeId) activeId else rest[minOf(i, rest.size - 1)].id
        return copy(tabs = rest, activeId = active)
    }

    /** Pinning moves the tab to the end of the pinned group (leftmost tabs stay pinned in the order they were pinned). */
    fun pin(id: Int): TabList {
        val t = find(id) ?: return this
        if (t.pinned) return this
        val rest = tabs.filter { it.id != id }
        val at = rest.count { it.pinned }
        return copy(tabs = rest.take(at) + t.copy(pinned = true) + rest.drop(at))
    }

    /** Unpinning moves the tab to the first place after the pinned group. */
    fun unpin(id: Int): TabList {
        val t = find(id) ?: return this
        if (!t.pinned) return this
        val rest = tabs.filter { it.id != id }
        val at = rest.count { it.pinned }
        return copy(tabs = rest.take(at) + t.copy(pinned = false) + rest.drop(at))
    }

    /**
     * Where a tab dragged to [toIndex] really lands. DESIGN RULE: pinned tabs stay grouped on the left and a drag moves a
     * tab only WITHIN its own group (pinned among pinned, unpinned among unpinned), so [toIndex] is clamped to the group.
     * Pinning and unpinning stay the separate right-click action. Unknown id: null.
     */
    fun dropIndex(id: Int, toIndex: Int): Int? {
        val t = find(id) ?: return null
        val range = if (t.pinned) 0 until pinnedCount else pinnedCount until tabs.size
        return toIndex.coerceIn(range.first, range.last)
    }

    /** Drag-reorder: the tab goes to [toIndex] (clamped to its group, see [dropIndex]). Same place or unknown id: no change. The active tab stays active. */
    fun move(id: Int, toIndex: Int): TabList {
        val to = dropIndex(id, toIndex) ?: return this
        val from = tabs.indexOfFirst { it.id == id }
        if (from == to) return this
        val rest = tabs.filterIndexed { i, _ -> i != from }
        return copy(tabs = rest.take(to) + tabs[from] + rest.drop(to))
    }

    /** Next tab to the right, wrapping around. */
    fun next(): TabList = step(1)
    fun previous(): TabList = step(-1)
    private fun step(d: Int): TabList {
        val i = tabs.indexOfFirst { it.id == activeId }
        return copy(activeId = tabs[(i + d + tabs.size) % tabs.size].id)
    }

    companion object {
        fun first(title: String) = TabList(listOf(TabState(0, title)), 0, 1)

        /** Tabs brought back at startup: ids 0.., pinned ones first (as given), [activeIndex] active. */
        fun restore(tabs: List<Pair<String, Boolean>>, activeIndex: Int): TabList {
            require(tabs.isNotEmpty())
            val states = tabs.mapIndexed { i, (title, pinned) -> TabState(i, title, pinned) }
            return TabList(states.filter { it.pinned } + states.filterNot { it.pinned }, activeIndex.coerceIn(tabs.indices), tabs.size)
        }
    }
}

/** Tab title: a shell name, or the folder name when the terminal's own title is a simple path. */
object TabTitle {
    fun from(raw: String?, shell: String): String {
        val t = raw?.trim().orEmpty().trim('"')
        if (t.isEmpty()) return shell
        val last = t.trimEnd('\\', '/').substringAfterLast('\\').substringAfterLast('/')
        if (last.isEmpty() || last.contains(':')) return shell      // "C:" or a drive root
        if (last.lowercase().endsWith(".exe")) return shell          // the shell's own path
        if (last.length > 21 || last.any { it.isISOControl() }) return shell
        return last
    }

    fun shellName(command: List<String>): String =
        command.first().substringAfterLast('\\').substringAfterLast('/').removeSuffix(".exe")
}
