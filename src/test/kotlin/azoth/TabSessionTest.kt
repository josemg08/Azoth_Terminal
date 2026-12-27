package azoth

import azoth.core.KeyAction
import javax.swing.SwingUtilities
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TabSessionTest {
    private val f = AppFixture()
    private val app = f.app

    @Test fun startsOneTabInTheHomeFolder() {
        assertEquals(1, app.list.tabs.size)
        assertEquals("home", f.terminal().startDir)
    }

    @Test fun everyNewTabGetsItsOwnTerminalAndClosingEndsIt() {
        val first = f.terminal()
        app.newTab()
        assertEquals(2, f.terminals.made.size)
        app.close(app.list.tabs.first().id)
        assertTrue(first.closed)
        assertEquals(1, app.terminals.size)
    }

    @Test fun closingTheLastTabStartsAFreshOne() {
        val first = f.terminal()
        app.close(app.list.activeId)
        assertTrue(first.closed)
        assertFalse(f.terminal().closed)
    }

    @Test fun theTitleFollowsTheShellsFolder() {
        f.terminal().report("C:\\work\\demo")
        assertEquals("demo", app.list.active.title)
    }

    @Test fun tabKeysFromATerminalMoveBetweenTabs() {
        val first = app.list.activeId
        f.terminal().start.onTabKey(KeyAction.NewTab)
        val second = app.list.activeId
        f.terminal().start.onTabKey(KeyAction.NextTab)
        assertEquals(first, app.list.activeId)
        f.terminal().start.onTabKey(KeyAction.PrevTab)
        assertEquals(second, app.list.activeId)
    }

    @Test fun duplicateStartsInTheSourcesFolderElseHome() {
        val src = app.list.activeId
        f.terminal().report("D:\\demo")
        app.duplicate(src)
        assertEquals("D:\\demo", f.terminal().startDir)
        f.missing += listOf("D:\\demo")
        app.duplicate(src)
        assertEquals("home", f.terminal().startDir)
    }

    @Test fun aPinnedTabAsksBeforeClosing() {
        val id = app.list.activeId
        app.pin(id)
        app.requestClose(id)
        assertEquals(id, app.dialogs.confirmClose)
        assertFalse(f.terminal(id).closed)
        app.close(id)
        assertEquals(null, app.dialogs.confirmClose)
    }

    @Test fun busyTabsAreThoseWhoseTerminalSaysSo() {
        val t = f.terminal()
        t.busy = true
        SwingUtilities.invokeAndWait { t.start.onActivity() }
        SwingUtilities.invokeAndWait {}
        assertEquals(setOf(app.list.activeId), app.busy)
        t.busy = false
        SwingUtilities.invokeAndWait { t.start.onActivity() }
        SwingUtilities.invokeAndWait {}
        assertEquals(emptySet(), app.busy)
        app.closeAll()
    }
}
