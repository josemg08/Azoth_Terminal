package azoth.history

import azoth.core.HistoryLog
import azoth.storage.JsonFile
import java.nio.file.Path

/** [HistoryLog] in a JSON file (`%APPDATA%\Azoth\history.json`). A missing or damaged file means empty history. */
class HistoryStore(file: Path) {
    private val json = JsonFile(file, HistoryLog.serializer())

    fun load(): HistoryLog {
        val log = json.read() ?: return HistoryLog()
        return log.copy(entries = log.entries.filter { it.colors.isValid }.distinctBy { it.id }.map { it.copy(look = it.look.orDefault()) }).capped()
    }

    /** False when the disk refused (full, locked). */
    fun save(log: HistoryLog): Boolean = runCatching { json.write(log) }.isSuccess
}
