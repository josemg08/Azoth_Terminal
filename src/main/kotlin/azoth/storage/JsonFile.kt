package azoth.storage

import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

/** One value kept as JSON in [file]. A missing or damaged file reads as null; writes go through a temp file so a crash never leaves half a file. */
class JsonFile<T>(private val file: Path, private val serializer: KSerializer<T>) {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }

    fun read(): T? = runCatching { json.decodeFromString(serializer, Files.readString(file)) }.getOrNull()

    /** Throws when the disk refuses (full, locked). */
    fun write(value: T) {
        Files.createDirectories(file.toAbsolutePath().parent)
        val tmp = file.resolveSibling(file.fileName.toString() + ".tmp")
        Files.writeString(tmp, json.encodeToString(serializer, value))
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING)
    }
}
