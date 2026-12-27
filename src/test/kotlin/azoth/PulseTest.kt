package azoth

import azoth.core.Pulse
import azoth.core.TabSlots
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PulseTest {
    @Test fun maxAtStartMinAtHalfPeriod() {
        assertEquals(1f, Pulse.alphaAt(0), 1e-6f)
        assertEquals(0.25f, Pulse.alphaAt(600), 1e-6f)
        assertEquals(0.625f, Pulse.alphaAt(300), 1e-6f)
    }

    @Test fun repeatsEveryPeriod() {
        for (t in listOf(0L, 123L, 600L, 999L)) assertEquals(Pulse.alphaAt(t), Pulse.alphaAt(t + 1200 * 7), 1e-5f)
    }

    @Test fun staysWithinBounds() {
        for (t in 0L..2400L step 7) assertTrue(Pulse.alphaAt(t) in 0.25f - 1e-6f..1f + 1e-6f, "t=$t")
        for (t in 0L..1000L step 11) assertTrue(Pulse.alphaAt(t, 1000, 0.5f) in 0.5f - 1e-6f..1f + 1e-6f)
    }

    @Test fun fallsThenRisesSmoothly() {
        val down = (0L..600L step 10).map { Pulse.alphaAt(it) }
        val up = (600L..1200L step 10).map { Pulse.alphaAt(it) }
        assertTrue(down.zipWithNext().all { (a, b) -> b <= a })
        assertTrue(up.zipWithNext().all { (a, b) -> b >= a })
        assertTrue((down + up).zipWithNext().all { (a, b) -> kotlin.math.abs(b - a) < 0.05f })
    }

    @Test fun busyKeepsCloseXAndPin() {
        assertEquals(TabSlots(pin = false, dot = true, close = true), TabSlots.of(pinned = false, busy = true))
        assertEquals(TabSlots(pin = true, dot = true, close = false), TabSlots.of(pinned = true, busy = true))
        assertEquals(TabSlots(pin = false, dot = false, close = true), TabSlots.of(pinned = false, busy = false))
        assertEquals(TabSlots(pin = true, dot = false, close = false), TabSlots.of(pinned = true, busy = false))
    }
}
