package azoth.ui.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import azoth.app.TabsController
import azoth.ui.Chrome
import azoth.ui.Fib
import azoth.ui.Label

/** The top row: the tabs, the "+" button and HISTORY. */
@Composable
fun TabBar(c: TabsController) {
    Row(
        Modifier.fillMaxWidth().height(Fib.d34).background(Chrome.black),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f, fill = false).horizontalScroll(rememberScrollState())) { TabStrip(c) }
        NewTabButton(c)
        HistoryButton(c)
    }
}

/** The tabs themselves, with drag to reorder and their right-click menus. */
@Composable
private fun TabStrip(c: TabsController) {
    var menuFor by remember { mutableStateOf<Int?>(null) }
    var menuAt by remember { mutableStateOf(java.awt.Point()) }
    var paletteFor by remember { mutableStateOf<Int?>(null) }
    val drag = remember { TabDragState() }
    EscapeCancelsDrag(drag)
    for ((i, t) in c.list.tabs.withIndex()) {
        Box(Modifier.tabDrag(i, c, drag)) {
            TabCell(t, active = t.id == c.list.activeId, c = c, onMenu = { menuAt = java.awt.MouseInfo.getPointerInfo().location; menuFor = t.id })
            if (menuFor == t.id) TabMenu(t, menuAt, c, onDismiss = { menuFor = null }, onColors = { paletteFor = t.id })
            if (paletteFor == t.id) PaletteMenu(t, menuAt, c, onDismiss = { paletteFor = null })
        }
    }
}

@Composable
private fun NewTabButton(c: TabsController) {
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    Box(
        Modifier.padding(horizontal = Fib.d5).size(Fib.d34 - Fib.d5).hoverable(src)
            .background(if (hovered) Chrome.hover else Chrome.black).clickable { c.newTab() },
        contentAlignment = Alignment.Center,
    ) { Label("+", color = Chrome.green, fontSize = 18.sp) }
}

@Composable
private fun HistoryButton(c: TabsController) {
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    Box(
        Modifier.padding(end = Fib.d5).height(Fib.d34 - Fib.d8).width(Fib.d89 - Fib.d13).hoverable(src)
            .background(if (hovered || c.dialogs.historyOpen) Chrome.darkGreen else Chrome.black).border(1.dp, Chrome.green)
            .clickable { c.dialogs.historyOpen = !c.dialogs.historyOpen },
        contentAlignment = Alignment.Center,
    ) { Label("HISTORY", color = Chrome.green, fontSize = 12.sp) }
}
