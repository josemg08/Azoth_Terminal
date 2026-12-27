package azoth.core

import java.nio.charset.Charset
import kotlin.math.min
import kotlin.math.sign

/** How a program asked for mouse reports to be written (DECSET 1006, 1015, 1005, or the plain default), and the bytes' charset. */
enum class MouseEncoding(val charset: Charset) {
    SGR(Charsets.UTF_8), URXVT(Charsets.UTF_8), UTF8(Charsets.UTF_8), X10(Charsets.ISO_8859_1)
}

/** Mouse wheel reports for full-screen programs that track the mouse (wheel up = button 64, down = 65). */
object WheelReport {
    const val SHIFT = 4
    const val ALT = 8
    const val CTRL = 16

    /** The report for one notch at the 1-based cell ([col], [row]); [mods] is a mix of [SHIFT], [ALT], [CTRL]. */
    fun encode(up: Boolean, col: Int, row: Int, enc: MouseEncoding, mods: Int = 0): String {
        val cb = (if (up) 64 else 65) or mods
        fun raw(max: Int) = "\u001B[M" + (cb + 32).toChar() + (min(col, max) + 32).toChar() + (min(row, max) + 32).toChar()
        return when (enc) {
            MouseEncoding.SGR -> "\u001B[<$cb;$col;${row}M"
            MouseEncoding.URXVT -> "\u001B[${cb + 32};$col;${row}M"
            MouseEncoding.X10 -> raw(223)
            MouseEncoding.UTF8 -> raw(2015)
        }
    }

    /** The 1-based cell under pixel ([x], [y]), clamped to the [cols] x [rows] screen. */
    fun cell(x: Int, y: Int, insetX: Int, cellW: Int, cellH: Int, cols: Int, rows: Int): Pair<Int, Int> =
        ((x - insetX) / cellW.coerceAtLeast(1) + 1).coerceIn(1, cols.coerceAtLeast(1)) to
            (y / cellH.coerceAtLeast(1) + 1).coerceIn(1, rows.coerceAtLeast(1))
}

/** Turns wheel rotation (a touchpad gives fractions) into whole notches, keeping the remainder for the next event. */
class WheelNotches {
    private var rest = 0.0

    /** [rotation] has AWT's sign (negative = up). Returns whole notches: positive = up, negative = down. */
    fun add(rotation: Double): Int {
        val d = -rotation
        if (d != 0.0 && sign(d) != sign(rest)) rest = 0.0
        rest += d
        val n = (rest + sign(rest) * 1e-9).toInt()
        rest -= n
        return n
    }
}
