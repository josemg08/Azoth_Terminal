package azoth.core

/** What Azoth can tell about the shell when Ctrl+C is pressed. */
data class ShellState(
    /** A command (child process of the shell) is running. */
    val running: Boolean,
    /** The input line at the cursor has typed text after the prompt. */
    val lineHasText: Boolean,
)

/** Row text of the input line: does it hold typed text after a prompt that ends with > $ # or %? */
object PromptLine {
    fun hasTypedText(inputRowText: String): Boolean {
        val t = inputRowText.trimEnd(' ', '\u0000')
        return t.isNotEmpty() && t.last() !in ">$#%"
    }
}

/**
 * Ctrl+C with no selection. While a command runs it always interrupts (Claude Code needs a quick second press).
 * At an idle prompt it never touches typed text, and sends at most one interrupt per [windowMs].
 */
class InterruptGuard(private val windowMs: Long = 2000) {
    private var lastIdleSent = Long.MIN_VALUE / 2

    fun decide(k: KeyChord, hasSelection: Boolean, state: ShellState, nowMs: Long, inAppInput: Boolean = false): KeyAction {
        val a = KeyPolicy.decide(k, hasSelection, inAppInput)
        if (a != KeyAction.Interrupt || state.running) return a
        if (state.lineHasText) return KeyAction.Block
        if (nowMs - lastIdleSent < windowMs) return KeyAction.Block
        lastIdleSent = nowMs
        return KeyAction.Interrupt
    }
}
