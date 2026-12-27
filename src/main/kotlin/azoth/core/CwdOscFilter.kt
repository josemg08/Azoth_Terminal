package azoth.core

/**
 * Finds the shell's folder reports in its output and hides them from the screen. Two forms:
 * `ESC ] 9 ; 9 ; "C:\dir" ST` (ConEmu style), `ESC ] 7 ; file://host/C:/dir ST`, and our own title marker
 * `ESC ] 0 ; AZOTHCWD:C:\dir ST`.
 * Window titles (OSC 0 and 2) are passed to [onTitle] and still shown; OSC 9;4 progress reports go to [onProgress] and are hidden.
 * ST is BEL or `ESC \`. Everything else passes through untouched. A report split across chunks is held until it ends.
 */
class CwdOscFilter(
    private val onTitle: (String) -> Unit = {},
    private val onProgress: (Int) -> Unit = {},
    private val onCwd: (String) -> Unit,
) {
    private val held = StringBuilder()

    /** Returns [chunk] without the folder reports; calls [onCwd] for each one found. May return "" while holding a partial report. */
    fun feed(chunk: String): String {
        val out = StringBuilder()
        for (ch in chunk) step(ch, out)
        return out.toString()
    }

    private fun step(ch: Char, out: StringBuilder) {
        if (held.isEmpty()) {
            if (ch == ESC) held.append(ch) else out.append(ch)
            return
        }
        held.append(ch)
        when {
            held.length == 2 && ch == ESC -> { out.append(ESC); held.setLength(0); held.append(ESC) }   // ESC ESC: the second may start a report
            held.length == 2 -> if (ch != ']') release(out)
            ch == BEL -> finish(held.length - 1, out)
            ch == '\\' && held[held.length - 2] == ESC -> finish(held.length - 2, out)
            held.length > MAX || !couldMatch() -> release(out)                      // some other OSC: let it through now
        }
    }

    /** Held text is "ESC ] body" so far: can it still become a report or a title? */
    private fun couldMatch(): Boolean {
        val body = held.substring(2)
        return prefixes.any { it.startsWith(body) || body.startsWith(it) }
    }

    private fun finish(bodyEnd: Int, out: StringBuilder) {
        val body = held.substring(2, bodyEnd)
        val cwd = parse(body)
        val progress = TabActivity.progressState(body)
        when {
            cwd != null -> { held.setLength(0); onCwd(cwd) }
            progress != null -> { held.setLength(0); onProgress(progress) }
            else -> {
                if (body.startsWith("0;") || body.startsWith("2;")) onTitle(body.substring(2))
                release(out)
            }
        }
    }

    private fun release(out: StringBuilder) { out.append(held); held.setLength(0) }

    companion object {
        private const val ESC = '\u001B'
        private const val BEL = '\u0007'
        private const val MAX = 4096

        /** The window-title form: the console layer in use (winpty) drops OSC 9;9 but passes the title, so our hook sets it too. */
        const val TITLE_MARKER = "AZOTHCWD:"
        private val prefixes = listOf("7;", "9;9;", "9;4;", "0;", "2;")

        /** The folder in an OSC body ("9;9;..." or "7;file://..."), or null when it is not a folder report. */
        fun parse(body: String): String? {
            if (body.startsWith("9;9;")) {
                val p = body.substring(4).trim().removeSurrounding("\"")
                return p.takeIf { it.isNotEmpty() }
            }
            if (body.startsWith("0;$TITLE_MARKER")) return body.substring(2 + TITLE_MARKER.length).trim().takeIf { it.isNotEmpty() }
            if (body.startsWith("7;")) {
                val url = body.substring(2)
                if (!url.startsWith("file://")) return null
                val rest = url.substring(7)
                val slash = rest.indexOf('/')
                if (slash < 0) return null
                var path = decode(rest.substring(slash))
                if (Regex("^/[A-Za-z]:.*").matches(path)) path = path.substring(1)
                return path.takeIf { it.isNotEmpty() }
            }
            return null
        }

        private fun decode(s: String): String {
            val bytes = java.io.ByteArrayOutputStream()
            var i = 0
            while (i < s.length) {
                val v = if (s[i] == '%' && i + 3 <= s.length) s.substring(i + 1, i + 3).toIntOrNull(16) else null
                if (v != null) { bytes.write(v); i += 3 } else { bytes.write(s[i].toString().toByteArray(Charsets.UTF_8)); i++ }
            }
            return bytes.toString(Charsets.UTF_8)
        }
    }
}
