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
import azoth.core.IconColor
import azoth.core.IconRules
import azoth.core.IconStore
import azoth.core.SvgCheck
import azoth.core.TabLook
import azoth.icons.IconRaster
import azoth.platform.WindowTheme
import azoth.tabs.Label
import azoth.ui.Chrome
import azoth.ui.Fib

private val mono = FontFamily.Monospace
private val invalid = Color(0xE7, 0x48, 0x56) // terminal bright red

private fun swatch(hex: String): Color = Hex.parse(hex)?.let { Color(it or (0xFF shl 24)) } ?: Color.Transparent
private fun swatchArgb(text: String): Color = IconColor.parse(text)?.let { Color(it) } ?: Color.Transparent

/** The native file dialog (Windows draws it in the system theme, so it may look light), filtered to .svg. */
private fun chooseSvgFile(owner: java.awt.Dialog): java.nio.file.Path? {
    val dlg = java.awt.FileDialog(owner, "Choose SVG icon", java.awt.FileDialog.LOAD)
    dlg.file = "*.svg"
    dlg.setFilenameFilter { _, n -> n.endsWith(".svg", ignoreCase = true) }
    dlg.isVisible = true
    val name = dlg.file ?: return null
    return java.nio.file.Path.of(dlg.directory ?: "", name)
}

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
 * The "Tab" and "Icon" sections edit the tab bar colours and the SVG icon the same way ([TabLook]); a chosen SVG is
 * copied into [icons] at once, and the files nothing uses are cleaned up later by the caller.
 * [resetTo] is the palette "Reset to palette" returns to (it also puts the tab and icon colours back to the defaults).
 */
@Composable
fun CustomizeScreen(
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
    fun cancel() { onPreview(initial, initialLook); onCancel() }
    fun setLook(l: TabLook) { look = l; onPreview(committed, l) }

    DialogWindow(
        onCloseRequest = ::cancel,
        state = rememberDialogState(position = WindowPosition(Alignment.Center), width = Fib.d233 + Fib.d233 + Fib.d144 + Fib.d13, height = Fib.d233 + Fib.d233 + Fib.d89 + Fib.d34 + Fib.d144 + Fib.d5),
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
                if (Hex.isValid(v)) { committed = committed.withField(i, v); onPreview(committed, look) }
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
            Row(Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    SectionLabel("Tab")
                    ColorRow("Tab background", tabBg, Hex::isValid, 7, swatch(tabBg)) { tabBg = it; if (Hex.isValid(it)) setLook(look.copy(tabBackground = it)) }
                    ColorRow("Tab text", tabText, Hex::isValid, 7, swatch(tabText)) { tabText = it; if (Hex.isValid(it)) setLook(look.copy(tabText = it)) }
                }
                Spacer(Modifier.width(Fib.d21))
                Column(Modifier.weight(1f)) {
                    SectionLabel("Icon")
                    ColorRow("Icon color", iconColor, IconColor::isValid, 9, swatchArgb(iconColor)) { iconColor = it; if (IconColor.isValid(it)) setLook(look.copy(iconColor = it)) }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Button("Choose SVG...", width = Fib.d144) {
                            val path = chooseSvgFile(window) ?: return@Button
                            iconNote = importIcon(path, icons)?.let { r ->
                                r.error?.let { it to true } ?: run { setLook(look.copy(icon = r.name)); path.fileName.toString() to false }
                            }
                        }
                        Spacer(Modifier.width(Fib.d8))
                        Button("Remove icon", enabled = look.icon != null, width = Fib.d89 + Fib.d21) { setLook(look.copy(icon = null)); iconNote = null }
                    }
                    Box(Modifier.height(Fib.d21 + Fib.d5), contentAlignment = Alignment.CenterStart) {
                        iconNote?.let { (m, bad) -> Label(m, if (bad) invalid else Chrome.dim, 12.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) }
                    }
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
                    val d = TabLook()
                    tabBg = d.tabBackground; tabText = d.tabText; iconColor = d.iconColor
                    look = look.copy(tabBackground = d.tabBackground, tabText = d.tabText, iconColor = d.iconColor)
                    onPreview(c, look)
                }
                Label("  ${resetTo.name}", Chrome.dim, 12.sp)
                Spacer(Modifier.weight(1f))
                Button("Cancel") { cancel() }
                Spacer(Modifier.width(Fib.d13))
                Button("Apply", enabled = allValid, strong = true) { onApply(committed, look) }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Box(Modifier.height(Fib.d21), contentAlignment = Alignment.CenterStart) { Label(text, Chrome.green, 12.sp) }
}

@Composable
private fun ColorRow(
    name: String, text: String, isValid: (String) -> Boolean = Hex::isValid, maxLen: Int = 7,
    swatchColor: Color = swatch(text), onChange: (String) -> Unit,
) {
    val ok = isValid(text)
    val focus = remember { MutableInteractionSource() }
    val focused by focus.collectIsFocusedAsState()
    Row(Modifier.fillMaxWidth().height(Fib.d34), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(Fib.d21).background(Chrome.panel).background(swatchColor).border(1.dp, if (ok) Chrome.dim else invalid))
        Spacer(Modifier.width(Fib.d8))
        Label(name, Chrome.text, 12.sp, Modifier.weight(1f))
        BasicTextField(
            value = text, onValueChange = { if (it.length <= maxLen) onChange(it) }, singleLine = true, interactionSource = focus,
            textStyle = TextStyle(color = Chrome.text, fontSize = 13.sp, fontFamily = mono),
            cursorBrush = SolidColor(Chrome.green),
            modifier = Modifier.width(Fib.d89 + Fib.d8).background(Chrome.panel)
                .border(1.dp, if (!ok) invalid else if (focused) Chrome.green else Chrome.dim)
                .padding(horizontal = Fib.d8, vertical = Fib.d5),
        )
    }
}

@Composable
private fun Button(text: String, enabled: Boolean = true, strong: Boolean = false, width: androidx.compose.ui.unit.Dp? = null, onClick: () -> Unit) {
    Box(
        Modifier.width(width ?: if (text.length > 8) Fib.d144 else Fib.d89).height(Fib.d34 - Fib.d3)
            .background(if (strong && enabled) Chrome.darkGreen else Chrome.panel)
            .border(1.dp, if (enabled) Chrome.green else Chrome.dim)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) { Label(text, if (enabled) Chrome.text else Chrome.dim, 13.sp) }
}

private class ImportResult(val name: String?, val error: String?)

/** Check the chosen file (.svg, size, content, drawable) and copy it into the icon store. Never runs or fetches anything from it. */
private fun importIcon(path: java.nio.file.Path, icons: IconStore): ImportResult {
    fun bad(m: String) = ImportResult(null, m)
    val size = runCatching { java.nio.file.Files.size(path) }.getOrElse { return bad("Cannot read the file.") }
    IconRules.checkFile(path.fileName.toString(), size)?.let { return bad(it) }
    val bytes = runCatching { java.nio.file.Files.readAllBytes(path) }.getOrElse { return bad("Cannot read the file.") }
    SvgCheck.check(bytes)?.let { return bad(it) }
    if (!IconRaster.parses(bytes)) return bad("Not a valid SVG (nothing visible to draw).")
    return runCatching { ImportResult(icons.add(bytes), null) }.getOrElse { bad("Cannot save the icon (disk full?).") }
}
