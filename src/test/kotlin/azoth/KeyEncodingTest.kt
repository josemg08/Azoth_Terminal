package azoth

import com.jediterm.terminal.TerminalKeyEncoder
import java.awt.event.InputEvent
import java.awt.event.KeyEvent
import kotlin.test.Test
import kotlin.test.assertEquals

/** JediTerm must pass Home/End and Ctrl+arrows to the shell (Fn+Left/Right arrive as Home/End from the OS). */
class KeyEncodingTest {
    private fun code(key: Int, mods: Int = 0) = String(TerminalKeyEncoder().getCode(key, mods), Charsets.ISO_8859_1)

    @Test fun home() = assertEquals("\u001B[H", code(KeyEvent.VK_HOME))
    @Test fun end() = assertEquals("\u001B[F", code(KeyEvent.VK_END))
    @Test fun ctrlLeft() = assertEquals("\u001B[1;5D", code(KeyEvent.VK_LEFT, InputEvent.CTRL_DOWN_MASK))
    @Test fun ctrlRight() = assertEquals("\u001B[1;5C", code(KeyEvent.VK_RIGHT, InputEvent.CTRL_DOWN_MASK))
}
