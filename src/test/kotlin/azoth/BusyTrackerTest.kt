package azoth

import azoth.app.BusyTracker
import azoth.core.Palettes
import azoth.term.TabTerminal
import azoth.term.TerminalStart
import kotlin.test.Test
import kotlin.test.assertEquals

class BusyTrackerTest {
    private fun terminal() = FakeTerminal(TerminalStart(Palettes.azoth.colors, "home", null, {}, {}, {}))

    @Test fun listsTheTabsWhoseTerminalIsBusy() {
        val a = terminal()
        val terminals = mapOf<Int, TabTerminal>(1 to a, 2 to terminal())
        val busy = BusyTracker(terminals)
        a.busy = true
        busy.refresh()
        assertEquals(setOf(1), busy.ids)
        a.busy = false
        busy.refresh()
        assertEquals(emptySet(), busy.ids)
        busy.stop()
    }
}
