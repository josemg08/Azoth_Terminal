package azoth.colors

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.window.DialogWindow
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberDialogState
import azoth.platform.WindowTheme
import azoth.tabs.Label
import azoth.ui.Chrome
import azoth.ui.Fib

private val mono = FontFamily.Monospace
private val invalid = Color(0xE7, 0x48, 0x56) // terminal bright red

private fun swatch(hex: String): Color = Hex.parse(hex)?.let { Color(it or (0xFF shl 24)) } ?: Color.Transparent

private val mainNames = listOf("Background", "Text", "Cursor", "Selection")

/** The 20 editable values in order: background, text, cursor, selection, then ANSI 0-15. */
private fun TermColors.fields() = listOf(background, foreground, cursor, selection) + ansi
private fun TermColors.withField(i: Int, hex: String) = when (i) {
    0 -> copy(background = hex)
    1 -> copy(foreground = hex)
    2 -> copy(cursor = hex)
    3 -> copy(selection = hex)
    else -> withAnsi(i - 4, hex)
}

/**
 * Its own dark window: edit this tab's colours. Every valid hex change shows live in the terminal ([onPreview]).
 * Apply keeps them ([onApply]), Cancel puts back what the tab had ([onCancel] after a preview of the original).
 * [resetTo] is the palette "Reset to palette" returns to.
 */
@Composable
fun CustomizeScreen(
    tabTitle: String,
    initial: TermColors,
    resetTo: Palette,
    onPreview: (TermColors) -> Unit,
    onApply: (TermColors) -> Unit,
    onCancel: () -> Unit,
) {
    var committed by remember { mutableStateOf(initial) }
    val texts = remember { mutableStateListOf(*initial.fields().toTypedArray()) }
    val allValid = texts.all(Hex::isValid)
    fun cancel() { onPreview(initial); onCancel() }

    DialogWindow(
        onCloseRequest = ::cancel,
        state = rememberDialogState(position = WindowPosition(Alignment.Center), width = Fib.d233 + Fib.d233 + Fib.d144 + Fib.d13, height = Fib.d233 + Fib.d233 + Fib.d89 + Fib.d34),
        title = "Azoth - Change colors", resizable = false,
    ) {
        DisposableEffect(window) { WindowTheme.darkTitleBar(window.windowHandle); onDispose {} }
        Column(
            Modifier.fillMaxSize().background(Chrome.black).padding(Fib.d21)
                .onPreviewKeyEvent { if (it.type == KeyEventType.KeyDown && it.key == Key.Escape) { cancel(); true } else false },
        ) {
            Label("Colors for tab: $tabTitle", Chrome.text, 16.sp)
            Spacer(Modifier.height(Fib.d3))
            Label("Changes show live in the terminal. Hex as #RRGGBB.", Chrome.dim, 12.sp)
            Spacer(Modifier.height(Fib.d13))

            fun edit(i: Int, v: String) {
                texts[i] = v
                if (Hex.isValid(v)) { committed = committed.withField(i, v); onPreview(committed) }
            }
            Row(Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    SectionLabel("Main")
                    for (i in 0..1) ColorRow(mainNames[i], texts[i]) { edit(i, it) }
                }
                Spacer(Modifier.width(Fib.d21))
                Column(Modifier.weight(1f)) {
                    SectionLabel("")
                    for (i in 2..3) ColorRow(mainNames[i], texts[i]) { edit(i, it) }
                }
            }
            Spacer(Modifier.height(Fib.d8))
            SectionLabel("ANSI colors")
            Row(Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) { for (k in 0..7) ColorRow(AnsiNames.all[k], texts[4 + k]) { edit(4 + k, it) } }
                Spacer(Modifier.width(Fib.d21))
                Column(Modifier.weight(1f)) { for (k in 8..15) ColorRow(AnsiNames.all[k], texts[4 + k]) { edit(4 + k, it) } }
            }
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Button("Reset to palette") {
                    val c = resetTo.colors
                    committed = c
                    c.fields().forEachIndexed { i, v -> texts[i] = v }
                    onPreview(c)
                }
                Label("  ${resetTo.name}", Chrome.dim, 12.sp)
                Spacer(Modifier.weight(1f))
                Button("Cancel") { cancel() }
                Spacer(Modifier.width(Fib.d13))
                Button("Apply", enabled = allValid, strong = true) { onApply(committed) }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Box(Modifier.height(Fib.d21), contentAlignment = Alignment.CenterStart) { Label(text, Chrome.green, 12.sp) }
}

@Composable
private fun ColorRow(name: String, text: String, onChange: (String) -> Unit) {
    val ok = Hex.isValid(text)
    val focus = remember { MutableInteractionSource() }
    val focused by focus.collectIsFocusedAsState()
    Row(Modifier.fillMaxWidth().height(Fib.d34), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(Fib.d21).background(swatch(text)).border(1.dp, if (ok) Chrome.dim else invalid))
        Spacer(Modifier.width(Fib.d8))
        Label(name, Chrome.text, 12.sp, Modifier.weight(1f))
        BasicTextField(
            value = text, onValueChange = { if (it.length <= 7) onChange(it) }, singleLine = true, interactionSource = focus,
            textStyle = TextStyle(color = Chrome.text, fontSize = 13.sp, fontFamily = mono),
            cursorBrush = SolidColor(Chrome.green),
            modifier = Modifier.width(Fib.d89 + Fib.d8).background(Chrome.panel)
                .border(1.dp, if (!ok) invalid else if (focused) Chrome.green else Chrome.dim)
                .padding(horizontal = Fib.d8, vertical = Fib.d5),
        )
    }
}

@Composable
private fun Button(text: String, enabled: Boolean = true, strong: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier.width(if (text.length > 8) Fib.d144 else Fib.d89).height(Fib.d34 - Fib.d3)
            .background(if (strong && enabled) Chrome.darkGreen else Chrome.panel)
            .border(1.dp, if (enabled) Chrome.green else Chrome.dim)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) { Label(text, if (enabled) Chrome.text else Chrome.dim, 13.sp) }
}
