package azoth

import azoth.app.PickerState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class PickerStateTest {
    private val changes = mutableListOf<String>()
    private fun picker(initial: String, alpha: Boolean = false) = PickerState(initial, alpha) { changes += it }

    @Test fun invalidStartTextStartsFromBlack() = assertEquals("#000000", picker("oops").hex)

    @Test fun halfTypedTextIsKeptButNotApplied() {
        val p = picker("#000000")
        p.type("#12")
        assertEquals("#12", p.hex)
        assertFalse(p.hexOk)
        assertEquals(emptyList(), changes)
        p.type("#123456")
        assertEquals(listOf("#123456"), changes)
    }

    @Test fun tooLongTextIsRefused() {
        val p = picker("#123456")
        p.type("#12345678")
        assertEquals("#123456", p.hex)
    }

    @Test fun pickingWritesTheHexText() {
        val p = picker("#FF0000", alpha = true)
        p.set(p.pick.withAlpha(128))
        assertEquals("#FF000080", p.hex)
        assertEquals(listOf("#FF000080"), changes)
    }
}
