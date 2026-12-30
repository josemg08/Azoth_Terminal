package azoth.storage

import azoth.core.Theme
import azoth.core.saving
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import kotlinx.serialization.Serializable

@Serializable
data class ThemeFile(val themes: List<Theme> = emptyList())

/** The user's saved themes (`%APPDATA%\Azoth\themes.json`). A damaged file reads as no themes and is kept as `.bak`. */
class ThemeStore(private val file: Path) {
    private val json = JsonFile(file, ThemeFile.serializer())
    var themes: List<Theme> = emptyList()
        private set

    init {
        val read = json.read()
        if (read == null && Files.exists(file))
            runCatching { Files.move(file, file.resolveSibling("${file.fileName}.bak"), StandardCopyOption.REPLACE_EXISTING) }
        themes = read?.themes.orEmpty().filter { it.isValid }
    }

    /** False when the theme is invalid or the disk refused; nothing changes then. */
    fun save(t: Theme): Boolean {
        if (!t.isValid) return false
        return write(themes.saving(t))
    }

    fun delete(name: String): Boolean = write(themes.filter { it.name != name })

    private fun write(next: List<Theme>): Boolean =
        runCatching { json.write(ThemeFile(next)) }.isSuccess.also { if (it) themes = next }
}
