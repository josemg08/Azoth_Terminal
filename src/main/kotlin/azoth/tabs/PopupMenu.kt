package azoth.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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

/**
 * A menu in its own undecorated window at the pointer [at] (screen pixels): a popup drawn inside the main window would
 * sit under the terminal panel (a heavyweight Swing component). Closes when it loses focus or on Escape.
 */
@Composable
internal fun PopupMenu(at: java.awt.Point, width: Dp, height: Dp, title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val density = LocalDensity.current.density
    DialogWindow(
        onCloseRequest = onDismiss,
        state = rememberDialogState(position = WindowPosition((at.x / density).dp, (at.y / density).dp), width = width, height = height),
        title = title, undecorated = true, resizable = false,
    ) {
        DisposableEffect(window) {
            val l = object : java.awt.event.WindowAdapter() { override fun windowLostFocus(e: java.awt.event.WindowEvent) { onDismiss() } }
            window.addWindowFocusListener(l)
            onDispose { window.removeWindowFocusListener(l) }
        }
        Column(
            Modifier.fillMaxSize().background(Chrome.black).border(1.dp, Chrome.green).padding(vertical = Fib.d3)
                .onPreviewKeyEvent { if (it.type == KeyEventType.KeyDown && it.key == Key.Escape) { onDismiss(); true } else false },
            content = content,
        )
    }
}
