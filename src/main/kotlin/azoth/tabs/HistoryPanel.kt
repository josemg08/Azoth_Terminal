package azoth.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindow
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberDialogState
import azoth.ui.hexColor
import azoth.core.HistoryEntry
import azoth.core.TimeAgo
import azoth.ui.Chrome
import azoth.ui.Fib


/**
 * Previous terminals, newest first. Its own window (like the tab menu), centred over [owner]. The questions it leads
 * to (open again? folder gone? clear?) are dialogs owned by [TabsController] and drawn from Main, so this window can
 * stay open under them.
 */
@Composable
fun HistoryPanel(owner: java.awt.Window, c: TabsController) {
    val onClose = { c.dialogs.historyOpen = false }
    DialogWindow(
        onCloseRequest = onClose,
        state = rememberDialogState(position = centeredOver(owner, Fib.d233 + Fib.d233 + Fib.d34 + Fib.d8, Fib.d233 + Fib.d144 + Fib.d34), width = Fib.d233 + Fib.d233 + Fib.d34 + Fib.d8, height = Fib.d233 + Fib.d144 + Fib.d34),
        title = "Azoth history", undecorated = true, resizable = false,
    ) {
        CenterOver(owner)
        DisposableEffect(window) {
            val l = object : java.awt.event.WindowAdapter() {
                override fun windowLostFocus(e: java.awt.event.WindowEvent) {
                    if (c.dialogs.reopenAsk == null && c.dialogs.missingFolder == null && !c.dialogs.clearAsk) onClose()
                }
            }
            window.addWindowFocusListener(l)
            onDispose { window.removeWindowFocusListener(l) }
        }
        Column(
            Modifier.fillMaxSize().background(Chrome.black).border(1.dp, Chrome.green)
                .onPreviewKeyEvent { if (it.type == KeyEventType.KeyDown && it.key == Key.Escape) { onClose(); true } else false },
        ) {
            Row(Modifier.fillMaxWidth().height(Fib.d34).padding(horizontal = Fib.d13), verticalAlignment = Alignment.CenterVertically) {
                Label("HISTORY", Chrome.green, 14.sp, Modifier.weight(1f))
                Label("${c.history.previous.size} previous", Chrome.dim, 12.sp)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Chrome.darkGreen))
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                if (c.history.previous.isEmpty()) {
                    Box(Modifier.fillMaxWidth().padding(Fib.d21)) { Label("No previous terminals yet. Closed tabs show up here.", Chrome.dim, 13.sp, maxLines = 2) }
                }
                val now = System.currentTimeMillis()
                for (e in c.history.previous) HistoryRow(e, now) { c.history.requestReopen(e) }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Chrome.darkGreen))
            Row(
                Modifier.fillMaxWidth().height(Fib.d55).padding(horizontal = Fib.d13),
                horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically,
            ) {
                if (c.history.previous.isNotEmpty()) {
                    DialogButton("Clear history", Chrome.text, Chrome.panel, { c.dialogs.clearAsk = true }, Fib.d144)
                    Box(Modifier.width(Fib.d13))
                }
                DialogButton("Close", Chrome.text, Chrome.darkGreen, onClose)
            }
        }
    }
}

@Composable
private fun HistoryRow(e: HistoryEntry, now: Long, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    Row(
        Modifier.fillMaxWidth().height(Fib.d55).hoverable(src).background(if (hovered) Chrome.darkGreen else Chrome.black)
            .clickable(onClick = onClick).padding(horizontal = Fib.d13),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Swatch(e)
        Box(Modifier.width(Fib.d13))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (e.pinned) Label("◆ ", Chrome.green, 12.sp)
                Label(e.title, Chrome.text, 14.sp, Modifier.weight(1f), overflow = TextOverflow.Ellipsis)
                Box(Modifier.width(Fib.d8))
                Label(TimeAgo.format(now, e.lastUsed), Chrome.dim, 12.sp)
            }
            Box(Modifier.height(Fib.d3))
            Label(e.cwd, Chrome.dim, 12.sp, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** The tab's palette in miniature: its background, a sample of its text and six of its colours. */
@Composable
private fun Swatch(e: HistoryEntry) {
    val c = e.colors
    Column(
        Modifier.width(Fib.d55).height(Fib.d34).background(hexColor(c.background)).border(1.dp, Chrome.dim).padding(horizontal = Fib.d5, vertical = Fib.d3),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Label("Ab", hexColor(c.foreground), 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(Fib.d2)) {
            for (i in 1..6) Box(Modifier.size(Fib.d5 + 1.dp).background(hexColor(c.ansi[i])))
        }
    }
}
