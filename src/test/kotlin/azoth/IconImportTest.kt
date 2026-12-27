package azoth

import azoth.core.SvgCheck
import azoth.icons.BundledIcons
import azoth.icons.IconRaster
import azoth.storage.IconImport
import azoth.storage.IconStore
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class IconImportTest {
    private val dir = Files.createTempDirectory("azoth-import")
    private val icons = IconStore(dir.resolve("icons"))
    private fun file(name: String, text: String) = dir.resolve(name).also { Files.writeString(it, text) }
    private val svg = """<svg xmlns="http://www.w3.org/2000/svg" width="8" height="8"><rect width="8" height="8"/></svg>"""

    @Test fun storesAGoodFile() {
        val r = IconImport.import(file("a.svg", svg), icons) { true }
        assertNull(r.error)
        assertNotNull(icons.path(r.name))
    }

    @Test fun rejectsWrongExtensionAndUndrawable() {
        assertEquals("Not an .svg file.", IconImport.import(file("a.txt", svg), icons) { true }.error)
        assertEquals("Not a valid SVG (nothing visible to draw).", IconImport.import(file("b.svg", svg), icons) { false }.error)
    }

    @Test fun reportsMissingFile() =
        assertEquals("Cannot read the file.", IconImport.import(dir.resolve("none.svg"), icons) { true }.error)
}

class BundledIconsTest {
    private val icons = IconStore(Files.createTempDirectory("azoth-bundled").resolve("icons"))

    @Test fun everyBundledIconIsValidAndDrawable() {
        assertEquals("Azoth symbol", BundledIcons.all.first().title)
        for (b in BundledIcons.all) {
            val bytes = assertNotNull(b.bytes(), b.title)
            assertNull(SvgCheck.check(bytes))
            assertEquals(true, IconRaster.parses(bytes))
            val r = IconImport.importBytes(bytes, icons, IconRaster::parses)
            assertNull(r.error)
            assertNotNull(icons.path(r.name))
        }
    }

    @Test fun importBytesRejectsScripts() =
        assertNotNull(IconImport.importBytes("<svg xmlns='http://www.w3.org/2000/svg'><script>x</script></svg>".toByteArray(), icons) { true }.error)
}
