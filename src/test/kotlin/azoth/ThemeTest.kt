package azoth

import azoth.core.Palettes
import azoth.core.TabColors
import azoth.core.TabLook
import azoth.core.Theme
import azoth.core.ThemeName
import azoth.core.saving
import azoth.storage.ThemeStore
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ThemeTest {
    private val f = AppFixture()
    private val id = f.app.list.activeId
    private val mine = Palettes.dracula.colors.copy(background = "#010203")
    private val svg = """<svg xmlns="http://www.w3.org/2000/svg"><rect width="1" height="1"/></svg>""".toByteArray()

    @Test fun namesAreOneTo25CharactersAndNotABuiltIn() {
        assertTrue(ThemeName.isValid("a".repeat(25)))
        for (bad in listOf("", "   ", "a".repeat(26), "dracula", " Azoth default ")) assertFalse(ThemeName.isValid(bad), bad)
    }

    @Test fun theSameNameReplacesInPlaceAndANewOneGoesLast() {
        val list = listOf(Theme("One", mine), Theme("Two", mine))
        assertEquals(listOf("one", "Two"), list.saving(Theme("one", mine)).map { it.name })
        assertEquals(listOf("One", "Two", "Three"), list.saving(Theme("Three", mine)).map { it.name })
    }

    @Test fun aSavedThemeGivesAnotherTabTheSameColoursAndIconAlsoAfterARestart() {
        val icon = f.dir.resolve("icons").let { azoth.storage.IconStore(it).add(svg) }
        val look = TabLook(tabBackground = "#112233", icon = icon)
        assertTrue(f.app.look.saveTheme(id, " Work ", mine, look))
        f.app.close(id) // no open tab uses the icon now
        val again = f.restart()
        again.app.history.confirmClear()
        again.app.cleanupIcons()
        val t = again.app.look.savedThemes.single()
        assertEquals("Work", t.name)
        again.app.newTab()
        val other = again.app.list.activeId
        again.app.look.setTheme(other, t)
        assertEquals(mine, again.terminal().colors)
        assertEquals(look, again.app.look.colorsOf(other).look)
        assertNotNull(again.app.look.iconFile(t.look))
        assertEquals("Work", again.app.look.themeNameOf(other))
    }

    @Test fun aThemeWithoutAnIconRemovesTheTabsIcon() {
        f.app.look.setColors(id, mine, look = TabLook(icon = "a".repeat(64) + ".svg"))
        f.app.look.setTheme(id, Theme("Plain", mine))
        assertNull(f.app.look.colorsOf(id).look.icon)
    }

    @Test fun aDeletedThemeIsGoneAfterARestartAndTheTabKeepsItsLook() {
        f.app.look.saveTheme(id, "Work", mine, TabLook())
        f.app.look.deleteTheme("Work")
        assertEquals(emptyList(), f.app.look.savedThemes)
        assertEquals(mine, f.terminal().colors)
        assertEquals(emptyList(), f.restart().app.look.savedThemes)
    }

    @Test fun aDamagedThemeFileIsKeptAsideAndNotOverwritten() {
        val file = Files.createTempDirectory("azoth-themes").resolve("themes.json")
        Files.writeString(file, "not json")
        val store = ThemeStore(file)
        assertEquals(emptyList(), store.themes)
        assertTrue(store.save(Theme("New", mine)))
        assertEquals("not json", Files.readString(file.resolveSibling("themes.json.bak")))
    }

    @Test fun aTabSavedWithARemovedPaletteKeepsItsColours() {
        f.app.look.setColors(id, mine)
        val log = f.history.load()
        f.app.closeAll()
        f.history.save(log.copy(entries = log.entries.map { it.copy(paletteName = "Nord", colors = mine) }))
        assertEquals(mine, AppFixture(f.dir).terminal().colors)
    }

    @Test fun saveThemeIsOffUntilTheNameIsValid() {
        val state = f.app.customize(id) { true }
        assertFalse(state.canSaveTheme)
        state.editThemeName("x".repeat(40))
        assertEquals(25, state.themeName.length)
        assertTrue(state.canSaveTheme)
    }
}
