package azoth.term

import java.io.File

/** Opt-in debug log for click-to-cursor: set AZOTH_DEBUG_MOUSE=1, read %TEMP%\azoth-mouse.log. */
object MouseLog {
    val enabled = System.getenv("AZOTH_DEBUG_MOUSE") == "1"
    private val file by lazy { File(System.getProperty("java.io.tmpdir"), "azoth-mouse.log") }
    fun log(msg: String) {
        if (!enabled) return
        runCatching { file.appendText("${java.time.LocalTime.now()} $msg\n") }
    }
}
