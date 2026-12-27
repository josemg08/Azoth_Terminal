package azoth.tabs

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.sp
import azoth.core.TabLook
import azoth.ui.Chrome
import azoth.ui.Fib

/** The spinner colour: the tab's icon colour when it has an icon, else the green accent. */
internal fun spinnerColor(look: TabLook): Color = look.pinArgb()?.let(::Color) ?: Chrome.green

/**
 * A small turning arc (13 dp) shown while the AI works in a tab. It only exists in the tree while the tab is busy,
 * so the animation runs (and wakes the UI) only then.
 */
@Composable
internal fun TabSpinner(color: Color) {
    val turn by rememberInfiniteTransition(label = "tab spinner").animateFloat(
        initialValue = 0f, targetValue = 360f, label = "angle",
        animationSpec = infiniteRepeatable(tween(durationMillis = 987, easing = LinearEasing), RepeatMode.Restart),
    )
    Canvas(Modifier.size(Fib.d13)) {
        val w = Fib.d2.toPx()
        drawArc(color, startAngle = turn, sweepAngle = 270f, useCenter = false, topLeft = Offset(w / 2, w / 2),
            size = Size(size.width - w, size.height - w), style = Stroke(w, cap = StrokeCap.Round))
    }
}

/** The 21 dp slot at the right end of an unpinned tab: the close button, or the spinner while the tab is busy and the pointer is elsewhere. */
@Composable
internal fun TabCloseSlot(busy: Boolean, look: TabLook, bg: Color, textColor: Color, onClose: () -> Unit) {
    val x = remember { MutableInteractionSource() }
    val hovered by x.collectIsHoveredAsState()
    Box(Modifier.size(Fib.d21).hoverable(x).background(if (hovered) Chrome.darkGreen else bg).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
        if (busy && !hovered) TabSpinner(spinnerColor(look))
        else Label("x", color = if (hovered) Chrome.text else textColor, fontSize = 13.sp)
    }
}
