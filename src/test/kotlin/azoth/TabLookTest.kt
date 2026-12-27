package azoth

import azoth.colors.ColorStore
import azoth.colors.Palettes
import azoth.core.TabColors
import azoth.core.TermColors
import azoth.core.HistoryEntry
import azoth.core.HistoryLog
import azoth.core.IconColor
import azoth.core.TabLook
import azoth.core.TabShade
import azoth.history.HistoryStore
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TabLookTest {
    private val name = "a".repeat(64) + ".svg"

    @Test fun defaultLookIsValidWithSubtleGreenIcon() {
        val d = TabLook()
        assertTrue(d.isValid)
        assertNull(d.icon)
        assertEquals("#6EE86A40", d.iconColor)
    }

    @Test fun pinTakesTheIconColourOnlyWhenThereIsAnIcon() {
        assertNull(TabLook().pinArgb())
        assertNull(TabLook(iconColor = "#112233").pinArgb())
        assertEquals(0xFF112233.toInt(), TabLook(icon = name, iconColor = "#112233").pinArgb())
        assertEquals(0xFF6EE86A.toInt(), TabLook(icon = name).pinArgb()) // the icon is drawn opaque, so is the pin
    }

    @Test fun lookValidation() {
        assertFalse(TabLook(tabBackground = "red").isValid)
        assertFalse(TabLook(tabText = "#12345").isValid)
        assertFalse(TabLook(iconColor = "#12345678A").isValid)
        assertFalse(TabLook(icon = "../evil.svg").isValid)
        assertFalse(TabLook(icon = "C:\\x.svg").isValid)
        assertTrue(TabLook(icon = name, iconColor = "#6EE86A").isValid)
        assertTrue(TabLook(icon = name, iconColor = "#6ee86a80").isValid)
    }

    @Test fun iconColorParsing() {
        assertEquals(0xFF6EE86A.toInt(), IconColor.parse("#6EE86A"))
        assertEquals(0x406EE86A, IconColor.parse("#6EE86A40"))
        assertNull(IconColor.parse("#6EE86"))
        assertNull(IconColor.parse("6EE86A"))
        assertEquals(0xFF6EE86A.toInt(), IconColor.opaque(0x406EE86A))
        assertTrue(IconColor.isValid("#00000000"))
    }

    @Test fun blendTowardBlack() {
        assertEquals("#808080", TabShade.blend("#FFFFFF", "#000000", 0.5))
        assertEquals("#000000", TabShade.blend("#123456", "#000000", 1.0))
        assertEquals("#123456", TabShade.blend("#123456", "#000000", 0.0))
    }

    @Test fun inactiveIsDarkerAndHoverBetween() {
        val look = TabLook(tabBackground = "#304050", tabText = "#FFFFFF")
        val inactive = TabShade.inactiveBg(look)
        val hover = TabShade.hoverBg(look)
        fun lum(h: String) = h.substring(1).chunked(2).sumOf { it.toInt(16) }
        assertTrue(lum(inactive) < lum(look.tabBackground))
        assertTrue(lum(hover) > lum(inactive))
        assertEquals("#808080", TabShade.inactiveText(TabLook(tabText = "#FFFFFF")))
    }

    @Test fun oldFilesWithoutLookStillLoad() {
        val dir = Files.createTempDirectory("azoth-look")
        try {
            val c = Palettes.azoth.colors
            val colorsJson = """{"tabs":[{"tabId":1,"paletteName":"Azoth","colors":${kotlinx.serialization.json.Json.encodeToString(TermColors.serializer(), c)}}]}"""
            Files.writeString(dir.resolve("colors.json"), colorsJson)
            assertEquals(TabLook(), ColorStore(dir.resolve("colors.json")).get(1)!!.look)

            val e = kotlinx.serialization.json.Json.encodeToString(TermColors.serializer(), c)
            Files.writeString(dir.resolve("history.json"), """{"entries":[{"id":"x","title":"t","cwd":"C:\\p","colors":$e,"lastUsed":5}]}""")
            val log = HistoryStore(dir.resolve("history.json")).load()
            assertEquals(TabLook(), log.get("x")!!.look)
        } finally { dir.toFile().deleteRecursively() }
    }

    @Test fun lookRoundTripsInBothFiles() {
        val dir = Files.createTempDirectory("azoth-look")
        try {
            val look = TabLook("#112233", "#AABBCC", name, "#00FF0080")
            val store = ColorStore(dir.resolve("colors.json"))
            store.set(TabColors(3, "Azoth", null, Palettes.azoth.colors, look))
            assertEquals(look, ColorStore(dir.resolve("colors.json")).get(3)!!.look)
            assertTrue(Files.readString(dir.resolve("colors.json")).contains("#112233"))

            val hs = HistoryStore(dir.resolve("history.json"))
            val e = HistoryEntry("id1", "t", "C:\\p", Palettes.azoth.colors, "Azoth", null, false, 7, false, look)
            assertTrue(hs.save(HistoryLog(listOf(e))))
            assertEquals(look, hs.load().get("id1")!!.look)
            assertEquals(look, e.tabColors(9).look)
        } finally { dir.toFile().deleteRecursively() }
    }

    @Test fun badLookFallsBackToDefaultButKeepsEntry() {
        val dir = Files.createTempDirectory("azoth-look")
        try {
            val hs = HistoryStore(dir.resolve("history.json"))
            val e = HistoryEntry("id1", "t", "C:\\p", Palettes.azoth.colors, "Azoth", null, false, 7, false, TabLook(tabBackground = "zzz", icon = "../x"))
            hs.save(HistoryLog(listOf(e)))
            assertEquals(TabLook(), hs.load().get("id1")!!.look)
        } finally { dir.toFile().deleteRecursively() }
    }

    @Test fun logListsIconsInUse() {
        val a = "b".repeat(64) + ".svg"
        val e1 = HistoryEntry("1", "t", "c", Palettes.azoth.colors, lastUsed = 1, look = TabLook(icon = name))
        val e2 = HistoryEntry("2", "t", "c", Palettes.azoth.colors, lastUsed = 2, look = TabLook(icon = a))
        val e3 = HistoryEntry("3", "t", "c", Palettes.azoth.colors, lastUsed = 3)
        assertEquals(setOf(name, a), HistoryLog(listOf(e1, e2, e3)).iconNames())
        assertEquals(setOf(name), HistoryLog(listOf(e1.copy(open = true), e2, e3)).clearClosed().iconNames())
    }
}
