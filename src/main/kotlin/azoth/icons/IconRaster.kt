package azoth.icons

import azoth.core.IconGeometry
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.Data
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.Point
import org.jetbrains.skia.svg.SVGDOM
import org.jetbrains.skia.svg.SVGLengthContext
import java.awt.image.BufferedImage
import java.nio.file.Files
import java.nio.file.Path

/**
 * SVG to a tinted bitmap with Skia (it ships with Compose Desktop). Skia's SVG DOM only draws shapes, text and
 * gradients: it runs no scripts and, with no resource provider set here, fetches nothing. The SVG is drawn into an
 * alpha mask, then every pixel gets the icon colour with the mask's alpha times the colour's alpha.
 */
object IconRaster {
    /** True when Skia can parse [bytes] and draw something visible. */
    fun parses(bytes: ByteArray): Boolean = runCatching { mask(bytes, 64)?.any { it != 0.toByte() } == true }.getOrDefault(false)

    /** [px] x [px] ARGB image of the SVG fitted inside, centered, tinted with [argb]; null when the SVG cannot be drawn. */
    fun render(bytes: ByteArray, px: Int, argb: Int): BufferedImage? {
        if (px <= 0) return null
        val alpha = runCatching { mask(bytes, px) }.getOrNull() ?: return null
        val img = BufferedImage(px, px, BufferedImage.TYPE_INT_ARGB)
        val rgb = argb and 0xFFFFFF
        val ca = (argb ushr 24) and 0xFF
        val out = IntArray(px * px) { i -> ((((alpha[i].toInt() and 0xFF) * ca + 127) / 255) shl 24) or rgb }
        img.setRGB(0, 0, px, px, out, 0, px)
        return img
    }

    private val cache = object : LinkedHashMap<Triple<String, Int, Int>, BufferedImage?>(16, 0.75f, true) {
        override fun removeEldestEntry(e: MutableMap.MutableEntry<Triple<String, Int, Int>, BufferedImage?>) = size > 12
    }

    /** Same as [render] for a stored icon file, cached per file, size and colour. */
    @Synchronized
    fun renderFile(file: Path, px: Int, argb: Int): BufferedImage? =
        cache.getOrPut(Triple(file.toString(), px, argb)) { runCatching { render(Files.readAllBytes(file), px, argb) }.getOrNull() }

    /** Alpha channel (px*px bytes) of the SVG fitted in a square of [px]; null when parsing fails. */
    private fun mask(bytes: ByteArray, px: Int): ByteArray? {
        val dom = SVGDOM(Data.makeFromBytes(bytes))
        val root = dom.root ?: return null
        var size = root.getIntrinsicSize(SVGLengthContext(Point(px.toFloat(), px.toFloat())))
        var iw = size.x
        var ih = size.y
        if (!(iw > 0f && ih > 0f)) { val vb = root.viewBox; if (vb != null && vb.width > 0f && vb.height > 0f) { iw = vb.width; ih = vb.height } else { iw = px.toFloat(); ih = px.toFloat() } }
        val fit = IconGeometry.fit(iw, ih, px)
        val bmp = Bitmap()
        bmp.allocN32Pixels(px, px, false)
        Canvas(bmp).use { canvas ->
            canvas.translate(fit.x, fit.y)
            canvas.scale(fit.w / iw, fit.h / ih)
            dom.setContainerSize(iw, ih)
            dom.render(canvas)
        }
        val raw = bmp.readPixels(ImageInfo(px, px, ColorType.BGRA_8888, ColorAlphaType.UNPREMUL), px * 4, 0, 0) ?: return null
        bmp.close()
        return ByteArray(px * px) { raw[it * 4 + 3] }
    }
}
