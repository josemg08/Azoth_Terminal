package azoth.term

import azoth.core.Key
import java.awt.AlphaComposite
import java.awt.Color
import java.awt.Composite
import java.awt.Font
import java.awt.FontMetrics
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.GraphicsConfiguration
import java.awt.Image
import java.awt.Paint
import java.awt.Rectangle
import java.awt.RenderingHints
import java.awt.Shape
import java.awt.Stroke
import java.awt.font.FontRenderContext
import java.awt.font.GlyphVector
import java.awt.geom.AffineTransform
import java.awt.image.BufferedImage
import java.awt.image.BufferedImageOp
import java.awt.image.ImageObserver
import java.awt.image.RenderedImage
import java.awt.image.renderable.RenderableImage
import java.text.AttributedCharacterIterator

/**
 * JediTerm paints the panel background, then fills every text run with its own background, then draws the glyphs.
 * To put a picture *behind* the text without touching JediTerm, [TerminalPanel.paintComponent] gets this wrapper:
 * the first fill of the whole panel is followed by [behind] (the watermark), and later fills in exactly the default
 * background colour are skipped so they do not cover it. Fills in any other colour (selection, coloured and inverse
 * text) and every other call pass straight through.
 */
class WatermarkGraphics(
    private val d: Graphics2D,
    private val defaultBg: Color,
    private val panelW: Int,
    private val panelH: Int,
    private val behind: (Graphics2D) -> Unit,
    private var pending: Boolean = true,
) : Graphics2D() {
    override fun fillRect(x: Int, y: Int, w: Int, h: Int) {
        val c = d.color
        if (pending && x == 0 && y == 0 && w >= panelW && h >= panelH) {
            d.fillRect(x, y, w, h)
            pending = false
            behind(d.create() as Graphics2D)
        } else if (!pending && c.rgb == defaultBg.rgb && c.alpha == 255) {
            // default background run: keep the watermark showing
        } else d.fillRect(x, y, w, h)
    }

    override fun create(): Graphics = WatermarkGraphics(d.create() as Graphics2D, defaultBg, panelW, panelH, behind, pending)
    override fun dispose() = d.dispose()

    // ---- plain delegation below ----
    override fun draw(s: Shape?) = d.draw(s)
    override fun drawImage(img: Image?, xform: AffineTransform?, obs: ImageObserver?) = d.drawImage(img, xform, obs)
    override fun drawImage(img: BufferedImage?, op: BufferedImageOp?, x: Int, y: Int) = d.drawImage(img, op, x, y)
    override fun drawRenderedImage(img: RenderedImage?, xform: AffineTransform?) = d.drawRenderedImage(img, xform)
    override fun drawRenderableImage(img: RenderableImage?, xform: AffineTransform?) = d.drawRenderableImage(img, xform)
    override fun drawString(str: String?, x: Int, y: Int) = d.drawString(str, x, y)
    override fun drawString(str: String?, x: Float, y: Float) = d.drawString(str, x, y)
    override fun drawString(iterator: AttributedCharacterIterator?, x: Int, y: Int) = d.drawString(iterator, x, y)
    override fun drawString(iterator: AttributedCharacterIterator?, x: Float, y: Float) = d.drawString(iterator, x, y)
    override fun drawGlyphVector(g: GlyphVector?, x: Float, y: Float) = d.drawGlyphVector(g, x, y)
    override fun fill(s: Shape?) = d.fill(s)
    override fun hit(rect: Rectangle?, s: Shape?, onStroke: Boolean) = d.hit(rect, s, onStroke)
    override fun getDeviceConfiguration(): GraphicsConfiguration = d.deviceConfiguration
    override fun setComposite(comp: Composite?) = d.setComposite(comp)
    override fun setPaint(paint: Paint?) = d.setPaint(paint)
    override fun setStroke(s: Stroke?) = d.setStroke(s)
    override fun setRenderingHint(k: RenderingHints.Key?, v: Any?) = d.setRenderingHint(k, v)
    override fun getRenderingHint(k: RenderingHints.Key?): Any? = d.getRenderingHint(k)
    override fun setRenderingHints(h: MutableMap<*, *>?) = d.setRenderingHints(h)
    override fun addRenderingHints(h: MutableMap<*, *>?) = d.addRenderingHints(h)
    override fun getRenderingHints(): RenderingHints = d.renderingHints
    override fun translate(x: Int, y: Int) = d.translate(x, y)
    override fun translate(tx: Double, ty: Double) = d.translate(tx, ty)
    override fun rotate(theta: Double) = d.rotate(theta)
    override fun rotate(theta: Double, x: Double, y: Double) = d.rotate(theta, x, y)
    override fun scale(sx: Double, sy: Double) = d.scale(sx, sy)
    override fun shear(shx: Double, shy: Double) = d.shear(shx, shy)
    override fun transform(t: AffineTransform?) = d.transform(t)
    override fun setTransform(t: AffineTransform?) = d.setTransform(t)
    override fun getTransform(): AffineTransform = d.transform
    override fun getPaint(): Paint = d.paint
    override fun getComposite(): Composite = d.composite
    override fun setBackground(c: Color?) = d.setBackground(c)
    override fun getBackground(): Color = d.background
    override fun getStroke(): Stroke = d.stroke
    override fun clip(s: Shape?) = d.clip(s)
    override fun getFontRenderContext(): FontRenderContext = d.fontRenderContext
    override fun getColor(): Color = d.color
    override fun setColor(c: Color?) = d.setColor(c)
    override fun setPaintMode() = d.setPaintMode()
    override fun setXORMode(c: Color?) = d.setXORMode(c)
    override fun getFont(): Font = d.font
    override fun setFont(f: Font?) = d.setFont(f)
    override fun getFontMetrics(f: Font?): FontMetrics = d.getFontMetrics(f)
    override fun getClipBounds(): Rectangle? = d.clipBounds
    override fun clipRect(x: Int, y: Int, w: Int, h: Int) = d.clipRect(x, y, w, h)
    override fun setClip(x: Int, y: Int, w: Int, h: Int) = d.setClip(x, y, w, h)
    override fun getClip(): Shape? = d.clip
    override fun setClip(clip: Shape?) = d.setClip(clip)
    override fun copyArea(x: Int, y: Int, w: Int, h: Int, dx: Int, dy: Int) = d.copyArea(x, y, w, h, dx, dy)
    override fun drawLine(x1: Int, y1: Int, x2: Int, y2: Int) = d.drawLine(x1, y1, x2, y2)
    override fun clearRect(x: Int, y: Int, w: Int, h: Int) = d.clearRect(x, y, w, h)
    override fun drawRoundRect(x: Int, y: Int, w: Int, h: Int, aw: Int, ah: Int) = d.drawRoundRect(x, y, w, h, aw, ah)
    override fun fillRoundRect(x: Int, y: Int, w: Int, h: Int, aw: Int, ah: Int) = d.fillRoundRect(x, y, w, h, aw, ah)
    override fun drawOval(x: Int, y: Int, w: Int, h: Int) = d.drawOval(x, y, w, h)
    override fun fillOval(x: Int, y: Int, w: Int, h: Int) = d.fillOval(x, y, w, h)
    override fun drawArc(x: Int, y: Int, w: Int, h: Int, sa: Int, aa: Int) = d.drawArc(x, y, w, h, sa, aa)
    override fun fillArc(x: Int, y: Int, w: Int, h: Int, sa: Int, aa: Int) = d.fillArc(x, y, w, h, sa, aa)
    override fun drawPolyline(xs: IntArray?, ys: IntArray?, n: Int) = d.drawPolyline(xs, ys, n)
    override fun drawPolygon(xs: IntArray?, ys: IntArray?, n: Int) = d.drawPolygon(xs, ys, n)
    override fun fillPolygon(xs: IntArray?, ys: IntArray?, n: Int) = d.fillPolygon(xs, ys, n)
    override fun drawImage(img: Image?, x: Int, y: Int, obs: ImageObserver?) = d.drawImage(img, x, y, obs)
    override fun drawImage(img: Image?, x: Int, y: Int, w: Int, h: Int, obs: ImageObserver?) = d.drawImage(img, x, y, w, h, obs)
    override fun drawImage(img: Image?, x: Int, y: Int, bg: Color?, obs: ImageObserver?) = d.drawImage(img, x, y, bg, obs)
    override fun drawImage(img: Image?, x: Int, y: Int, w: Int, h: Int, bg: Color?, obs: ImageObserver?) = d.drawImage(img, x, y, w, h, bg, obs)
    override fun drawImage(img: Image?, dx1: Int, dy1: Int, dx2: Int, dy2: Int, sx1: Int, sy1: Int, sx2: Int, sy2: Int, obs: ImageObserver?) =
        d.drawImage(img, dx1, dy1, dx2, dy2, sx1, sy1, sx2, sy2, obs)
    override fun drawImage(img: Image?, dx1: Int, dy1: Int, dx2: Int, dy2: Int, sx1: Int, sy1: Int, sx2: Int, sy2: Int, bg: Color?, obs: ImageObserver?) =
        d.drawImage(img, dx1, dy1, dx2, dy2, sx1, sy1, sx2, sy2, bg, obs)
}
