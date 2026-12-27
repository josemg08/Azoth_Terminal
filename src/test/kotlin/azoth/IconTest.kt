package azoth

import azoth.core.IconGeometry
import azoth.core.IconName
import azoth.core.IconRules
import azoth.core.SvgCheck
import azoth.storage.IconStore
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IconTest {
    private val ok = """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 10 10"><circle cx="5" cy="5" r="4"/></svg>""".toByteArray()

    @Test fun fileRules() {
        assertNull(IconRules.checkFile("logo.svg", 1000))
        assertNull(IconRules.checkFile("LOGO.SVG", 512 * 1024))
        assertNotNull(IconRules.checkFile("logo.png", 1000))
        assertNotNull(IconRules.checkFile("logo", 1000))
        assertNotNull(IconRules.checkFile("logo.svg", 512 * 1024 + 1))
        assertNotNull(IconRules.checkFile("logo.svg", 0))
    }

    @Test fun contentRules() {
        assertNull(SvgCheck.check(ok))
        assertNull(SvgCheck.check("""<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink"><defs><path id="p" d="M0 0"/></defs><use xlink:href="#p"/></svg>""".toByteArray()))
        assertNotNull(SvgCheck.check("not xml".toByteArray()))
        assertNotNull(SvgCheck.check("<html/>".toByteArray()))
        assertNotNull(SvgCheck.check("""<svg xmlns="http://www.w3.org/2000/svg"><script>alert(1)</script></svg>""".toByteArray()))
        assertNotNull(SvgCheck.check("""<svg xmlns="http://www.w3.org/2000/svg"><image href="https://x.test/a.png"/></svg>""".toByteArray()))
        assertNotNull(SvgCheck.check("""<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink"><image xlink:href="file:///C:/a.png"/></svg>""".toByteArray()))
        assertNotNull(SvgCheck.check("""<svg xmlns="http://www.w3.org/2000/svg"><rect style="fill:url(http://x.test/a)"/></svg>""".toByteArray()))
        assertNotNull(SvgCheck.check("""<svg xmlns="http://www.w3.org/2000/svg"><style>@import url(x.css);</style></svg>""".toByteArray()))
    }

    @Test fun doctypeIsAllowedButNeverFetched() {
        val svg = """<?xml version="1.0"?><!DOCTYPE svg PUBLIC "-//W3C//DTD SVG 1.1//EN" "http://www.w3.org/Graphics/SVG/1.1/DTD/svg11.dtd"><svg xmlns="http://www.w3.org/2000/svg"><rect width="1" height="1"/></svg>"""
        assertNull(SvgCheck.check(svg.toByteArray()))
    }

    @Test fun squareIsSixtyPercentOfSmallerSide() {
        assertEquals(300, IconGeometry.squareSize(1000, 500))
        assertEquals(300, IconGeometry.squareSize(500, 1000))
        assertEquals(60, IconGeometry.squareSize(100, 100))
        assertEquals(0, IconGeometry.squareSize(0, 500))
        assertEquals(0, IconGeometry.squareSize(-5, 500))
    }

    @Test fun rectIsCentered() {
        val r = IconGeometry.centered(1000, 500)
        assertEquals(300, r.size)
        assertEquals(350, r.x)
        assertEquals(100, r.y)
        val t = IconGeometry.centered(500, 1000)
        assertEquals(100, t.x); assertEquals(350, t.y)
    }

    @Test fun fitKeepsAspectInsideSquare() {
        assertEquals(IconGeometry.Fit(100f, 50f, 0f, 25f), IconGeometry.fit(200f, 100f, 100))
        assertEquals(IconGeometry.Fit(50f, 100f, 25f, 0f), IconGeometry.fit(100f, 200f, 100))
        assertEquals(IconGeometry.Fit(100f, 100f, 0f, 0f), IconGeometry.fit(256f, 256f, 100))
        assertEquals(IconGeometry.Fit(100f, 100f, 0f, 0f), IconGeometry.fit(0f, 0f, 100))
    }

    @Test fun storeCopiesByHashDedupesAndCleans() {
        val dir = Files.createTempDirectory("azoth-icons")
        try {
            val s = IconStore(dir.resolve("icons"))
            val n1 = s.add(ok)
            val n2 = s.add(ok.copyOf())
            assertEquals(n1, n2)
            assertTrue(IconName.isSafe(n1))
            assertEquals(1, Files.list(dir.resolve("icons")).use { it.count() })
            assertTrue(Files.isRegularFile(s.path(n1)!!))
            val other = s.add("""<svg xmlns="http://www.w3.org/2000/svg"/>""".toByteArray())
            assertTrue(n1 != other)
            Files.writeString(dir.resolve("icons").resolve("notes.txt"), "keep me")
            assertEquals(1, s.cleanup(setOf(n1)))
            assertNotNull(s.path(n1)); assertNull(s.path(other))
            assertTrue(Files.exists(dir.resolve("icons").resolve("notes.txt")))
            assertNull(s.path("../x.svg"))
        } finally { dir.toFile().deleteRecursively() }
    }
}
