package azoth.core

import java.awt.event.KeyEvent

/** What Azoth does with a key press before the terminal sees it. There is deliberately no exit action. */
enum class KeyAction { Copy, Paste, Interrupt, Block, PassThrough, NewTab, NextTab, PrevTab }

/** A key press reduced to what the policy needs. [code] is a `java.awt.event.KeyEvent.VK_*` value. */
data class KeyChord(val code: Int, val ctrl: Boolean = false, val shift: Boolean = false, val alt: Boolean = false)

object KeyPolicy {
    private val blocked = setOf(KeyEvent.VK_D, KeyEvent.VK_W, KeyEvent.VK_Q)
    /** Typed control characters (Ctrl+C, D, Q, T, V, W) that must not reach the shell by the typed path. */
    private val typedSwallowed = setOf('\u0003', '\u0004', '\u0011', '\u0014', '\u0016', '\u0017')

    fun decide(k: KeyChord, hasSelection: Boolean): KeyAction {
        if (!k.ctrl || k.alt) return KeyAction.PassThrough // Ctrl+Alt is AltGr on many layouts
        return when (k.code) {
            KeyEvent.VK_C -> when {
                hasSelection -> KeyAction.Copy
                k.shift -> KeyAction.Block
                else -> KeyAction.Interrupt
            }
            KeyEvent.VK_V -> KeyAction.Paste
            KeyEvent.VK_T -> KeyAction.NewTab
            KeyEvent.VK_TAB -> if (k.shift) KeyAction.PrevTab else KeyAction.NextTab
            in blocked -> KeyAction.Block
            else -> KeyAction.PassThrough
        }
    }

    fun swallowTyped(ch: Char) = ch in typedSwallowed
}
