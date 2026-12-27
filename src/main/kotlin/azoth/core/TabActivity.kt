package azoth.core

/**
 * Is the AI working in this tab? Fed with what the program prints, never polled by itself:
 * a window title that starts with a spinner glyph (Claude Code: braille dots, or ◐◑◒◓), or an OSC 9;4 progress report
 * (state 1 normal, 3 indeterminate = busy; 0 remove, 2 error, 4 paused = not busy).
 * Each signal expires on its own ([titleTtlMs], [progressTtlMs]) so a missing stop signal never leaves a spinner on.
 * [now] is the clock (milliseconds), injected for tests. Thread-safe.
 */
class TabActivity(private val now: () -> Long = System::currentTimeMillis, private val titleTtlMs: Long = TITLE_TTL, private val progressTtlMs: Long = PROGRESS_TTL) {
    @Volatile private var titleUntil = 0L
    @Volatile private var progressUntil = 0L

    /** A window title was set (OSC 0 or 2). The spinner glyph keeps the title signal alive; any other title ends it. */
    fun onTitle(title: String) { titleUntil = if (isSpinner(title)) now() + titleTtlMs else 0L }

    /** An OSC 9;4 report with this state. */
    fun onProgress(state: Int) { progressUntil = if (state == 1 || state == 3) now() + progressTtlMs else 0L }

    val busy: Boolean get() = now() < maxOf(titleUntil, progressUntil)

    companion object {
        const val TITLE_TTL = 5_000L
        const val PROGRESS_TTL = 60_000L
        private val rotors = "◐◑◒◓"

        /** The title's first non-space character is a spinner glyph (a braille dot pattern or a rotating circle). */
        fun isSpinner(title: String): Boolean {
            val c = title.firstOrNull { !it.isWhitespace() } ?: return false
            return c in '\u2801'..'\u28FF' || c in rotors
        }

        /** The state in an OSC body "9;4;state[;progress]", or null when it is not a progress report. */
        fun progressState(body: String): Int? {
            if (!body.startsWith("9;4;")) return null
            return body.substring(4).substringBefore(';').toIntOrNull()?.takeIf { it in 0..4 }
        }
    }
}
