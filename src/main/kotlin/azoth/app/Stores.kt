package azoth.app

import azoth.storage.ColorStore
import azoth.storage.HistoryStore
import azoth.storage.IconStore
import azoth.storage.ThemeStore
import java.nio.file.Path

/** The things kept on disk, all under the app folder. */
class Stores(val colors: ColorStore, val history: HistoryStore, val icons: IconStore, val themes: ThemeStore) {
    companion object {
        fun under(dir: Path) = Stores(ColorStore(dir.resolve("colors.json")), HistoryStore(dir.resolve("history.json")), IconStore(dir.resolve("icons")), ThemeStore(dir.resolve("themes.json")))
    }
}
