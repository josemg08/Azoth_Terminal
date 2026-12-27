package azoth.tabs

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.onClick
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.foundation.PointerMatcher
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.toComposeImageBitmap
import azoth.ui.hexColor
import azoth.core.IconColor
import azoth.core.TabLook
import azoth.core.TabShade
import azoth.icons.IconRaster
import azoth.colors.Palette
import azoth.colors.Palettes
import azoth.core.TabState
import azoth.ui.Chrome
import azoth.ui.Fib

private val mono = FontFamily.Monospace

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TabBar(c: TabsController) {
    var menuFor by remember { mutableStateOf<Int?>(null) }
    var menuAt by remember { mutableStateOf(java.awt.Point()) }
    var paletteFor by remember { mutableStateOf<Int?>(null) }
    val drag = remember { TabDragState() }
    EscapeCancelsDrag(drag)
    Row(
        Modifier.fillMaxWidth().height(Fib.d34).background(Chrome.black),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f, fill = false).horizontalScroll(rememberScrollState())) {
            for ((i, t) in c.list.tabs.withIndex()) {
                Box(Modifier.tabDrag(i, c, drag)) {
                    TabCell(t, active = t.id == c.list.activeId, c = c, onMenu = { menuAt = java.awt.MouseInfo.getPointerInfo().location; menuFor = t.id })
                    if (menuFor == t.id) TabMenu(t, menuAt, c, onDismiss = { menuFor = null }, onColors = { paletteFor = t.id })
                    if (paletteFor == t.id) PaletteMenu(t, menuAt, c, onDismiss = { paletteFor = null })
                }
            }
        }
        val add = remember { MutableInteractionSource() }
        val hovered by add.collectIsHoveredAsState()
        Box(
            Modifier.padding(horizontal = Fib.d5).size(Fib.d34 - Fib.d5).hoverable(add)
                .background(if (hovered) Chrome.hover else Chrome.black).clickable { c.newTab() },
            contentAlignment = Alignment.Center,
        ) { Label("+", color = Chrome.green, fontSize = 18.sp) }
        val his = remember { MutableInteractionSource() }
        val hisHover by his.collectIsHoveredAsState()
        Box(
            Modifier.padding(end = Fib.d5).height(Fib.d34 - Fib.d8).width(Fib.d89 - Fib.d13).hoverable(his)
                .background(if (hisHover || c.dialogs.historyOpen) Chrome.darkGreen else Chrome.black).border(1.dp, Chrome.green)
                .clickable { c.dialogs.historyOpen = !c.dialogs.historyOpen },
            contentAlignment = Alignment.Center,
        ) { Label("HISTORY", color = Chrome.green, fontFamily = mono, fontSize = 12.sp) }
    }
}

@Composable
private fun TabMenu(t: TabState, at: java.awt.Point, c: TabsController, onDismiss: () -> Unit, onColors: () -> Unit) =
    PopupMenu(at, Fib.d233, Fib.d89 + Fib.d34 + Fib.d13, "Azoth menu", onDismiss) {
        MenuItem(if (t.pinned) "Unpin tab" else "Pin tab") { onDismiss(); if (t.pinned) c.unpin(t.id) else c.pin(t.id) }
        MenuItem("Duplicate tab") { onDismiss(); c.duplicate(t.id) }
        MenuItem("Change colors") { onDismiss(); onColors() }
        MenuItem("Close tab") { onDismiss(); c.requestClose(t.id) }
    }

/** "Change colors": the built-in palettes with a small preview each, then Customize. */
@Composable
private fun PaletteMenu(t: TabState, at: java.awt.Point, c: TabsController, onDismiss: () -> Unit) {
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

@Composable
internal fun Label(
    text: String, color: Color, fontSize: TextUnit, modifier: Modifier = Modifier,
    maxLines: Int = 1, overflow: TextOverflow = TextOverflow.Clip, fontFamily: FontFamily = mono,
) = BasicText(text, modifier, TextStyle(color = color, fontSize = fontSize, fontFamily = fontFamily), overflow = overflow, maxLines = maxLines)
