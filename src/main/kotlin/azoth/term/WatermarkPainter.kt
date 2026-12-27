package azoth.term

import azoth.core.IconGeometry
import azoth.icons.IconRaster
import java.awt.Color
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.image.BufferedImage

/** Paints a terminal panel with its watermark behind the text: big, centered, square, in the icon colour. */
internal class WatermarkPainter {
    @Volatile var watermark: Watermark? = null

    /** [panel] is the terminal's normal paint; it gets a wrapper that puts the picture between background and text. */
    fun paint(g: Graphics2D, width: Int, height: Int, background: Color, panel: (Graphics) -> Unit) {
        val img = image(g, width, height) ?: return panel(g)
        val sq = IconGeometry.centered(width, height)
        panel(WatermarkGraphics(g, background, width, height, { b -> b.drawImage(img, sq.x, sq.y, sq.size, sq.size, null); b.dispose() }))
    }

    private fun image(g: Graphics2D, width: Int, height: Int): BufferedImage? {
        val w = watermark ?: return null
        val size = IconGeometry.squareSize(width, height)
        if (size <= 0) return null
        val px = Math.ceil(size * g.transform.scaleX.coerceAtLeast(1.0)).toInt() // device pixels, so it stays sharp when scaled
        return IconRaster.renderFile(w.file, px, w.argb)
    }
}
