package azoth.core

/** What Azoth does with a key press before the terminal sees it. There is deliberately no exit action. */
enum class KeyAction { Copy, Paste, Interrupt, Block, PassThrough, NewTab, NextTab, PrevTab, NewlineInPrompt }

/** The keys the policy cares about; every other key is [Other]. The UI maps its own key codes to these. */
enum class Key { C, V, D, W, Q, T, Tab, Enter, Other }

/** A key press reduced to what the policy needs. */
data class KeyChord(val key: Key, val ctrl: Boolean = false, val shift: Boolean = false, val alt: Boolean = false)

object KeyPolicy {
    private val blocked = setOf(Key.D, Key.W, Key.Q)
    /** Typed control characters (Ctrl+C, D, Q, T, V, W) that must not reach the shell by the typed path. */
    private val typedSwallowed = setOf('\u0003', '\u0004', '\u0011', '\u0014', '\u0016', '\u0017')

    /** What Claude Code's prompt takes as "new line, do not send": Ctrl+J (LF). Plain Enter stays CR (send). */
    const val PROMPT_NEWLINE = "\n"

    /**
     * [inAppInput]: the cursor is in a full-screen app's own input box (Claude Code). Only there Shift+Enter becomes
     * [KeyAction.NewlineInPrompt]; a shell (PSReadLine) keeps the key it already handles.
     */
    fun decide(k: KeyChord, hasSelection: Boolean, inAppInput: Boolean = false): KeyAction {
        if (k.key == Key.Enter && k.shift && !k.ctrl && !k.alt && inAppInput) return KeyAction.NewlineInPrompt
        if (!k.ctrl || k.alt) return KeyAction.PassThrough // Ctrl+Alt is AltGr on many layouts
        return when (k.key) {
            Key.C -> when {
                hasSelection -> KeyAction.Copy
                k.shift -> KeyAction.Block
                else -> KeyAction.Interrupt
            }
            Key.V -> KeyAction.Paste
            Key.T -> KeyAction.NewTab
            Key.Tab -> if (k.shift) KeyAction.PrevTab else KeyAction.NextTab
            in blocked -> KeyAction.Block
            else -> KeyAction.PassThrough
        }
    }

    fun swallowTyped(ch: Char) = ch in typedSwallowed
}
