package azoth.core

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

/**
 * Icon files kept under the app folder (`%APPDATA%\Azoth\icons`), named by the SHA-256 of their bytes, so the same
 * file is stored once and history keeps working when the original moves.
 */
class IconStore(val dir: Path) {
    /** Copy [bytes] in (once per distinct content) and return the stored file name. */
    fun add(bytes: ByteArray): String {
        val name = hex(MessageDigest.getInstance("SHA-256").digest(bytes)) + ".svg"
        val target = dir.resolve(name)
        if (!Files.isRegularFile(target)) {
            Files.createDirectories(dir)
            val tmp = dir.resolve("$name.tmp")
            Files.write(tmp, bytes)
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING)
        }
        return name
    }

    /** The stored file, or null for an unsafe name or a missing file. */
    fun path(name: String?): Path? =
        name?.takeIf(::isSafeName)?.let { dir.resolve(it) }?.takeIf { Files.isRegularFile(it) }

    /** Delete stored icons not in [keep]. Only files named like our own are touched. Returns how many went. */
    fun cleanup(keep: Set<String>): Int {
        if (!Files.isDirectory(dir)) return 0
        var n = 0
        Files.list(dir).use { s ->
            for (p in s.toList()) {
                val name = p.fileName.toString()
                if (isSafeName(name) && name !in keep && runCatching { Files.deleteIfExists(p) }.getOrDefault(false)) n++
            }
        }
        return n
    }

    companion object {
        private val safe = Regex("^[0-9a-f]{64}\\.svg$")
        fun isSafeName(s: String) = safe.matches(s)
        private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }
    }
}
