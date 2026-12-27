package azoth

import azoth.core.Reopen
import azoth.core.TabList
import azoth.core.TabTitle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class TabListTest {
    private fun three() = TabList.first("a").add("b").add("c") // ids 0,1,2; c active
    private fun TabList.titles() = tabs.map { it.title }

    @Test fun addAppendsAndActivates() {
        val t = three()
        assertEquals(listOf("a", "b", "c"), t.titles())
        assertEquals(2, t.activeId)
        assertEquals(listOf(0, 1, 2), t.tabs.map { it.id })
    }
    @Test fun idsAreNotReusedAfterClose() {
        val t = three().close(2, "n").add("d")
        assertEquals(listOf(0, 1, 3), t.tabs.map { it.id })
    }
    @Test fun closeInactiveKeepsActive() {
        val t = three().close(0, "n")
        assertEquals(listOf("b", "c"), t.titles())
        assertEquals(2, t.activeId)
    }
    @Test fun closeActiveMiddleMovesToRightNeighbour() {
        val t = three().select(1).close(1, "n")
        assertEquals(2, t.activeId)
    }
    @Test fun closeActiveLastMovesToLeftNeighbour() {
        val t = three().close(2, "n")
        assertEquals(1, t.activeId)
    }
    @Test fun closeLastOpensFreshTab() {
        val t = TabList.first("a").close(0, "fresh")
        assertEquals(listOf("fresh"), t.titles())
        assertEquals(1, t.activeId)
        assertFalse(t.tabs[0].pinned)
    }
    @Test fun closeLastPinnedTabAlsoOpensFreshUnpinnedTab() {
        val t = TabList.first("a").pin(0).close(0, "fresh")
        assertEquals(listOf("fresh"), t.titles())
        assertFalse(t.tabs[0].pinned)
    }
    @Test fun closeUnknownIdChangesNothing() {
        val t = three()
        assertSame(t, t.close(99, "n"))
    }
    @Test fun pinMovesToFrontOfPinnedGroup() {
        val t = three().pin(2)
        assertEquals(listOf("c", "a", "b"), t.titles())
        assertTrue(t.tabs[0].pinned)
        assertEquals(2, t.activeId)
    }
    @Test fun secondPinGoesAfterFirstPinned() {
        val t = three().pin(2).pin(1)
        assertEquals(listOf("c", "b", "a"), t.titles())
        assertEquals(listOf(true, true, false), t.tabs.map { it.pinned })
    }
    @Test fun pinTwiceIsNoOp() {
        val t = three().pin(1)
        assertSame(t, t.pin(1))
    }
    @Test fun unpinMovesAfterPinnedGroup() {
        val t = three().pin(0).pin(1).pin(2).unpin(0) // pinned: 0,1,2 -> unpin 0
        assertEquals(listOf("b", "c", "a"), t.titles())
        assertEquals(listOf(true, true, false), t.tabs.map { it.pinned })
    }
    @Test fun unpinGoesBeforeExistingUnpinnedTabs() {
        val t = three().add("d").pin(1).unpin(1) // b pinned then unpinned, others a c d
        assertEquals(listOf("b", "a", "c", "d"), t.titles())
    }
    @Test fun unpinUnpinnedIsNoOp() {
        val t = three()
        assertSame(t, t.unpin(1))
    }
    @Test fun pinnedCloseNeedsConfirmUnpinnedDoesNot() {
        val t = three().pin(1)
        assertTrue(t.needsConfirm(1))
        assertFalse(t.needsConfirm(0))
        assertFalse(t.needsConfirm(99))
    }
    @Test fun nextAndPreviousWrap() {
        val t = three()
        assertEquals(0, t.next().activeId)
        assertEquals(1, t.previous().activeId)
        assertEquals(2, t.select(0).previous().activeId)
    }
    @Test fun singleTabNextStaysPut() {
        val t = TabList.first("a")
        assertEquals(0, t.next().activeId)
    }
    @Test fun selectUnknownIgnored() {
        val t = three()
        assertSame(t, t.select(42))
    }
    @Test fun renameChangesOnlyTitle() {
        val t = three().rename(1, "x")
        assertEquals(listOf("a", "x", "c"), t.titles())
    }

    @Test fun titleFallsBackToShell() {
        assertEquals("pwsh", TabTitle.from(null, "pwsh"))
        assertEquals("pwsh", TabTitle.from("  ", "pwsh"))
        assertEquals("pwsh", TabTitle.from("C:\\Program Files\\PowerShell\\7\\pwsh.exe", "pwsh"))
        assertEquals("pwsh", TabTitle.from("C:\\", "pwsh"))
    }
    @Test fun titleUsesSimpleFolderName() {
        assertEquals("Azoth", TabTitle.from("C:\\Users\\User\\Code\\Azoth", "pwsh"))
        assertEquals("proj", TabTitle.from("/home/x/proj/", "bash"))
        assertEquals("build", TabTitle.from("build", "pwsh"))
    }
    @Test fun titleTooLongFallsBack() {
        assertEquals("pwsh", TabTitle.from("C:\\a\\" + "x".repeat(30), "pwsh"))
    }
    @Test fun shellNameFromCommand() {
        assertEquals("pwsh", TabTitle.shellName(listOf("pwsh.exe", "-NoLogo")))
    }
}

class TabDuplicateTest {
    private fun three() = TabList.first("a").add("b").add("c").select(0)   // ids 0,1,2; a active
    private fun TabList.ids() = tabs.map { it.id }

    @Test fun insertedRightAfterSourceAndActive() {
        val t = three().duplicate(1, "x")
        assertEquals(listOf(0, 1, 3, 2), t.ids())
        assertEquals(3, t.activeId)
        assertEquals("x", t.active.title)
    }
    @Test fun sourceNeedNotBeActive() { assertEquals(0, three().activeId); assertEquals(listOf(0, 3, 1, 2), three().duplicate(0, "x").ids()) }
    @Test fun lastTabGetsDuplicateAtEnd() = assertEquals(listOf(0, 1, 2, 3), three().duplicate(2, "x").ids())
    @Test fun duplicateIsNotPinned() = assertEquals(false, three().pin(1).duplicate(1, "x").active.pinned)
    @Test fun pinnedSourceDuplicateIsFirstUnpinned() {
        val t = three().pin(0).pin(1).duplicate(0, "x")   // pinned: 0,1 ; unpinned: 2
        assertEquals(listOf(0, 1, 3, 2), t.ids())
        assertEquals(listOf(true, true, false, false), t.tabs.map { it.pinned })
    }
    @Test fun lastPinnedSource() = assertEquals(listOf(0, 1, 3, 2), three().pin(0).pin(1).duplicate(1, "x").ids())
    @Test fun unknownSourceIgnored() { val t = three(); assertSame(t, t.duplicate(99, "x")) }
    @Test fun duplicateOfDuplicate() = assertEquals(listOf(0, 1, 3, 4, 2), three().duplicate(1, "x").duplicate(3, "y").ids())
    @Test fun newIdIsFresh() = assertEquals(4, three().duplicate(1, "x").add("y").activeId)
}

class StartDirectoryTest {
    private val ok = setOf("C:\\a", "C:\\start")
    private fun dir(cwd: String, start: String = "C:\\start") = Reopen.startDirectory(cwd, start, "C:\\home") { it in ok }
    @Test fun currentFolderWins() = assertEquals("C:\\a", dir("C:\\a"))
    @Test fun missingCwdFallsToStart() = assertEquals("C:\\start", dir("C:\\gone"))
    @Test fun unknownCwdFallsToStart() = assertEquals("C:\\start", dir(""))
    @Test fun nothingExistsFallsToHome() = assertEquals("C:\\home", dir("C:\\gone", "C:\\gone2"))
    @Test fun throwingCheckFallsToHome() = assertEquals("C:\\home", Reopen.startDirectory("x", "y", "C:\\home") { error("boom") })
}
