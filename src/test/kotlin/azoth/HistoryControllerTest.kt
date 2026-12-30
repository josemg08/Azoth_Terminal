package azoth

import azoth.core.Palettes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HistoryControllerTest {
    private val f = AppFixture()

    /** Opens a second tab in [dir] with the Nord colours, closes it and returns its history entry. */
    private fun closedTab(dir: String): azoth.core.HistoryEntry {
        f.app.newTab()
        val id = f.app.list.activeId
        f.terminal().report(dir)
        f.app.look.setPalette(id, Palettes.dracula)
        f.time += 5_000
        f.app.close(id)
        f.app.sync()
        return f.app.history.previous.first()
    }

    @Test fun aClosedTabKeepsItsFolderColoursAndTime() {
        val e = closedTab("D:\\demo")
        assertEquals("D:\\demo", e.cwd)
        assertEquals("demo", e.title)
        assertEquals(Palettes.dracula.colors, e.colors)
        assertEquals(f.time, e.lastUsed)
        assertEquals(e.id, f.history.load().closedNewestFirst().first().id)
    }

    @Test fun reopenAsksFirstThenStartsInTheSameFolder() {
        val e = closedTab("D:\\demo")
        f.app.history.requestReopen(e)
        assertEquals(e, f.app.dialogs.reopenAsk)
        f.app.history.confirmReopen()
        assertEquals("D:\\demo", f.terminal().startDir)
        assertEquals(Palettes.dracula.colors, f.terminal().colors)
        f.app.sync()
        assertTrue(f.app.history.previous.none { it.id == e.id })
    }

    @Test fun aMissingFolderOffersHome() {
        val e = closedTab("D:\\gone")
        f.missing += "D:\\gone"
        f.app.history.requestReopen(e)
        f.app.history.confirmReopen()
        assertEquals(e, f.app.dialogs.missingFolder)
        f.app.history.openInHome()
        assertEquals("home", f.terminal().startDir)
        assertNull(f.app.dialogs.missingFolder)
    }

    @Test fun clearRemovesClosedTerminalsOnly() {
        closedTab("D:\\demo")
        f.app.history.confirmClear()
        assertTrue(f.app.history.previous.isEmpty())
        assertEquals(f.app.list.tabs.size, f.history.load().entries.size)
    }

    @Test fun openTabsComeBackAfterARestart() {
        f.terminal().report("D:\\demo")
        f.app.look.setPalette(f.app.list.activeId, Palettes.dracula)
        f.app.pin(f.app.list.activeId)
        val again = f.restart()
        assertEquals("D:\\demo", again.terminal().startDir)
        assertEquals(Palettes.dracula.colors, again.terminal().colors)
        assertTrue(again.app.list.active.pinned)
    }
}
