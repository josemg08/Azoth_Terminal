package azoth.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindow
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberDialogState
import azoth.ui.Chrome
import azoth.ui.Fib

/** "Close pinned tab?" with Cancel / Close. Its own undecorated window, so it sits above the terminal panel. */
@Composable
fun ConfirmCloseDialog(tabTitle: String, onCancel: () -> Unit, onClose: () -> Unit) {
    DialogWindow(
        onCloseRequest = onCancel,
        state = rememberDialogState(position = WindowPosition(Alignment.Center), width = Fib.d233 + Fib.d89 + Fib.d34, height = Fib.d144 + Fib.d13),
        title = "Azoth", undecorated = true, resizable = false,
    ) {
        Column(
            Modifier.fillMaxSize().background(Chrome.black).border(1.dp, Chrome.green).padding(Fib.d21)
                .onPreviewKeyEvent { if (it.type == KeyEventType.KeyDown && it.key == Key.Escape) { onCancel(); true } else false },
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Label("Close pinned tab?", Chrome.text, 16.sp)
                Box(Modifier.height(Fib.d8))
                Label(tabTitle, Chrome.dim, 13.sp)
            }
            Row(Modifier.fillMaxSize().height(Fib.d34), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.Bottom) {
                DialogButton("Cancel", Chrome.text, Chrome.panel, onCancel)
                Box(Modifier.width(Fib.d13))
                DialogButton("Close", Chrome.text, Chrome.darkGreen, onClose)
            }
        }
    }
}

@Composable
private fun DialogButton(label: String, fg: androidx.compose.ui.graphics.Color, bg: androidx.compose.ui.graphics.Color, onClick: () -> Unit) {
    Box(
        Modifier.width(Fib.d89).height(Fib.d34 - Fib.d3).background(bg).border(1.dp, Chrome.green).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Label(label, fg, 13.sp) }
}
