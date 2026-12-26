package azoth.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindow
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberDialogState
import azoth.ui.Chrome
import azoth.ui.Fib
import kotlinx.coroutines.delay
import java.awt.Point
import java.awt.Window
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent

/**
 * A dark, bordered, undecorated window of its own (a popup drawn inside the main window would sit under the terminal
 * panel, a heavyweight Swing component). Centred over [owner], or at the pointer [at] (screen pixels) when [owner] is
 * null. Escape calls [onClose]; so does losing focus when [dismissOnBlur] is set and returns true.
 */
@Composable
internal fun OverlayWindow(
    title: String, width: Dp, height: Dp, onClose: () -> Unit,
    owner: Window? = null, at: Point? = null, dismissOnBlur: (() -> Boolean)? = null, padding: PaddingValues = PaddingValues(),
    arrangement: Arrangement.Vertical = Arrangement.Top, content: @Composable ColumnScope.() -> Unit,
) {
    val density = LocalDensity.current.density
    val position = if (owner != null) WindowPosition(((owner.x + owner.width / 2) / density).dp - width / 2, ((owner.y + owner.height / 2) / density).dp - height / 2)
        else WindowPosition(((at?.x ?: 0) / density).dp, ((at?.y ?: 0) / density).dp)
    DialogWindow(
        onCloseRequest = onClose,
        state = rememberDialogState(position = position, width = width, height = height),
        title = title, undecorated = true, resizable = false,
    ) {
        if (owner != null) LaunchedEffect(window, owner) {      // settle exactly in the middle, after Compose has placed it
            repeat(3) {
                window.setLocation(owner.x + (owner.width - window.width) / 2, owner.y + (owner.height - window.height) / 2)
                delay(60)
            }
        }
        if (dismissOnBlur != null) DisposableEffect(window) {
            val l = object : WindowAdapter() { override fun windowLostFocus(e: WindowEvent) { if (dismissOnBlur()) onClose() } }
            window.addWindowFocusListener(l)
            onDispose { window.removeWindowFocusListener(l) }
        }
        Column(
            Modifier.fillMaxSize().background(Chrome.black).border(1.dp, Chrome.green).padding(padding)
                .onPreviewKeyEvent { if (it.type == KeyEventType.KeyDown && it.key == Key.Escape) { onClose(); true } else false },
            verticalArrangement = arrangement, content = content,
        )
    }
}

/** A menu at the pointer [at]; closes when it loses focus. */
@Composable
internal fun PopupMenu(at: Point, width: Dp, height: Dp, title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) =
    OverlayWindow(title, width, height, onDismiss, at = at, dismissOnBlur = { true }, padding = PaddingValues(vertical = Fib.d3), content = content)
