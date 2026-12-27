package azoth

import azoth.app.TabsController
import azoth.core.Platform
import azoth.term.TerminalTab
import azoth.core.TabLook
import azoth.platform.WindowsPlatform
import azoth.storage.HistoryStore
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Real PowerShell sessions through TabsController; app files live in a temp folder. */
class DuplicateTabRealTest {
    private fun cwdOf(c: TabsController, id: Int) = File(c.terminals.getValue(id).cwd).canonicalFile

    private fun waitFor(what: String, ms: Long = 60_000, ok: () -> Boolean) {
        val end = System.currentTimeMillis() + ms
        while (System.currentTimeMillis() < end && !ok()) Thread.sleep(100)
        assertTrue(ok(), "timeout: $what")
    }

    /** Type a cd into the tab's shell and wait until the tracked folder is [dir]. */
    private fun cd(c: TabsController, id: Int, dir: File) {
        (c.terminals.getValue(id) as TerminalTab).widget.ttyConnector!!.write("cd '${dir.path}'\r")
        waitFor("cwd of tab $id = $dir") { cwdOf(c, id) == dir.canonicalFile }
    }

    @Test fun duplicateRealShells() {
        val app = Files.createTempDirectory("azoth-dup-app").toFile()
        val root = Files.createTempDirectory("azd").toFile()
        val demo = File(root, "demo").apply { mkdirs() }
        val demo2 = File(demo, "second").apply { mkdirs() }
        val gone = File(demo, "gone").apply { mkdirs() }
        val platform = object : Platform by WindowsPlatform { override fun appDir() = app.toPath() }
        val c = TabsController(platform)
        try {
            val a = c.list.activeId
            c.newTab(); val b = c.list.activeId            // tabs: a, b (b active)
            cd(c, a, demo)
            // 1. duplicate a NON-active tab (a): lands right after a, active, same folder, fresh shell
            c.duplicate(a)
            val d1 = c.list.activeId
            assertEquals(listOf(a, d1, b), c.list.tabs.map { it.id })
            waitFor("duplicate starts in demo") { cwdOf(c, d1) == demo.canonicalFile }
            assertEquals(demo.name, c.list.active.title)
            // fresh session: the other shell's cd does not move the duplicate
            cd(c, a, demo2)
            assertEquals(demo.canonicalFile, cwdOf(c, d1))
            // 2. the look is NOT copied: custom colours/icon on the source, default on the duplicate
            val src = c.look.colorsOf(a)
            c.look.setColors(a, src.colors.copy(background = "#102030"), look = TabLook(iconColor = "#ff0000"))
            c.duplicate(a)
            val d2 = c.list.activeId
            val fresh = c.look.colorsOf(d2)
            val normal = c.look.colorsOf(b)
            assertEquals(normal.colors, fresh.colors)
            assertEquals(normal.paletteName, fresh.paletteName)
            assertEquals(TabLook(), fresh.look)
            c.sync()
            val saved = HistoryStore(app.toPath().resolve("history.json")).load()
            assertEquals(c.list.tabs.size, saved.order.size)
            assertEquals(c.list.tabs.size, saved.order.toSet().size)
            val entry = saved.get(saved.active!!)!!
            assertEquals(normal.colors, entry.colors)
            assertEquals(TabLook(), entry.look)
            // 3. pinned source: duplicate unpinned, first unpinned
            c.pin(a)
            c.duplicate(a)
            val d3 = c.list.activeId
            val tabs = c.list.tabs
            assertEquals(false, tabs.first { it.id == d3 }.pinned)
            assertEquals(a, tabs[0].id); assertEquals(d3, tabs[1].id)
            // 4. deleted folder: falls back (start folder = home here), no crash
            cd(c, b, gone)
            assertTrue(gone.deleteRecursively(), "could not delete the demo folder")
            c.duplicate(b)
            val d4 = c.list.activeId
            val expected = File(WindowsPlatform.homeDir()).canonicalFile
            waitFor("fallback to home") { cwdOf(c, d4) == expected }
            assertEquals(b, c.list.tabs[c.list.tabs.indexOfFirst { it.id == d4 } - 1].id)
        } finally {
            c.closeAll()
            app.deleteRecursively(); root.deleteRecursively()
        }
    }
}
