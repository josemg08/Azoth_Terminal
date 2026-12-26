package azoth

import azoth.icons.IconRaster
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IconRasterTest {
    // A ring with a transparent background: transparent corners and centre, solid ring.
    private val ring = """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100"><circle cx="50" cy="50" r="40" fill="none" stroke="#000" stroke-width="20"/></svg>""".toByteArray()
    // Non-square, fixed width/height: 200x100 solid rect.
    private val wide = """<svg xmlns="http://www.w3.org/2000/svg" width="200" height="100"><rect width="200" height="100" fill="#f00"/></svg>""".toByteArray()

    @Test fun tintsWithColourAndKeepsSvgAlphaAsMask() {
        val img = assertNotNull(IconRaster.render(ring, 100, 0x806EE86A.toInt()))
        assertEquals(100, img.width); assertEquals(100, img.height)
        assertEquals(0, img.getRGB(2, 2) ushr 24)          // corner: transparent
        assertEquals(0, img.getRGB(50, 50) ushr 24)        // hole: transparent
        val ringPx = img.getRGB(50, 15)                    // on the ring
        assertEquals(0x80, ringPx ushr 24)                 // colour alpha
        assertEquals(0x6EE86A, ringPx and 0xFFFFFF)        // colour replaces the SVG's own black
    }

    @Test fun nonSquareSvgKeepsAspectCenteredInSquare() {
        val img = assertNotNull(IconRaster.render(wide, 100, 0xFFFFFFFF.toInt()))
        assertEquals(255, img.getRGB(50, 50) ushr 24)      // middle: drawn
        assertEquals(255, img.getRGB(3, 50) ushr 24)       // full width used
        assertEquals(0, img.getRGB(50, 10) ushr 24)        // top band empty (100x50 centred)
        assertEquals(0, img.getRGB(50, 90) ushr 24)
    }

    @Test fun garbageIsNotDrawable() {
        assertFalse(IconRaster.parses("nope".toByteArray()))
        assertFalse(IconRaster.parses("""<svg xmlns="http://www.w3.org/2000/svg"/>""".toByteArray()))
        assertTrue(IconRaster.parses(ring))
    }
}
