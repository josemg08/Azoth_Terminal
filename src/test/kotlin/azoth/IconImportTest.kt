package azoth

import azoth.core.IconImport
import azoth.core.IconStore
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
