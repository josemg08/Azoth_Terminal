package azoth.ui.customize

import azoth.core.Hex
import azoth.core.IconColor
import azoth.core.Palette
import azoth.core.Platform
import azoth.core.TabLook
import azoth.core.TermColors
import azoth.core.fields
import azoth.core.withField
import azoth.storage.IconStore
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
 * Its own dark window: edit this tab's colours. Every valid hex change shows live in the terminal ([onPreview]).
 * Apply keeps them ([onApply]), Cancel puts back what the tab had ([onCancel] after a preview of the original).
 * The "Tab" and "Icon" sections edit the tab bar colours and the SVG icon the same way ([TabLook]); a chosen SVG is
 * copied into [icons] at once, and the files nothing uses are cleaned up later by the caller.
 * [resetTo] is the palette "Reset to palette" returns to (it also puts the tab and icon colours back to the defaults).
 */
@Composable
fun CustomizeScreen(
    platform: Platform,
    tabTitle: String,
    initial: TermColors,
    initialLook: TabLook,
    resetTo: Palette,
    icons: IconStore,
    onPreview: (TermColors, TabLook) -> Unit,
    onApply: (TermColors, TabLook) -> Unit,
    onCancel: () -> Unit,
) {
    var committed by remember { mutableStateOf(initial) }
    var look by remember { mutableStateOf(initialLook) }
    val texts = remember { mutableStateListOf(*initial.fields().toTypedArray()) }
    var tabBg by remember { mutableStateOf(initialLook.tabBackground) }
    var tabText by remember { mutableStateOf(initialLook.tabText) }
    var iconColor by remember { mutableStateOf(initialLook.iconColor) }
    var iconNote by remember { mutableStateOf<Pair<String, Boolean>?>(if (initialLook.icon != null) "Current icon" to false else null) }
    val allValid = texts.all(Hex::isValid) && Hex.isValid(tabBg) && Hex.isValid(tabText) && IconColor.isValid(iconColor)
    val picker = remember { ColorPickerHost() }
    fun cancel() { picker.dismiss(); onPreview(initial, initialLook); onCancel() }
    fun setLook(l: TabLook) { look = l; onPreview(committed, l) }
    fun edit(i: Int, v: String) {
        texts[i] = v
        if (Hex.isValid(v)) { committed = committed.withField(i, v); onPreview(committed, look) }
    }
    fun reset() {
        picker.dismiss()
        val c = resetTo.colors
        committed = c
        c.fields().forEachIndexed { i, v -> texts[i] = v }
        val d = TabLook()
        tabBg = d.tabBackground; tabText = d.tabText; iconColor = d.iconColor
        look = look.copy(tabBackground = d.tabBackground, tabText = d.tabText, iconColor = d.iconColor)
        onPreview(c, look)
    }

    DialogWindow(
        onCloseRequest = ::cancel,
        state = rememberDialogState(position = WindowPosition(Alignment.Center), width = Fib.d233 + Fib.d233 + Fib.d144 + Fib.d13, height = Fib.d233 + Fib.d233 + Fib.d89 + Fib.d34 + Fib.d144 + Fib.d5),
        title = "Azoth - Change colors", resizable = false,
    ) {
        DisposableEffect(window) { platform.darkTitleBar(window.windowHandle); onDispose {} }
        ColorPickerLayer(picker, window)
        CompositionLocalProvider(LocalColorPicker provides picker) {
            Column(
                Modifier.fillMaxSize().background(Chrome.black).padding(Fib.d21)
                    .onPreviewKeyEvent { if (it.type == KeyEventType.KeyDown && it.key == Key.Escape) { cancel(); true } else false },
            ) {
                Label("Colors for tab: $tabTitle", Chrome.text, 16.sp)
                Spacer(Modifier.height(Fib.d3))
                Label("Changes show live in the terminal. Hex as #RRGGBB.", Chrome.dim, 12.sp)
                Spacer(Modifier.height(Fib.d13))
                MainColorsSection(texts, ::edit)
                Spacer(Modifier.height(Fib.d8))
                Row(Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) { TabColorsSection(look, tabBg, tabText, { tabBg = it }, { tabText = it }, ::setLook) }
                    Spacer(Modifier.width(Fib.d21))
                    Column(Modifier.weight(1f)) { IconSection(window, icons, look, iconColor, iconNote, { iconColor = it }, { iconNote = it }, ::setLook) }
                }
                Spacer(Modifier.height(Fib.d8))
                SectionLabel("ANSI colors")
                AnsiGrid(texts, ::edit)
                Spacer(Modifier.weight(1f))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    DialogButton("Reset to palette", onClick = ::reset)
                    Label("  ${resetTo.name}", Chrome.dim, 12.sp)
                    Spacer(Modifier.weight(1f))
                    DialogButton("Cancel", onClick = ::cancel)
                    Spacer(Modifier.width(Fib.d13))
                    DialogButton("Apply", enabled = allValid, strong = true) { picker.dismiss(); onApply(committed, look) }
                }
            }
        }
    }
}
