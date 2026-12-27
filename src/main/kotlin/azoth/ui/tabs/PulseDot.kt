package azoth.ui.tabs

import azoth.core.Pulse
import azoth.ui.Fib
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color

/**
 * A small dot (8 dp) that fades in and out while the AI works in a tab. It only exists in the tree while the tab is busy,
 * so the animation runs (and wakes the UI) only then. The fade is read while drawing: no recomposition per frame.
 */
@Composable
internal fun PulseDot(color: Color) {
    val ms by rememberInfiniteTransition(label = "tab pulse").animateFloat(
        initialValue = 0f, targetValue = Pulse.PERIOD_MS.toFloat(), label = "time",
        animationSpec = infiniteRepeatable(tween(Pulse.PERIOD_MS.toInt(), easing = LinearEasing), RepeatMode.Restart),
    )
    Box(Modifier.size(Fib.d8).drawBehind {
        drawCircle(color, alpha = Pulse.alphaAt(ms.toLong()))
    })
}
