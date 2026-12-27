package azoth.core

/**
 * Replaces exact escape sequences in the shell's output ([rules]: found -> replacement). A sequence split across
 * chunks is held until it can be decided. Everything else passes through untouched.
 */
class EscapeRewriter(private val rules: Map<String, String>) {
    private var held = ""

    fun feed(chunk: String): String {
        if (rules.isEmpty()) return chunk
        var text = held + chunk
        for ((from, to) in rules) text = text.replace(from, to)
        val keep = (1 until rules.keys.maxOf { it.length }).lastOrNull { n ->
            n <= text.length && rules.keys.any { it.startsWith(text.takeLast(n)) && it.length > n }
        } ?: 0
        held = text.takeLast(keep)
        return text.dropLast(keep)
    }
}
