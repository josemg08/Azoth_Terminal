package azoth.core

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
