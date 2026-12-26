package azoth

import azoth.core.*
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
