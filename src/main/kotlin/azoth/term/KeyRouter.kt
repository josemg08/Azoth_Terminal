package azoth.term

import azoth.core.InterruptGuard
import azoth.core.Key
import azoth.core.KeyAction
import azoth.core.KeyPolicy
import azoth.core.ShellState
import java.awt.event.KeyAdapter
import java.awt.event.KeyEvent

/** Key listener: asks [KeyPolicy] / [InterruptGuard] what to do with each key and does it (copy, paste, Ctrl+C, tab keys). */
class KeyRouter(
    private val panel: AzothPanel,
    private val selection: SelectionOps,
    private val shellEnded: () -> Boolean,
    private val shellState: () -> ShellState,
    private val interrupt: () -> Unit,
    private val onTabKey: (KeyAction) -> Unit,
    private val onRestart: () -> Unit,
    private val inAppInput: () -> Boolean = { false },
    private val send: (String) -> Unit = {},
) : KeyAdapter() {
    private val guard = InterruptGuard()
    private val tabKeys = setOf(KeyAction.NewTab, KeyAction.NextTab, KeyAction.PrevTab)

    override fun keyPressed(e: KeyEvent) {
        val chord = e.toChord()
        KeyPolicy.decide(chord, false).takeIf { it in tabKeys }?.let { onTabKey(it); e.consume(); return }
        if (shellEnded()) {
            if (e.keyCode == KeyEvent.VK_ENTER) onRestart()
            e.consume(); return
        }
        if (e.isControlDown) selection.clamp()
        val inApp = chord.key == Key.Enter && chord.shift && inAppInput()
        when (guard.decide(chord, panel.selection != null, shellState(), System.currentTimeMillis(), inApp)) {
            KeyAction.NewlineInPrompt -> send(KeyPolicy.PROMPT_NEWLINE) // JediTerm sends nothing for the typed '\n' that follows
            KeyAction.Copy -> selection.copyAndClear()
            KeyAction.Paste -> panel.paste()
            KeyAction.Interrupt -> interrupt()
            KeyAction.Block -> {}
            KeyAction.PassThrough, KeyAction.NewTab, KeyAction.NextTab, KeyAction.PrevTab -> return
        }
        e.consume()
    }

    override fun keyTyped(e: KeyEvent) {
        if (shellEnded() || KeyPolicy.swallowTyped(e.keyChar) || (e.isControlDown && e.keyChar == '\t')) e.consume()
    }
}
