package azoth.history

import azoth.core.HistoryLog
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

/** [HistoryLog] in a JSON file (`%APPDATA%\Azoth\history.json`). A missing or damaged file means empty history. */
class HistoryStore(private val file: Path) {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }

    fun load(): HistoryLog {
        val text = runCatching { Files.readString(file) }.getOrNull() ?: return HistoryLog()
        val log = runCatching { json.decodeFromString<HistoryLog>(text) }.getOrNull() ?: return HistoryLog()
        return log.copy(entries = log.entries.filter { it.colors.isValid }.distinctBy { it.id }.map { it.copy(look = it.look.orDefault()) }).capped()
    }

    /** Writes through a temp file so a crash never leaves half a file. False when the disk refused (full, locked). */
    fun save(log: HistoryLog): Boolean = runCatching {
        Files.createDirectories(file.toAbsolutePath().parent)
        val tmp = file.resolveSibling(file.fileName.toString() + ".tmp")
        Files.writeString(tmp, json.encodeToString(log))
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING)
    }.isSuccess

    companion object {
        fun defaultPath(): Path {
            val base = System.getenv("APPDATA") ?: (System.getProperty("user.home") + "/AppData/Roaming")
            return Path.of(base, "Azoth", "history.json")
        }
    }
}
