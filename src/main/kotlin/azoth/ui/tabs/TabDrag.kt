package azoth.ui.tabs

import azoth.app.TabsController
import azoth.core.DragReorder
import azoth.core.TabList
import azoth.ui.Fib
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import java.awt.KeyEventDispatcher
import java.awt.KeyboardFocusManager
import java.awt.event.KeyEvent
import kotlin.math.roundToInt

/**
 * Drag-to-reorder for the tab bar (pointer handling only; the rules live in core: [DragReorder], [TabList.move]).
 * Pinned tabs stay grouped on the left and a tab moves only within its own group.
 * Cancel: Escape (read from AWT, because the terminal Swing panel owns the keyboard focus, not Compose), a right-click
 * during the drag, or pulling the pointer well away from the bar vertically.
 */
class TabDragState {
    var drag by mutableStateOf<DragReorder?>(null)
        private set
    fun start(d: DragReorder) { drag = d }
    fun update(d: DragReorder) { drag = d }
    fun end() { drag = null }
    val active get() = drag?.isDrag == true
}

/** Sideways pixels this tab is drawn away from its own slot while a drag is on. */
private fun shiftOf(i: Int, st: TabDragState, list: TabList): Float {
    val d = st.drag?.takeIf { it.isDrag } ?: return 0f
    val id = list.tabs[d.from].id
    val lo = list.dropIndex(id, 0) ?: return 0f
    val hi = list.dropIndex(id, list.tabs.size - 1) ?: return 0f
    val target = d.target.coerceIn(lo, hi)
    return when {
        i == d.from -> d.dx.coerceIn((lo - d.from) * d.width, (hi - d.from) * d.width)
        d.from < target && i in d.from + 1..target -> -d.width
        d.from > target && i in target until d.from -> d.width
        else -> 0f
    }
}

/** Wrap one tab: it follows the pointer when dragged (drawn above the rest) and the neighbours slide aside. [index] is its slot in [c]'s list. */
@Composable
fun Modifier.tabDrag(index: Int, c: TabsController, st: TabDragState): Modifier {
    val density = LocalDensity.current
    val width = with(density) { Fib.d144.toPx() }
    val threshold = with(density) { Fib.d8.toPx() }
    val away = with(density) { Fib.d55.toPx() }
    val id = c.list.tabs[index].id
    val dragging = st.drag?.from == index
    return pointerInput(id, index, width) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (!currentEvent.buttons.isPrimaryPressed) return@awaitEachGesture
            var d = DragReorder(index, width, c.list.tabs.size, threshold)
            var started = false
            var cancelled = false
            while (true) {
                val ev = awaitPointerEvent(PointerEventPass.Initial)
                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                if (cancelled) { if (!ch.pressed) break else continue }
                if (started && st.drag == null) cancelled = true                          // Escape came in
                if (ev.buttons.isSecondaryPressed || ch.position.y < -away || ch.position.y > away + Fib.d34.toPx()) cancelled = true
                if (cancelled) { st.end(); if (started) ch.consume(); if (!ch.pressed) break else continue }
                d = d.moved(ch.position.x - down.position.x)
                if (!ch.pressed) { if (started) { ch.consume(); d.drop()?.let { c.move(id, it) } }; st.end(); break }
                if (d.isDrag) { started = true; ch.consume(); st.update(d) }                // consumed: no click on release
            }
            st.end()
        }
    }.layout { m, cs ->
        val p = m.measure(cs)
        layout(p.width, p.height) { p.place(IntOffset(shiftOf(index, st, c.list).roundToInt(), 0)) }
    }.zIndex(if (dragging && st.active) 1f else 0f)
}

/** While a drag is on, Escape cancels it. Put once in the tab bar. */
@Composable
fun EscapeCancelsDrag(st: TabDragState) {
    val on = st.active
    DisposableEffect(on) {
        val kfm = KeyboardFocusManager.getCurrentKeyboardFocusManager()
        val dispatcher = KeyEventDispatcher { e -> if (e.id == KeyEvent.KEY_PRESSED && e.keyCode == KeyEvent.VK_ESCAPE) { st.end(); true } else false }
        if (on) kfm.addKeyEventDispatcher(dispatcher)
        onDispose { kfm.removeKeyEventDispatcher(dispatcher) }
    }
}
