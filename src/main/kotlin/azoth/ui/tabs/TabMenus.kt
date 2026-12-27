package azoth.ui.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.onClick
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import azoth.app.TabsController
import azoth.core.Palette
import azoth.core.Palettes
import azoth.core.TabState
import azoth.ui.Chrome
import azoth.ui.Fib
import azoth.ui.Label
import azoth.ui.PopupMenu
import azoth.ui.hexColor

private val mono = FontFamily.Monospace

@Composable
internal fun TabMenu(t: TabState, at: java.awt.Point, c: TabsController, onDismiss: () -> Unit, onColors: () -> Unit) =
    PopupMenu(at, Fib.d233, Fib.d89 + Fib.d34 + Fib.d13, "Azoth menu", onDismiss) {
        MenuItem(if (t.pinned) "Unpin tab" else "Pin tab") { onDismiss(); if (t.pinned) c.unpin(t.id) else c.pin(t.id) }
        MenuItem("Duplicate tab") { onDismiss(); c.duplicate(t.id) }
        MenuItem("Change colors") { onDismiss(); onColors() }
        MenuItem("Close tab") { onDismiss(); c.requestClose(t.id) }
    }

/** "Change colors": the built-in palettes with a small preview each, then Customize. */
@Composable
internal fun PaletteMenu(t: TabState, at: java.awt.Point, c: TabsController, onDismiss: () -> Unit) {
    val current = c.look.colorsOf(t.id).paletteName
    PopupMenu(at, Fib.d233 + Fib.d89, Fib.d233 + Fib.d89 + Fib.d34 + Fib.d8, "Azoth colors", onDismiss) {
        for (p in Palettes.all) PaletteRow(p, selected = p.name == current) { onDismiss(); c.look.setPalette(t.id, p) }
        MenuItem("Customize...") { onDismiss(); c.dialogs.customizing = t.id }
    }
}

@Composable
private fun PaletteRow(p: Palette, selected: Boolean, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    Row(
        Modifier.fillMaxWidth().height(Fib.d34 - Fib.d3).hoverable(src)
            .background(if (hovered) Chrome.darkGreen else Chrome.black).clickable(onClick = onClick).padding(horizontal = Fib.d13),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Label(if (selected) "● " else "  ", Chrome.green, 13.sp)
        Label(p.name, Chrome.text, 13.sp, Modifier.weight(1f), fontFamily = mono)
        Row(
            Modifier.width(Fib.d89 + Fib.d13).height(Fib.d21).background(hexColor(p.colors.background)).border(1.dp, Chrome.dim).padding(horizontal = Fib.d5),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Label("Ab", hexColor(p.colors.foreground), 12.sp, Modifier.weight(1f))
            for (i in 1..6) Box(Modifier.padding(start = Fib.d2).size(Fib.d8).background(hexColor(p.colors.ansi[i])))
        }
    }
}

@Composable
private fun MenuItem(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    Box(
        Modifier.fillMaxWidth().height(Fib.d34 - Fib.d3).hoverable(src)
            .background(if (hovered && enabled) Chrome.darkGreen else Chrome.black)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = Fib.d13),
        contentAlignment = Alignment.CenterStart,
    ) { Label(label, color = if (enabled) Chrome.text else Chrome.dim.copy(alpha = 0.6f), fontFamily = mono, fontSize = 13.sp) }
}
