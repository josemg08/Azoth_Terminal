package azoth.platform

import java.lang.foreign.Arena
import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.Linker
import java.lang.foreign.SymbolLookup
import java.lang.foreign.ValueLayout

/** Windows only: dark native title bar through DWM (no dependencies; JDK foreign-function API). */
object WindowTheme {
    private const val IMMERSIVE_DARK_MODE = 20 // Windows 10 2004+ and 11
    private const val CAPTION_COLOR = 35 // Windows 11 only, COLORREF 0x00BBGGRR
    private const val TEXT_COLOR = 36 // Windows 11 only

    /** Returns true when the dark mode call succeeded. Colour calls are best effort (ignored before Windows 11). */
    fun darkTitleBar(hwnd: Long): Boolean {
        if (!System.getProperty("os.name").startsWith("Windows") || hwnd == 0L) return false
        return try {
            Arena.ofConfined().use { arena ->
                val linker = Linker.nativeLinker()
                val dwm = SymbolLookup.libraryLookup("dwmapi", arena)
                val set = linker.downcallHandle(
                    dwm.find("DwmSetWindowAttribute").orElseThrow(),
                    FunctionDescriptor.of(
                        ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_INT,
                    ),
                )
                val h = java.lang.foreign.MemorySegment.ofAddress(hwnd)
                fun put(attr: Int, value: Int): Int {
                    val v = arena.allocate(ValueLayout.JAVA_INT).also { it.set(ValueLayout.JAVA_INT, 0, value) }
                    return set.invokeWithArguments(h, attr, v, 4) as Int
                }
                val ok = put(IMMERSIVE_DARK_MODE, 1) == 0
                put(CAPTION_COLOR, 0x000000)
                put(TEXT_COLOR, 0xCCCCCC)
                ok
            }
        } catch (e: Throwable) {
            System.err.println("azoth: dark title bar unavailable: $e")
            false
        }
    }
}
