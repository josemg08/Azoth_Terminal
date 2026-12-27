package azoth.core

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
