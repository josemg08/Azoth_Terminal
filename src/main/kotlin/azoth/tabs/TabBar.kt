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
import androidx.compose.foundation.gestures.Orientation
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.window.DialogWindow
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberDialogState
import androidx.compose.ui.graphics.toComposeImageBitmap
import azoth.colors.Hex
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
    Row(
        Modifier.fillMaxWidth().height(Fib.d34).background(Chrome.black),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f, fill = false).horizontalScroll(rememberScrollState())) {
            for (t in c.list.tabs) {
                Box {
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
                .background(if (hisHover || c.historyOpen) Chrome.darkGreen else Chrome.black).border(1.dp, Chrome.green)
                .clickable { c.historyOpen = !c.historyOpen },
            contentAlignment = Alignment.Center,
        ) { Label("HISTORY", color = Chrome.green, fontFamily = mono, fontSize = 12.sp) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TabCell(t: TabState, active: Boolean, c: TabsController, onMenu: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    val look = c.looks[t.id] ?: TabLook()
    val bg = hexColor(if (active) look.tabBackground else if (hovered) TabShade.hoverBg(look) else TabShade.inactiveBg(look))
    val textColor = hexColor(if (active) look.tabText else TabShade.inactiveText(look))
    Box(
        Modifier.width(if (t.pinned) Fib.d89 else Fib.d144).height(Fib.d34).hoverable(src).background(bg)
            .clickable { c.select(t.id) }
            .onClick(matcher = PointerMatcher.mouse(PointerButton.Secondary)) { c.select(t.id); onMenu() },
    ) {
        Row(Modifier.fillMaxWidth().height(Fib.d34).padding(horizontal = Fib.d8), verticalAlignment = Alignment.CenterVertically) {
            TabIcon(look, c)
            if (t.pinned) Label("◆ ", color = Chrome.green, fontFamily = mono, fontSize = 11.sp)
            Label(
                t.title, color = textColor, fontFamily = mono, fontSize = 13.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
            )
            if (!t.pinned) {
                val x = remember { MutableInteractionSource() }
                val xh by x.collectIsHoveredAsState()
                Box(
                    Modifier.size(Fib.d21).hoverable(x).background(if (xh) Chrome.darkGreen else bg).clickable { c.requestClose(t.id) },
                    contentAlignment = Alignment.Center,
                ) { Label("x", color = if (xh) Chrome.text else textColor, fontFamily = mono, fontSize = 13.sp) }
            }
        }
        if (active) Box(Modifier.fillMaxWidth().height(Fib.d2).background(Chrome.green).align(Alignment.BottomStart))
    }
}

private fun hexColor(hex: String): Color = Color((Hex.parse(hex) ?: 0) or (0xFF shl 24))

/** The small icon on the left of the tab name: the tab's SVG in the icon colour, fully opaque, 21 dp. Nothing when the tab has no icon. */
@Composable
private fun TabIcon(look: TabLook, c: TabsController) {
    val file = c.icons.path(look.icon) ?: return
    val argb = IconColor.opaque(IconColor.parse(look.iconColor) ?: return)
    val density = androidx.compose.ui.platform.LocalDensity.current.density
    val px = Math.ceil(21 * density.toDouble()).toInt()
    val bmp = remember(file, px, argb) { IconRaster.renderFile(file, px, argb)?.toComposeImageBitmap() } ?: return
    androidx.compose.foundation.Image(bmp, contentDescription = null, modifier = Modifier.padding(end = Fib.d5).size(Fib.d21))
}

/**
 * The right-click menu is its own undecorated window at the pointer: a popup drawn inside the main window would sit
 * under the terminal panel (a heavyweight Swing component). Closes when it loses focus or on Escape.
 */
@Composable
private fun TabMenu(t: TabState, at: java.awt.Point, c: TabsController, onDismiss: () -> Unit, onColors: () -> Unit) {
    val density = androidx.compose.ui.platform.LocalDensity.current.density
    DialogWindow(
        onCloseRequest = onDismiss,
        state = rememberDialogState(position = WindowPosition((at.x / density).dp, (at.y / density).dp), width = Fib.d233, height = Fib.d89 + Fib.d13 + Fib.d3),
        title = "Azoth menu", undecorated = true, resizable = false,
    ) {
        DisposableEffect(window) {
            val l = object : java.awt.event.WindowAdapter() { override fun windowLostFocus(e: java.awt.event.WindowEvent) { onDismiss() } }
            window.addWindowFocusListener(l)
            onDispose { window.removeWindowFocusListener(l) }
        }
        androidx.compose.foundation.layout.Column(
            Modifier.fillMaxSize().background(Chrome.black).border(1.dp, Chrome.green).padding(vertical = Fib.d3)
                .onPreviewKeyEvent { if (it.type == KeyEventType.KeyDown && it.key == Key.Escape) { onDismiss(); true } else false },
        ) {
            MenuItem(if (t.pinned) "Unpin tab" else "Pin tab") { onDismiss(); if (t.pinned) c.unpin(t.id) else c.pin(t.id) }
            MenuItem("Change colors") { onDismiss(); onColors() }
            MenuItem("Close tab") { onDismiss(); c.requestClose(t.id) }
        }
    }
}

/** "Change colors": the built-in palettes with a small preview each, then Customize. Its own window, like the tab menu. */
@Composable
private fun PaletteMenu(t: TabState, at: java.awt.Point, c: TabsController, onDismiss: () -> Unit) {
    val density = androidx.compose.ui.platform.LocalDensity.current.density
    val current = c.colorsOf(t.id).paletteName
    DialogWindow(
        onCloseRequest = onDismiss,
        state = rememberDialogState(position = WindowPosition((at.x / density).dp, (at.y / density).dp), width = Fib.d233 + Fib.d89, height = Fib.d233 + Fib.d89 + Fib.d34 + Fib.d8),
        title = "Azoth colors", undecorated = true, resizable = false,
    ) {
        DisposableEffect(window) {
            val l = object : java.awt.event.WindowAdapter() { override fun windowLostFocus(e: java.awt.event.WindowEvent) { onDismiss() } }
            window.addWindowFocusListener(l)
            onDispose { window.removeWindowFocusListener(l) }
        }
        androidx.compose.foundation.layout.Column(
            Modifier.fillMaxSize().background(Chrome.black).border(1.dp, Chrome.green).padding(vertical = Fib.d3)
                .onPreviewKeyEvent { if (it.type == KeyEventType.KeyDown && it.key == Key.Escape) { onDismiss(); true } else false },
        ) {
            for (p in Palettes.all) PaletteRow(p, selected = p.name == current) { onDismiss(); c.setPalette(t.id, p) }
            MenuItem("Customize...") { onDismiss(); c.customizing = t.id }
        }
    }
}

@Composable
private fun PaletteRow(p: Palette, selected: Boolean, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    fun col(hex: String) = Color(((Hex.parse(hex) ?: 0) or (0xFF shl 24)))
    Row(
        Modifier.fillMaxWidth().height(Fib.d34 - Fib.d3).hoverable(src)
            .background(if (hovered) Chrome.darkGreen else Chrome.black).clickable(onClick = onClick).padding(horizontal = Fib.d13),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Label(if (selected) "● " else "  ", Chrome.green, 13.sp)
        Label(p.name, Chrome.text, 13.sp, Modifier.weight(1f), fontFamily = mono)
        Row(
            Modifier.width(Fib.d89 + Fib.d13).height(Fib.d21).background(col(p.colors.background)).border(1.dp, Chrome.dim).padding(horizontal = Fib.d5),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Label("Ab", col(p.colors.foreground), 12.sp, Modifier.weight(1f))
            for (i in 1..6) Box(Modifier.padding(start = Fib.d2).size(Fib.d8).background(col(p.colors.ansi[i])))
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
