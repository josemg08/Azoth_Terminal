package azoth

import azoth.core.MouseEncoding
import azoth.core.WheelNotches
import azoth.core.WheelReport
import kotlin.test.Test
import kotlin.test.assertEquals

class WheelReportTest {
    @Test fun sgrUpAndDown() {
        assertEquals("\u001B[<64;40;5M", WheelReport.encode(true, 40, 5, MouseEncoding.SGR))
        assertEquals("\u001B[<65;1;300M", WheelReport.encode(false, 1, 300, MouseEncoding.SGR))
    }
    @Test fun modifierBits() {
        assertEquals("\u001B[<80;2;3M", WheelReport.encode(true, 2, 3, MouseEncoding.SGR, WheelReport.CTRL))
        assertEquals("\u001B[<73;2;3M", WheelReport.encode(false, 2, 3, MouseEncoding.SGR, WheelReport.ALT))
    }
    @Test fun x10IsByteCoded() {
        val s = WheelReport.encode(true, 40, 5, MouseEncoding.X10)
        assertEquals("\u001B[M`H%", s)   // 32+64 = "`", 32+40 = "H", 32+5 = "%"
        assertEquals(listOf(0x1B, '['.code, 'M'.code, 96, 72, 37), s.toByteArray(MouseEncoding.X10.charset).map { it.toInt() and 0xFF })
    }
    @Test fun x10ClampsAtTheLastCodableCell() {
        assertEquals(255, WheelReport.encode(false, 500, 9, MouseEncoding.X10)[4].code)
    }
    @Test fun utf8UsesTwoBytesAboveTheX10Limit() {
        val s = WheelReport.encode(true, 300, 5, MouseEncoding.UTF8)
        assertEquals(332, s[4].code)
        assertEquals(7, s.toByteArray(MouseEncoding.UTF8.charset).size)
    }
    @Test fun urxvt() = assertEquals("\u001B[96;40;5M", WheelReport.encode(true, 40, 5, MouseEncoding.URXVT))

    @Test fun cellIsOneBasedAndClamped() {
        assertEquals(1 to 1, WheelReport.cell(0, 0, 4, 9, 18, 120, 30))
        assertEquals(2 to 2, WheelReport.cell(4 + 9, 18, 4, 9, 18, 120, 30))
        assertEquals(120 to 30, WheelReport.cell(9999, 9999, 4, 9, 18, 120, 30))
        assertEquals(1 to 1, WheelReport.cell(-50, -50, 4, 9, 18, 120, 30))
    }

    @Test fun notchesAccumulateFractions() {
        val n = WheelNotches()
        assertEquals(0, n.add(-0.4)); assertEquals(0, n.add(-0.4)); assertEquals(1, n.add(-0.4))  // up
        assertEquals(0, n.add(-0.4)); assertEquals(1, n.add(-0.6))
        assertEquals(-2, n.add(2.0))                                                                // down
        assertEquals(3, n.add(-3.0))
    }
    @Test fun tenTenthsMakeOneNotch() {
        val n = WheelNotches(); var t = 0
        repeat(10) { t += n.add(-0.1) }
        assertEquals(1, t)
    }
    @Test fun reversingDropsTheRemainder() {
        val n = WheelNotches()
        n.add(-0.8)
        assertEquals(0, n.add(0.3))
    }
}
