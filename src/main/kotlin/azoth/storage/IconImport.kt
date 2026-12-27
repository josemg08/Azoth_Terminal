package azoth.storage

import azoth.core.IconRules
import azoth.core.SvgCheck
import java.nio.file.Files
import java.nio.file.Path

class ImportResult(val name: String?, val error: String?)

/** Choosing an icon file: all the checks, then the copy into the [IconStore]. [drawable] says whether the renderer can draw the bytes. */
object IconImport {
    /** Check the chosen file (.svg, size, content, drawable) and copy it into the icon store. Never runs or fetches anything from it. */
    fun import(path: Path, icons: IconStore, drawable: (ByteArray) -> Boolean): ImportResult {
        fun bad(m: String) = ImportResult(null, m)
        val size = runCatching { Files.size(path) }.getOrElse { return bad("Cannot read the file.") }
        IconRules.checkFile(path.fileName.toString(), size)?.let { return bad(it) }
        val bytes = runCatching { Files.readAllBytes(path) }.getOrElse { return bad("Cannot read the file.") }
        return importBytes(bytes, icons, drawable)
    }

    /** The content checks and the copy, for bytes that do not come from a file the user picked (bundled icons). */
    fun importBytes(bytes: ByteArray, icons: IconStore, drawable: (ByteArray) -> Boolean): ImportResult {
        fun bad(m: String) = ImportResult(null, m)
        SvgCheck.check(bytes)?.let { return bad(it) }
        if (!drawable(bytes)) return bad("Not a valid SVG (nothing visible to draw).")
        return runCatching { ImportResult(icons.add(bytes), null) }.getOrElse { bad("Cannot save the icon (disk full?).") }
    }
}
