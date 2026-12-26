package azoth.core

import java.io.ByteArrayInputStream
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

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
