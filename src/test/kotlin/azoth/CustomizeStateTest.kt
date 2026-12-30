package azoth

import azoth.app.CustomizeState
import azoth.core.Palettes
import azoth.core.TabLook
import azoth.core.TermColors
import azoth.icons.IconRaster
import azoth.storage.IconStore
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CustomizeStateTest {
    private val dir = Files.createTempDirectory("azoth-customize")
    private val previews = mutableListOf<Pair<TermColors, TabLook>>()
    private val state = CustomizeState(
        Palettes.azoth.colors, TabLook(), Palettes.dracula, IconStore(dir.resolve("icons")), IconRaster::parses,
    ) { c, l -> previews += c to l }
    private val svg = """<svg xmlns="http://www.w3.org/2000/svg" width="8" height="8"><rect width="8" height="8"/></svg>"""

    @Test fun onlyAValidColourReachesThePreview() {
        state.editColor(0, "#12")
        assertEquals("#12", state.texts[0])
        assertFalse(state.isValid)
        assertTrue(previews.isEmpty())
        state.editColor(0, "#123456")
        assertTrue(state.isValid)
        assertEquals("#123456", previews.last().first.background)
    }

    @Test fun tabAndIconColoursAreCheckedTheSameWay() {
        state.editTabBackground("x")
        state.editTabText("#AABBCC")
        state.editIconColor("#11223344")
        assertEquals("x", state.tabBackground)
        assertEquals(TabLook().tabBackground, state.look.tabBackground)
        assertEquals("#AABBCC", state.look.tabText)
        assertEquals("#11223344", state.look.iconColor)
        assertFalse(state.isValid)
    }

    @Test fun aGoodFileBecomesTheIconAndRemoveDropsIt() {
        state.chooseIcon(Files.writeString(dir.resolve("logo.svg"), svg))
        assertNotNull(state.look.icon)
        assertEquals("logo.svg", state.iconNote?.text)
        state.removeIcon()
        assertNull(state.look.icon)
        assertNull(state.iconNote)
    }

    @Test fun aRefusedFileOnlyLeavesAMessage() {
        state.chooseIcon(Files.writeString(dir.resolve("logo.txt"), svg))
        assertNull(state.look.icon)
        assertTrue(state.iconNote!!.isError)
        assertTrue(previews.isEmpty())
    }

    @Test fun resetGoesToThePaletteAndKeepsTheIcon() {
        state.chooseBundledIcon("mine", svg.toByteArray())
        state.editTabText("#AABBCC")
        state.reset()
        assertEquals(Palettes.dracula.colors, state.colors)
        assertEquals(Palettes.dracula.colors.background, state.texts[0])
        assertEquals(TabLook().tabText, state.tabText)
        assertNotNull(state.look.icon)
    }

    @Test fun revertShowsWhatTheTabHad() {
        state.editColor(0, "#123456")
        state.revert()
        assertEquals(Palettes.azoth.colors to TabLook(), previews.last())
    }
}
