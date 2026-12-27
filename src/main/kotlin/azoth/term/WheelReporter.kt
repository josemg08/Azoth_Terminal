package azoth.term

import azoth.core.MouseEncoding
import azoth.core.WheelNotches
import azoth.core.WheelReport
import java.awt.event.MouseWheelEvent

/** Turns wheel events into the mouse reports a full-screen program asked for, one per notch. */
internal class WheelReporter {
    private val notches = WheelNotches()

    fun reports(e: MouseWheelEvent, insetX: Int, cellW: Int, cellH: Int, cols: Int, rows: Int, encoding: MouseEncoding): List<ByteArray> {
        val n = notches.add(e.preciseWheelRotation)
        if (n == 0) return emptyList()
        val (col, row) = WheelReport.cell(e.x, e.y, insetX, cellW, cellH, cols, rows)
        val mods = (if (e.isControlDown) WheelReport.CTRL else 0) or (if (e.isAltDown) WheelReport.ALT else 0)
        val report = WheelReport.encode(n > 0, col, row, encoding, mods)
        return List(kotlin.math.abs(n)) { report.toByteArray(encoding.charset) }
    }
}
