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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindow
import androidx.compose.ui.window.DialogWindowScope
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberDialogState
import azoth.ui.Chrome
import azoth.ui.Fib

/** Dialog position that starts in the middle of [owner] (the Azoth window), for a dialog of [w] x [h]. */
@Composable
fun centeredOver(owner: java.awt.Window, w: Dp, h: Dp): WindowPosition {
    val d = LocalDensity.current.density
    return WindowPosition(((owner.x + owner.width / 2) / d).dp - w / 2, ((owner.y + owner.height / 2) / d).dp - h / 2)
}

/** Settles the dialog exactly in the middle of [owner] in screen units, after Compose has placed it. */
@Composable
fun DialogWindowScope.CenterOver(owner: java.awt.Window) {
    LaunchedEffect(window, owner) {
        repeat(3) {
            window.setLocation(owner.x + (owner.width - window.width) / 2, owner.y + (owner.height - window.height) / 2)
            delay(60)
        }
    }
}

/**
 * A dark question with [cancel] and [ok] buttons. Its own undecorated window, so it sits above the terminal panel,
 * centred over [owner]. Escape cancels.
 */
@Composable
fun ConfirmDialog(
    owner: java.awt.Window, question: String, detail: String, cancel: String, ok: String, onCancel: () -> Unit, onOk: () -> Unit,
) {
    DialogWindow(
        onCloseRequest = onCancel,
        state = rememberDialogState(position = centeredOver(owner, Fib.d233 + Fib.d89 + Fib.d34, Fib.d144 + Fib.d13), width = Fib.d233 + Fib.d89 + Fib.d34, height = Fib.d144 + Fib.d13),
        title = "Azoth", undecorated = true, resizable = false,
    ) {
        CenterOver(owner)
        Column(
            Modifier.fillMaxSize().background(Chrome.black).border(1.dp, Chrome.green).padding(Fib.d21)
                .onPreviewKeyEvent { if (it.type == KeyEventType.KeyDown && it.key == Key.Escape) { onCancel(); true } else false },
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Label(question, Chrome.text, 16.sp)
                Box(Modifier.height(Fib.d8))
                Label(detail, Chrome.dim, 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Row(Modifier.fillMaxSize().height(Fib.d34), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.Bottom) {
                DialogButton(cancel, Chrome.text, Chrome.panel, onCancel)
                Box(Modifier.width(Fib.d13))
                DialogButton(ok, Chrome.text, Chrome.darkGreen, onOk, if (ok.length > 9) Fib.d144 else Fib.d89)
            }
        }
    }
}

/** "Close pinned tab?" with Cancel / Close. */
@Composable
fun ConfirmCloseDialog(owner: java.awt.Window, tabTitle: String, onCancel: () -> Unit, onClose: () -> Unit) =
    ConfirmDialog(owner, "Close pinned tab?", tabTitle, "Cancel", "Close", onCancel, onClose)

@Composable
internal fun DialogButton(label: String, fg: androidx.compose.ui.graphics.Color, bg: androidx.compose.ui.graphics.Color, onClick: () -> Unit, width: androidx.compose.ui.unit.Dp = Fib.d89) {
    Box(
        Modifier.width(width).height(Fib.d34 - Fib.d3).background(bg).border(1.dp, Chrome.green).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Label(label, fg, 13.sp) }
}
