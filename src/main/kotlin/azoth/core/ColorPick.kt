package azoth.core

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * A colour as the picker edits it: hue [h] 0-360, saturation [s] and brightness [v] 0-1, alpha [a] 0-255.
 * A grey or black has no hue (or saturation): [fromRgb] keeps the previous values so the sliders do not jump.
 */
data class ColorPick(val h: Double, val s: Double, val v: Double, val a: Int = 255) {
    /** The 0xRRGGBB value; rounding makes every 8-bit colour survive hex -> HSV -> hex. */
    fun rgb(): Int {
        val c = v * s
        val hh = (h % 360.0).let { if (it < 0) it + 360 else it } / 60.0
        val x = c * (1 - abs(hh % 2 - 1))
        val (r, g, b) = when (hh.toInt()) { 0 -> Triple(c, x, 0.0); 1 -> Triple(x, c, 0.0); 2 -> Triple(0.0, c, x); 3 -> Triple(0.0, x, c); 4 -> Triple(x, 0.0, c); else -> Triple(c, 0.0, x) }
        val m = v - c
        fun ch(d: Double) = ((d + m) * 255).roundToInt().coerceIn(0, 255)
        return (ch(r) shl 16) or (ch(g) shl 8) or ch(b)
    }

    /** "#RRGGBB", or "#RRGGBBAA" when [withAlpha]. */
    fun toText(withAlpha: Boolean): String = "#%06X".format(rgb()) + if (withAlpha) "%02X".format(a) else ""

    fun withHue(x: Double) = copy(h = x.coerceIn(0.0, 360.0))
    fun withSv(sat: Double, bri: Double) = copy(s = sat.coerceIn(0.0, 1.0), v = bri.coerceIn(0.0, 1.0))
    fun withAlpha(x: Int) = copy(a = x.coerceIn(0, 255))

    companion object {
        private val rgbRe = Regex("^#[0-9A-Fa-f]{6}$")
        private val rgbaRe = Regex("^#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?$")

        /** [text] as "#RRGGBB" (or "#RRGGBBAA" when [allowAlpha]); null when invalid. Hue/saturation come from [prev] for greys. */
        fun fromText(text: String, allowAlpha: Boolean, prev: ColorPick = ColorPick(0.0, 0.0, 0.0)): ColorPick? {
            if (!(if (allowAlpha) rgbaRe else rgbRe).matches(text)) return null
            val a = if (text.length == 9) text.substring(7, 9).toInt(16) else 255
            return fromRgb(text.substring(1, 7).toInt(16), a, prev)
        }

        fun fromRgb(rgb: Int, a: Int = 255, prev: ColorPick = ColorPick(0.0, 0.0, 0.0)): ColorPick {
            val r = (rgb shr 16 and 255) / 255.0; val g = (rgb shr 8 and 255) / 255.0; val b = (rgb and 255) / 255.0
            val hi = max(r, max(g, b)); val d = hi - min(r, min(g, b))
            if (hi == 0.0) return ColorPick(prev.h, prev.s, 0.0, a)
            if (d == 0.0) return ColorPick(prev.h, 0.0, hi, a)
            val raw = when (hi) { r -> ((g - b) / d) % 6; g -> (b - r) / d + 2; else -> (r - g) / d + 4 } * 60
            return ColorPick(if (raw < 0) raw + 360 else raw, d / hi, hi, a)
        }
    }
}

/** Pointer maths of the picker: positions in pixels <-> values. Pure, so it is tested without a window. */
object PickGeometry {
    private fun frac(pos: Float, len: Float) = if (len <= 0f) 0.0 else (pos / len).toDouble().coerceIn(0.0, 1.0)

    /** Saturation and brightness under the pointer [x],[y] in a [w] x [h] square (left = grey, top = bright). */
    fun svAt(x: Float, y: Float, w: Float, h: Float): Pair<Double, Double> = frac(x, w) to 1.0 - frac(y, h)

    fun pointOf(s: Double, v: Double, w: Float, h: Float): Pair<Float, Float> = (s * w).toFloat() to ((1 - v) * h).toFloat()

    fun sliderValue(pos: Float, len: Float, maxValue: Double): Double = frac(pos, len) * maxValue
    fun sliderPos(value: Double, len: Float, maxValue: Double): Float = (value / maxValue * len).toFloat()
    fun alphaAt(pos: Float, len: Float): Int = sliderValue(pos, len, 255.0).roundToInt()
}
