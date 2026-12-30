package azoth.ui.customize

import androidx.compose.foundation.layout.ColumnScope
import azoth.app.CustomizeState
import azoth.core.Platform
import azoth.core.TabLook
import azoth.core.TermColors
import azoth.ui.Chrome
import azoth.ui.DialogButton
import azoth.ui.Fib
import azoth.ui.Label
import azoth.ui.SectionLabel
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindow
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberDialogState

/**
 * Its own dark window: edit this tab's colours. Every valid change shows live in the terminal; Apply keeps them
 * ([onApply]), Cancel puts back what the tab had ([onCancel]). The rules are in [CustomizeState]; a chosen SVG is
 * copied into the icon store at once, and the files nothing uses are cleaned up later by the caller.
 */
@Composable
fun CustomizeScreen(
    platform: Platform,
    tabTitle: String,
    state: CustomizeState,
    onApply: (TermColors, TabLook) -> Unit,
    onCancel: () -> Unit,
    onSaveTheme: () -> Boolean,
) {
    val picker = remember { ColorPickerHost() }
    fun cancel() { picker.dismiss(); state.revert(); onCancel() }
    DialogWindow(
        onCloseRequest = ::cancel,
        state = rememberDialogState(position = WindowPosition(Alignment.Center), width = Fib.d233 + Fib.d233 + Fib.d144 + Fib.d13, height = Fib.d233 + Fib.d233 + Fib.d89 + Fib.d34 + Fib.d144 + Fib.d5 + Fib.d21),
        title = "Azoth - New theme", resizable = false,
    ) {
        DisposableEffect(window) { platform.darkTitleBar(window.windowHandle); onDispose {} }
        ColorPickerLayer(picker, window)
        CompositionLocalProvider(LocalColorPicker provides picker) {
            Column(
                Modifier.fillMaxSize().background(Chrome.black).padding(Fib.d21)
                    .onPreviewKeyEvent { if (it.type == KeyEventType.KeyDown && it.key == Key.Escape) { cancel(); true } else false },
            ) {
                CustomizeFields(window, tabTitle, state) {
                    picker.dismiss()
                    if (!onSaveTheme()) state.saveError = "Could not save the theme."
                }
                Spacer(Modifier.weight(1f))
                CustomizeButtons(
                    state, onReset = { picker.dismiss(); state.reset() }, onCancel = ::cancel,
                    onApply = { picker.dismiss(); onApply(state.colors, state.look) },
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.CustomizeFields(window: java.awt.Dialog, tabTitle: String, state: CustomizeState, onSave: () -> Unit) {
    Label("New theme for tab: $tabTitle", Chrome.text, 16.sp)
    Spacer(Modifier.height(Fib.d3))
    Label("Changes show live in the terminal. Hex as #RRGGBB.", Chrome.dim, 12.sp)
    Spacer(Modifier.height(Fib.d5))
    ThemeNameRow(state, onSave)
    Spacer(Modifier.height(Fib.d13))
    MainColorsSection(state.texts, state::editColor)
    Spacer(Modifier.height(Fib.d8))
    Row(Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) { TabColorsSection(state) }
        Spacer(Modifier.width(Fib.d21))
        Column(Modifier.weight(1f)) { IconSection(window, state) }
    }
    Spacer(Modifier.height(Fib.d8))
    SectionLabel("ANSI colors")
    AnsiGrid(state.texts, state::editColor)
}

@Composable
private fun CustomizeButtons(state: CustomizeState, onReset: () -> Unit, onCancel: () -> Unit, onApply: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        DialogButton("Reset to palette", onClick = onReset)
        Label("  ${state.resetTo.name}", Chrome.dim, 12.sp)
        Spacer(Modifier.weight(1f))
        DialogButton("Cancel", onClick = onCancel)
        Spacer(Modifier.width(Fib.d13))
        DialogButton("Apply", enabled = state.isValid, strong = true, onClick = onApply)
    }
}
