package azoth

import azoth.colors.*
import azoth.core.Hex
import azoth.core.TabColors
import azoth.core.TermColors
import com.jediterm.terminal.TerminalColor
import java.nio.file.Files
import kotlin.test.*

class ColorsTest {
    @Test fun hexParseAndValidate() {
        assertEquals(0x1F5C2E, Hex.parse("#1F5C2E"))
        assertEquals(0xabcdef, Hex.parse("#abcdef"))
        for (bad in listOf("", "#12345", "#1234567", "123456", "#GGGGGG", " #112233", "#11223 3", "#+12345"))
            assertNull(Hex.parse(bad), bad)
        assertEquals("#00000A", Hex.format(10))
    }

    @Test fun everyPaletteIsComplete() {
        assertEquals(10, Palettes.all.size)
        assertEquals(
            listOf("Azoth default", "Campbell", "One Half Dark", "Tango Dark", "Solarized Dark", "Gruvbox Dark", "Dracula", "Nord", "Monokai", "Vintage"),
            Palettes.all.map { it.name },
        )
        for (p in Palettes.all) {
            assertEquals(16, p.colors.ansi.size, p.name)
            assertTrue(p.colors.isValid, p.name)
            assertEquals(p.colors, p.colors.copy(ansi = p.colors.ansi.map { it.uppercase() }), "${p.name} uses upper-case hex")
        }
        assertEquals(Palettes.all.size, Palettes.all.map { it.name }.toSet().size)
    }

    @Test fun azothDefaultKeepsGreenAccentsAndMapsYellowToGreen() {
        val c = Palettes.azoth.colors
        assertEquals("#000000", c.background); assertEquals("#FFFFFF", c.foreground)
        assertEquals("#6EE86A", c.cursor); assertEquals("#1F5C2E", c.selection)
        assertEquals("#16C60C", c.ansi[3]); assertEquals("#6EE86A", c.ansi[11])
        assertEquals(Hex.format(AzothPalette.cursor.red shl 16 or (AzothPalette.cursor.green shl 8) or AzothPalette.cursor.blue), c.cursor)
    }

    @Test fun knownOfficialValues() {
        assertEquals("#282A36", Palettes.dracula.colors.background)
        assertEquals("#FF5555", Palettes.dracula.colors.ansi[1])
        assertEquals("#002B36", Palettes.solarizedDark.colors.background)
        assertEquals("#2E3440", Palettes.nord.colors.background)
        assertEquals("#0C0C0C", Palettes.campbell.colors.background)
        assertEquals("#FB4934", Palettes.gruvboxDark.colors.ansi[9])
        assertEquals("#272822", Palettes.monokai.colors.background)
        assertEquals("#C0C0C0", Palettes.vintage.colors.foreground)
    }

    @Test fun invalidColoursAreDetected() {
        val c = Palettes.dracula.colors
        assertFalse(c.copy(background = "282A36").isValid)
        assertFalse(c.copy(ansi = c.ansi.take(15)).isValid)
        assertFalse(c.withAnsi(4, "#12").isValid)
        assertTrue(c.withAnsi(4, "#123456").isValid)
    }

    @Test fun matchingFindsBuiltInIgnoringCase() {
        val lower = Palettes.nord.colors.copy(background = Palettes.nord.colors.background.lowercase())
        assertEquals("Nord", Palettes.matching(lower)?.name)
        assertNull(Palettes.matching(Palettes.nord.colors.copy(background = "#000001")))
    }

    private fun tmp() = Files.createTempDirectory("azoth-colors").resolve("sub/colors.json")

    @Test fun storeRoundTripsPerTabId() {
        val f = tmp()
        val s = ColorStore(f)
        assertNull(s.get(0))
        s.set(TabColors(0, "Dracula", null, Palettes.dracula.colors))
        val custom = Palettes.solarizedDark.colors.copy(background = "#101820")
        s.set(TabColors(1, null, "Solarized Dark", custom))
        assertTrue(Files.exists(f))
        val again = ColorStore(f) // new run
        assertEquals("Dracula", again.get(0)?.paletteName)
        assertEquals(Palettes.dracula.colors, again.get(0)?.colors)
        assertNull(again.get(1)?.paletteName)
        assertEquals("Solarized Dark", again.get(1)?.basedOn)
        assertEquals(custom, again.get(1)?.colors)
        assertNull(again.get(2))
    }

    @Test fun storeOverwritesAndRemoves() {
        val f = tmp()
        val s = ColorStore(f)
        s.set(TabColors(3, "Nord", null, Palettes.nord.colors))
        s.set(TabColors(3, "Monokai", null, Palettes.monokai.colors))
        assertEquals(1, ColorStore(f).all().size)
        assertEquals("Monokai", ColorStore(f).get(3)?.paletteName)
        s.remove(3)
        assertNull(ColorStore(f).get(3))
    }

    @Test fun storeToleratesDamagedFileAndDropsInvalidEntries() {
        val f = tmp()
        Files.createDirectories(f.parent)
        Files.writeString(f, "{ not json")
        assertEquals(0, ColorStore(f).all().size)
        Files.writeString(f, """{"tabs":[{"tabId":1,"colors":{"background":"red","foreground":"#FFFFFF","cursor":"#FFFFFF","selection":"#000000","ansi":[]}}]}""")
        assertNull(ColorStore(f).get(1))
        assertFailsWith<IllegalArgumentException> { ColorStore(f).set(TabColors(1, null, null, Palettes.nord.colors.copy(cursor = "x"))) }
    }

    @Test fun fileFormatListsTabsWithFullColours() {
        val f = tmp()
        ColorStore(f).set(TabColors(7, "Nord", null, Palettes.nord.colors))
        val text = Files.readString(f)
        assertTrue("\"tabId\": 7" in text && "\"paletteName\": \"Nord\"" in text && "\"ansi\"" in text, text)
    }

    @Test fun applyingColoursToSettingsProvider() {
        val s = AzothSettings(Palettes.azoth.colors)
        val d = Palettes.dracula.colors
        s.colors = d
        val pal = s.terminalColorPalette
        fun rgb(c: com.jediterm.core.Color) = Hex.format(c.red shl 16 or (c.green shl 8) or c.blue)
        for (i in 0 until 16) assertEquals(d.ansi[i], rgb(pal.getForeground(TerminalColor.index(i))), "ansi $i")
        assertEquals(d.background, rgb(s.background)); assertEquals(d.foreground, rgb(s.foreground)); assertEquals(d.cursor, rgb(s.cursor))
        assertEquals(d.background, rgb(s.defaultBackground.toColor()))
        assertEquals(d.selection, rgb(s.selectionColor.background!!.toColor()))
        assertEquals(d.foreground, rgb(s.selectionColor.foreground!!.toColor()))
    }
}
