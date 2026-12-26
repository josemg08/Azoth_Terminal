package azoth.core

import java.io.ByteArrayInputStream
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.min
import kotlin.math.roundToInt

/** File-level rules for a chosen icon: `.svg`, not empty, at most 512 KB. Returns the message to show, or null when fine. */
object IconRules {
    const val MAX_BYTES = 512 * 1024
    fun checkFile(fileName: String, size: Long): String? = when {
        !fileName.endsWith(".svg", ignoreCase = true) -> "Not an .svg file."
        size <= 0 -> "The file is empty."
        size > MAX_BYTES -> "The file is larger than 512 KB."
        else -> null
    }
}

/**
 * Content rules: well-formed XML with an `svg` root, no `<script>`, no external references (href other than `#id`
 * or an inline data: image, `url(` other than `#id`, `@import`). External DTDs and entities are never loaded.
 * Returns the message to show, or null when the SVG is acceptable.
 */
object SvgCheck {
    private val externalUrl = Regex("""url\(\s*['"]?\s*(?!#)""", RegexOption.IGNORE_CASE)

    fun check(bytes: ByteArray): String? {
        val doc = try {
            DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = true
                isXIncludeAware = false
                isExpandEntityReferences = false
                setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
                setFeature("http://xml.org/sax/features/external-general-entities", false)
                setFeature("http://xml.org/sax/features/external-parameter-entities", false)
                setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
            }.newDocumentBuilder().apply { setErrorHandler(null); setEntityResolver { _, _ -> org.xml.sax.InputSource(java.io.StringReader("")) } }
                .parse(ByteArrayInputStream(bytes))
        } catch (_: Exception) { return "Not a valid SVG (cannot be parsed)." }
        val root = doc.documentElement
        if (root.localName != "svg") return "Not an SVG (root element is not <svg>)."
        return scan(root)
    }

    private fun scan(e: org.w3c.dom.Element): String? {
        if (e.localName.equals("script", true)) return "SVG contains a script."
        if (e.localName.equals("style", true) && e.textContent.contains("@import", true)) return "SVG imports an external style."
        if (e.localName.equals("style", true) && externalUrl.containsMatchIn(e.textContent)) return "SVG refers to an external resource."
        val attrs = e.attributes
        for (i in 0 until attrs.length) {
            val a = attrs.item(i)
            val name = (a.localName ?: a.nodeName).lowercase()
            val v = a.nodeValue.trim()
            if (name.startsWith("on")) return "SVG contains an event handler."
            if (name == "href" && !(v.startsWith("#") || v.startsWith("data:image/", true))) return "SVG refers to an external file or address."
            if (name != "xmlns" && a.prefix != "xmlns" && externalUrl.containsMatchIn(v)) return "SVG refers to an external resource."
        }
        val kids = e.childNodes
        for (i in 0 until kids.length) (kids.item(i) as? org.w3c.dom.Element)?.let { scan(it)?.let { m -> return m } }
        return null
    }
}

class ImportResult(val name: String?, val error: String?)

/** Choosing an icon file: all the checks, then the copy into the [IconStore]. [drawable] says whether the renderer can draw the bytes. */
object IconImport {
    /** Check the chosen file (.svg, size, content, drawable) and copy it into the icon store. Never runs or fetches anything from it. */
    fun import(path: Path, icons: IconStore, drawable: (ByteArray) -> Boolean): ImportResult {
        fun bad(m: String) = ImportResult(null, m)
        val size = runCatching { Files.size(path) }.getOrElse { return bad("Cannot read the file.") }
        IconRules.checkFile(path.fileName.toString(), size)?.let { return bad(it) }
        val bytes = runCatching { Files.readAllBytes(path) }.getOrElse { return bad("Cannot read the file.") }
        SvgCheck.check(bytes)?.let { return bad(it) }
        if (!drawable(bytes)) return bad("Not a valid SVG (nothing visible to draw).")
        return runCatching { ImportResult(icons.add(bytes), null) }.getOrElse { bad("Cannot save the icon (disk full?).") }
    }
}

/** Where and how big the background icon is drawn. */
object IconGeometry {
    const val SHARE = 0.6

    /** Side of the square: 60% of the smaller of width and height (0 when there is no room). */
    fun squareSize(w: Int, h: Int): Int = if (w <= 0 || h <= 0) 0 else (SHARE * min(w, h)).roundToInt()

    data class Square(val x: Int, val y: Int, val size: Int)

    /** The square, centered in a [w] x [h] area. */
    fun centered(w: Int, h: Int): Square {
        val s = squareSize(w, h)
        return Square((w - s) / 2, (h - s) / 2, s)
    }

    /** An image of [w] x [h] scaled to fit a [box] square, aspect kept, centered: its size and offset inside the square. */
    data class Fit(val w: Float, val h: Float, val x: Float, val y: Float)

    fun fit(w: Float, h: Float, box: Int): Fit {
        if (w <= 0f || h <= 0f) return Fit(box.toFloat(), box.toFloat(), 0f, 0f)
        val k = min(box / w, box / h)
        val fw = w * k
        val fh = h * k
        return Fit(fw, fh, (box - fw) / 2f, (box - fh) / 2f)
    }
}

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
