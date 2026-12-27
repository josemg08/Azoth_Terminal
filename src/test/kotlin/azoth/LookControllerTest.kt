package azoth

import azoth.core.Palettes
import azoth.core.TabLook
import kotlin.test.Test
import kotlin.test.assertEquals

class LookControllerTest {
    private val f = AppFixture()
    private val look = f.app.look
    private val id = f.app.list.activeId

    @Test fun aPaletteIsAppliedAndSavedByName() {
        look.setPalette(id, Palettes.nord)
        assertEquals(Palettes.nord.colors, f.terminal().colors)
        assertEquals("Nord", look.colorsOf(id).paletteName)
    }

    @Test fun editedColoursRememberThePaletteTheyCameFrom() {
        look.setPalette(id, Palettes.nord)
        look.setColors(id, Palettes.nord.colors.copy(background = "#010203"))
        assertEquals(null, look.colorsOf(id).paletteName)
        assertEquals("Nord", look.colorsOf(id).basedOn)
    }

    @Test fun previewShowsWithoutSaving() {
        val before = look.colorsOf(id)
        look.preview(id, Palettes.dracula.colors, TabLook(tabBackground = "#112233"))
        assertEquals(Palettes.dracula.colors, f.terminal().colors)
        assertEquals("#112233", look.looks.getValue(id).tabBackground)
        assertEquals(before, look.colorsOf(id))
    }

    @Test fun invalidColoursAreIgnored() {
        val before = look.colorsOf(id)
        look.setColors(id, before.colors.copy(cursor = "nope"))
        assertEquals(before, look.colorsOf(id))
    }
}
