package azoth.colors

import kotlinx.serialization.Serializable
import azoth.storage.JsonFile
import java.nio.file.Path
import azoth.core.TabColors

@Serializable
data class ColorFile(val tabs: List<TabColors> = emptyList())

/** Colours per tab id, kept in a JSON file (`%APPDATA%\Azoth\colors.json`). A missing or damaged file means no saved colours. */
class ColorStore(file: Path) {
    private val json = JsonFile(file, ColorFile.serializer())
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
        for (t in json.read()?.tabs.orEmpty()) if (t.colors.isValid) byId[t.tabId] = t.copy(look = t.look.orDefault())
    }

    private fun save() = json.write(ColorFile(byId.values.toList()))
}
