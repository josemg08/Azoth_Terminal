package azoth.ui.customize

import androidx.compose.foundation.layout.ColumnScope
import azoth.app.PickerState
import azoth.ui.Chrome
import azoth.ui.DialogButton
import azoth.ui.Fib
import azoth.ui.OverlayWindow
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.awt.Window

/**
 * The colour picker popup, one for every colour square. Every change goes to [onChange] as hex text at once (live
 * preview); [onOk] keeps it and [onCancel] is for the caller to put [initial] back. Alpha only when [allowAlpha].
 */
@Composable
internal fun ColorPickerDialog(
    owner: Window, initial: String, allowAlpha: Boolean, onChange: (String) -> Unit, onOk: () -> Unit, onCancel: () -> Unit,
) {
    val state = remember { PickerState(initial, allowAlpha, onChange) }
    OverlayWindow(
        "Azoth - Pick a color", Fib.d233 + Fib.d34, Fib.d233 + Fib.d89 - if (allowAlpha) 0.dp else Fib.d21 + Fib.d8, onCancel, owner = owner,
        padding = PaddingValues(Fib.d13),
    ) {
        Column(
            Modifier.fillMaxSize().onPreviewKeyEvent { if (it.type == KeyEventType.KeyDown && it.key == Key.Enter && state.hexOk) { onOk(); true } else false },
            verticalArrangement = Arrangement.spacedBy(Fib.d8),
        ) {
            SaturationBrightnessSquare(state.pick, Fib.d144, state::set)
            HueSlider(state.pick, state::set)
            if (allowAlpha) AlphaSlider(state.pick, state::set)
            PreviewAndHex(state)
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                DialogButton("Cancel", onClick = onCancel)
                Spacer(Modifier.width(Fib.d13))
                DialogButton("OK", enabled = state.hexOk, strong = true, onClick = onOk)
            }
        }
    }
}

/** The old and new colour side by side, then the hex field (focused when the picker opens). */
@Composable
private fun ColumnScope.PreviewAndHex(state: PickerState) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        PreviewSwatch(state.start.rgb(), state.start.a.takeIf { state.allowAlpha } ?: 255, Modifier.size(Fib.d34, Fib.d21).border(1.dp, Chrome.dim))
        PreviewSwatch(state.pick.rgb(), state.pick.a.takeIf { state.allowAlpha } ?: 255, Modifier.size(Fib.d34, Fib.d21).border(1.dp, Chrome.green))
        Spacer(Modifier.weight(1f))
        BasicTextField(
            value = state.hex, onValueChange = state::type, singleLine = true,
            textStyle = TextStyle(color = Chrome.text, fontSize = 13.sp, fontFamily = FontFamily.Monospace), cursorBrush = SolidColor(Chrome.green),
            modifier = Modifier.width(Fib.d89 + Fib.d8).focusRequester(focus).background(Chrome.panel)
                .border(1.dp, if (state.hexOk) Chrome.green else invalid).padding(horizontal = Fib.d8, vertical = Fib.d5),
        )
    }
}
