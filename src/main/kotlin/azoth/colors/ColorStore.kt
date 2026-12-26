package azoth.colors

import azoth.core.TabLook
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

/**
 * One tab's saved colours. [paletteName] is set when they are exactly a built-in palette; [basedOn] is the built-in
 * palette a customised set started from (what "Reset to palette" returns to).
 */
@Serializable
data class TabColors(
    val tabId: Int, val paletteName: String? = null, val basedOn: String? = null, val colors: TermColors,
    val look: TabLook = TabLook(),
)

@Serializable
data class ColorFile(val tabs: List<TabColors> = emptyList())

/** Colours per tab id, kept in a JSON file (`%APPDATA%\Azoth\colors.json`). A missing or damaged file means no saved colours. */
class ColorStore(private val file: Path) {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }
    private val byId = LinkedHashMap<Int, TabColors>()

    init { load() }

    fun get(tabId: Int): TabColors? = byId[tabId]
    fun all(): List<TabColors> = byId.values.toList()

    fun set(entry: TabColors) {
        require(entry.colors.isValid) { "colours must be 16 ANSI plus four #RRGGBB values" }
        require(entry.look.isValid) { "tab look must be valid hex colours and a safe icon name" }
        byId[entry.tabId] = entry
        save()
    }

    /** Forget every tab except [keep] (tab ids restart each run; the history holds the colours across runs). */
    fun retainOnly(keep: Set<Int>) { if (byId.keys.retainAll(keep)) save() }

    fun remove(tabId: Int) { if (byId.remove(tabId) != null) save() }

    private fun load() {
        byId.clear()
        val text = runCatching { Files.readString(file) }.getOrNull() ?: return
        val f = runCatching { json.decodeFromString<ColorFile>(text) }.getOrNull() ?: return
        for (t in f.tabs) if (t.colors.isValid) byId[t.tabId] = t.copy(look = t.look.orDefault())
    }

    private fun save() {
        Files.createDirectories(file.toAbsolutePath().parent)
        val tmp = file.resolveSibling(file.fileName.toString() + ".tmp")
        Files.writeString(tmp, json.encodeToString(ColorFile(byId.values.toList())))
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING)
    }

    companion object {
        fun defaultPath(): Path {
            val base = System.getenv("APPDATA") ?: (System.getProperty("user.home") + "/AppData/Roaming")
            return Path.of(base, "Azoth", "colors.json")
        }
    }
}
