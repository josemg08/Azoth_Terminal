package azoth

import azoth.core.ColorPick
import azoth.core.PickGeometry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ColorPickTest {
    private fun roundTrip(rgb: Int, prev: ColorPick = ColorPick(0.0, 0.0, 0.0)) = ColorPick.fromRgb(rgb, 255, prev).rgb()

    @Test fun everyRgbValueRoundTripsThroughHsv() {
        var prev = ColorPick(0.0, 0.0, 0.0)
        for (rgb in 0..0xFFFFFF) {
            assertEquals(rgb, roundTrip(rgb, prev), "rgb=%06X".format(rgb))
            prev = ColorPick.fromRgb(rgb, 255, prev)
        }
    }

    @Test fun edgesAndGreysRoundTrip() {
        val edges = listOf(0x000000, 0xFFFFFF, 0xFF0000, 0x00FF00, 0x0000FF, 0xFFFF00, 0x00FFFF, 0xFF00FF, 0x010101, 0xFEFEFE, 0x808080, 0x7F7F80)
        edges.forEach { assertEquals(it, roundTrip(it), "%06X".format(it)) }
        for (g in 0..255) assertEquals(g * 0x010101, roundTrip(g * 0x010101))
    }

    @Test fun greysKeepThePreviousHue() {
        val red = ColorPick.fromRgb(0xFF0000)
        val grey = ColorPick.fromRgb(0x808080, 255, ColorPick(200.0, 0.7, 0.9))
        assertEquals(200.0, grey.h)
        assertEquals(0.0, grey.s)
        assertEquals(0.0, red.h)
        val black = ColorPick.fromRgb(0x000000, 255, ColorPick(120.0, 0.5, 0.5))
        assertEquals(120.0, black.h)
        assertEquals(0.5, black.s)
    }

    @Test fun hexFormatAndParse() {
        assertEquals("#6EE86A", ColorPick.fromText("#6ee86a", false)!!.toText(false))
        assertEquals("#6EE86A40", ColorPick.fromText("#6EE86A40", true)!!.toText(true))
        assertEquals("#6EE86AFF", ColorPick.fromText("#6EE86A", true)!!.toText(true))
        assertEquals(0x40, ColorPick.fromText("#6EE86A40", true)!!.a)
        assertEquals(0, ColorPick.fromText("#11223300", true)!!.a)
    }

    @Test fun invalidTextIsRejected() {
        assertNull(ColorPick.fromText("#12345", false))
        assertNull(ColorPick.fromText("#GG0000", false))
        assertNull(ColorPick.fromText("123456", false))
        assertNull(ColorPick.fromText("#11223344", false)) // alpha not allowed here
        assertNull(ColorPick.fromText("#1122334", true))
        assertNull(ColorPick.fromText("", true))
    }

    @Test fun alphaIsDroppedFromTextWhenNotAllowed() {
        assertEquals("#112233", ColorPick.fromRgb(0x112233, 7).toText(false))
        assertEquals("#11223307", ColorPick.fromRgb(0x112233, 7).toText(true))
    }

    @Test fun withersClamp() {
        val p = ColorPick(10.0, 0.5, 0.5, 10)
        assertEquals(1.0, p.withSv(5.0, -3.0).s); assertEquals(0.0, p.withSv(5.0, -3.0).v)
        assertEquals(360.0, p.withHue(999.0).h); assertEquals(0.0, p.withHue(-1.0).h)
        assertEquals(255, p.withAlpha(900).a); assertEquals(0, p.withAlpha(-4).a)
    }

    @Test fun hueAtTheEndIsRed() = assertEquals(0xFF0000, ColorPick(360.0, 1.0, 1.0).rgb())

    @Test fun squarePointerMapsToSaturationAndBrightness() {
        assertEquals(0.0 to 1.0, PickGeometry.svAt(0f, 0f, 200f, 100f))          // top-left: white
        assertEquals(1.0 to 0.0, PickGeometry.svAt(200f, 100f, 200f, 100f))      // bottom-right: black
        assertEquals(0.5 to 0.5, PickGeometry.svAt(100f, 50f, 200f, 100f))
        assertEquals(1.0 to 1.0, PickGeometry.svAt(900f, -50f, 200f, 100f))      // dragged outside: clamped
        assertEquals(0.0 to 1.0, PickGeometry.svAt(1f, 1f, 0f, 0f))              // empty size: no crash
    }

    @Test fun squareValueMapsBackToPointer() {
        val (x, y) = PickGeometry.pointOf(0.25, 0.75, 200f, 100f)
        assertEquals(50f, x); assertEquals(25f, y)
        val (s, v) = PickGeometry.svAt(x, y, 200f, 100f)
        assertEquals(0.25, s, 1e-9); assertEquals(0.75, v, 1e-9)
    }

    @Test fun sliderMapsPositionAndBack() {
        assertEquals(180.0, PickGeometry.sliderValue(100f, 200f, 360.0))
        assertEquals(0.0, PickGeometry.sliderValue(-10f, 200f, 360.0))
        assertEquals(360.0, PickGeometry.sliderValue(500f, 200f, 360.0))
        assertEquals(100f, PickGeometry.sliderPos(180.0, 200f, 360.0))
        assertEquals(128, PickGeometry.alphaAt(100.4f, 200f))
    }
}
