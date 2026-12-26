package azoth

import azoth.colors.Palettes
import azoth.core.HistoryEntry
import azoth.core.HistoryLog
import azoth.core.Reopen
import azoth.core.RestorePlan
import azoth.core.StartDir
import azoth.core.TabList
import azoth.core.TimeAgo
import azoth.history.HistoryStore
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HistoryTest {
    private fun e(id: String, at: Long, open: Boolean = false, cwd: String = "C:\\p\\$id", pinned: Boolean = false) =
        HistoryEntry(id, id, cwd, Palettes.azoth.colors, "Azoth", null, pinned, at, open)

    @Test fun roundTripKeepsEverything() {
        val file = Files.createTempFile("azoth-history", ".json")
        try {
            val dracula = Palettes.all.first { it.name != "Azoth" }
            val log = HistoryLog(
                listOf(e("a", 5, open = true, pinned = true), e("b", 9).copy(colors = dracula.colors, paletteName = dracula.name)),
                order = listOf("a"), active = "a",
            )
            val store = HistoryStore(file)
            assertTrue(store.save(log))
            assertEquals(log, store.load())
        } finally { Files.deleteIfExists(file) }
    }

    @Test fun missingOrBrokenFileIsEmpty() {
        val file = Files.createTempFile("azoth-history", ".json")
        try {
            Files.writeString(file, "{ not json")
            assertEquals(HistoryLog(), HistoryStore(file).load())
            Files.delete(file)
            assertEquals(HistoryLog(), HistoryStore(file).load())
        } finally { Files.deleteIfExists(file) }
    }

    @Test fun saveFailureIsReportedNotThrown() {
        val notAFolder = Files.createTempFile("azoth-hist", ".txt")
        try { assertFalse(HistoryStore(notAFolder.resolve("history.json")).save(HistoryLog())) } finally { Files.deleteIfExists(notAFolder) }
    }

    @Test fun upsertUpdatesInPlace() {
        val log = HistoryLog().upsert(e("a", 1)).upsert(e("b", 2)).upsert(e("a", 3).copy(cwd = "D:\\x"))
        assertEquals(2, log.entries.size)
        assertEquals("D:\\x", log.get("a")?.cwd)
    }

    @Test fun listIsNewestFirstAndHidesOpen() {
        val log = HistoryLog(listOf(e("old", 1), e("new", 9), e("mid", 5), e("live", 99, open = true)))
        assertEquals(listOf("new", "mid", "old"), log.closedNewestFirst().map { it.id })
    }

    @Test fun capDropsOldestClosedButNeverOpen() {
        val entries = (1..5).map { e("e$it", it.toLong()) } + e("open-old", 0, open = true)
        val log = HistoryLog(entries).capped(3)
        assertEquals(3, log.entries.size)
        assertTrue(log.entries.any { it.id == "open-old" })
        assertEquals(setOf("e5", "e4", "open-old"), log.entries.map { it.id }.toSet())
    }

    @Test fun upsertAppliesDefaultCapOf200() {
        var log = HistoryLog()
        for (i in 1..210) log = log.upsert(e("e$i", i.toLong()))
        assertEquals(200, log.entries.size)
        assertNull(log.get("e1"))
        assertEquals("e210", log.closedNewestFirst().first().id)
    }

    @Test fun clearKeepsOpenOnes() {
        val log = HistoryLog(listOf(e("a", 1), e("b", 2, open = true))).clearClosed()
        assertEquals(listOf("b"), log.entries.map { it.id })
    }

    @Test fun sessionMarksOpenAndClosed() {
        val log = HistoryLog(listOf(e("a", 1, open = true), e("b", 2), e("c", 3)))
            .withSession(listOf("c", "b"), "b")
        assertEquals(listOf(false, true, true), log.entries.map { it.open })
        assertEquals(listOf("c", "b"), log.order)
        assertEquals("b", log.active)
    }

    @Test fun existingFolderIsReused() =
        assertEquals(StartDir.Same("C:\\work"), Reopen.pickDirectory("C:\\work", { it == "C:\\work" }, "C:\\Users\\me"))

    @Test fun missingFolderOffersHome() {
        assertEquals(StartDir.Missing("C:\\gone", "C:\\Users\\me"), Reopen.pickDirectory("C:\\gone", { false }, "C:\\Users\\me"))
        assertEquals(StartDir.Missing("", "H"), Reopen.pickDirectory("", { true }, "H"))
    }

    @Test fun restorePlanKeepsOrderPinnedFirstAndHomeForMissing() {
        val log = HistoryLog(
            listOf(e("a", 1, open = true), e("b", 2, open = true, pinned = true), e("c", 3, open = true, cwd = "C:\\gone"), e("d", 4)),
            order = listOf("a", "c", "b", "d", "zzz"), active = "c",
        )
        val plan = RestorePlan.of(log, { it != "C:\\gone" }, "HOME")!!
        assertEquals(listOf("b", "a", "c"), plan.tabs.map { it.entry.id })
        assertEquals(listOf("C:\\p\\b", "C:\\p\\a", "HOME"), plan.tabs.map { it.dir })
        assertEquals(2, plan.activeIndex)
    }

    @Test fun restorePlanWithNothingOpenIsNull() {
        assertNull(RestorePlan.of(HistoryLog(), { true }, "H"))
        assertNull(RestorePlan.of(HistoryLog(listOf(e("a", 1))), { true }, "H"))
    }

    @Test fun restoredTabListHasPinnedFirstAndActive() {
        val l = TabList.restore(listOf("p" to true, "a" to false, "b" to false), 2)
        assertEquals(listOf("p", "a", "b"), l.tabs.map { it.title })
        assertEquals("b", l.active.title)
        assertEquals(3, l.add("n").activeId)
    }

    @Test fun timeAgoText() {
        val now = 10_000_000_000L
        assertEquals("just now", TimeAgo.format(now, now - 5_000))
        assertEquals("5 min ago", TimeAgo.format(now, now - 5 * 60_000))
        assertEquals("3 h ago", TimeAgo.format(now, now - 3 * 3_600_000))
        assertEquals("yesterday", TimeAgo.format(now, now - 30 * 3_600_000))
        assertEquals("4 days ago", TimeAgo.format(now, now - 4 * 86_400_000))
    }
}
