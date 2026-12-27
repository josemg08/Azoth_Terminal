package azoth.ui.customize

import azoth.core.ColorPick
import azoth.core.PickGeometry
import azoth.ui.Chrome
import azoth.ui.Fib
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val checkerA = Color(0xFF161616)
private val checkerB = Color(0xFF2A2A2A)

/** A dark chequerboard under translucent colours (no white anywhere). */
internal fun DrawScope.checker(cell: Float = 8f) {
    drawRect(checkerA)
    var y = 0f; var row = 0
    while (y < size.height) {
        var x = if (row % 2 == 0) 0f else cell
        while (x < size.width) { drawRect(checkerB, Offset(x, y), Size(minOf(cell, size.width - x), minOf(cell, size.height - y))); x += cell * 2 }
        y += cell; row++
    }
}

private fun DrawScope.marker(at: Offset) {
    drawCircle(Color.Black, 7f, at, style = Stroke(3f)); drawCircle(Color.White, 6f, at, style = Stroke(1.5f))
}

private fun DrawScope.bar(pos: Float) {
    drawRect(Color.Black, Offset(pos - 2f, 0f), Size(4f, size.height)); drawRect(Color.White, Offset(pos - 1f, 0f), Size(2f, size.height))
}

/** Saturation (left to right) and brightness (bottom to top) of the current hue. */
@Composable
internal fun SaturationBrightnessSquare(pick: ColorPick, height: Dp, onPick: (ColorPick) -> Unit) {
    val current by rememberUpdatedState(pick)
    val cb by rememberUpdatedState(onPick)
    Canvas(
        Modifier.fillMaxWidth().height(height).border(1.dp, Chrome.dim).pointerInput(Unit) {
            awaitEachGesture {
                fun at(p: Offset) { val (s, v) = PickGeometry.svAt(p.x, p.y, size.width.toFloat(), size.height.toFloat()); cb(current.withSv(s, v)) }
                val down = awaitFirstDown(); at(down.position); down.consume()
                drag(down.id) { at(it.position); it.consume() }
            }
        },
    ) {
        drawRect(Brush.horizontalGradient(listOf(Color.White, Color.hsv(pick.h.toFloat() % 360f, 1f, 1f))))
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
        val (x, y) = PickGeometry.pointOf(pick.s, pick.v, size.width, size.height)
        marker(Offset(x, y))
    }
}

/** A horizontal slider: [draw] paints the track, [value] 0..[max] is the thumb, [onValue] gets the dragged value. */
@Composable
private fun TrackSlider(value: Double, max: Double, onValue: (Double) -> Unit, draw: DrawScope.() -> Unit) {
    val cb by rememberUpdatedState(onValue)
    Canvas(
        Modifier.fillMaxWidth().height(Fib.d21).border(1.dp, Chrome.dim).pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(); cb(PickGeometry.sliderValue(down.position.x, size.width.toFloat(), max)); down.consume()
                drag(down.id) { cb(PickGeometry.sliderValue(it.position.x, size.width.toFloat(), max)); it.consume() }
            }
        },
    ) { draw(); bar(PickGeometry.sliderPos(value, size.width, max)) }
}

@Composable
internal fun HueSlider(pick: ColorPick, onPick: (ColorPick) -> Unit) =
    TrackSlider(pick.h, 360.0, { onPick(pick.withHue(it)) }) {
        drawRect(Brush.horizontalGradient((0..6).map { Color.hsv(it * 60f % 360f, 1f, 1f) }))
    }

@Composable
internal fun AlphaSlider(pick: ColorPick, onPick: (ColorPick) -> Unit) =
    TrackSlider(pick.a.toDouble(), 255.0, { onPick(pick.withAlpha(it.toInt())) }) {
        checker()
        val rgb = Color(pick.rgb() or (0xFF shl 24))
        drawRect(Brush.horizontalGradient(listOf(rgb.copy(alpha = 0f), rgb)))
    }

/** A swatch of [color] (with [alpha]) over the dark chequerboard, for the old / new preview. */
@Composable
internal fun PreviewSwatch(rgb: Int, alpha: Int, modifier: Modifier) {
    Canvas(modifier.background(Chrome.panel)) { checker(); drawRect(Color(rgb or (0xFF shl 24)).copy(alpha = alpha / 255f)) }
}
