package azoth.ui.tabs

import azoth.app.TabsController
import azoth.core.IconColor
import azoth.core.TabLook
import azoth.core.TabShade
import azoth.core.TabSlots
import azoth.core.TabState
import azoth.icons.IconRaster
import azoth.ui.Chrome
import azoth.ui.Fib
import azoth.ui.Label
import azoth.ui.hexColor
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.PointerMatcher
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.onClick
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp

/** One tab: icon, pin, name (shortened first when space is short), the busy dot, then the close X. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TabCell(t: TabState, active: Boolean, c: TabsController, onMenu: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    val look = c.look.looks[t.id] ?: TabLook()
    val slots = TabSlots.of(t.pinned, busy = t.id in c.busy)
    val bg = hexColor(if (active) look.tabBackground else if (hovered) TabShade.hoverBg(look) else TabShade.inactiveBg(look))
    val textColor = hexColor(if (active) look.tabText else TabShade.inactiveText(look))
    Box(
        Modifier.width(Fib.d144).height(Fib.d34).hoverable(src).background(bg)
            .clickable { c.select(t.id) }
            .onClick(matcher = PointerMatcher.mouse(PointerButton.Secondary)) { c.select(t.id); onMenu() },
    ) {
        Row(Modifier.fillMaxWidth().height(Fib.d34).padding(horizontal = Fib.d8), verticalAlignment = Alignment.CenterVertically) {
            TabIcon(look, c)
            if (slots.pin) Label("◆ ", color = look.pinArgb()?.let(::Color) ?: Chrome.green, fontSize = 11.sp)
            Label(t.title, color = textColor, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (slots.dot) { Spacer(Modifier.width(Fib.d5)); PulseDot(textColor); Spacer(Modifier.width(Fib.d5)) }
            if (slots.close) CloseX(bg, textColor) { c.requestClose(t.id) }
        }
        if (active) Box(Modifier.fillMaxWidth().height(Fib.d2).background(Chrome.green).align(Alignment.BottomStart))
    }
}

@Composable
private fun CloseX(bg: Color, textColor: Color, onClose: () -> Unit) {
    val x = remember { MutableInteractionSource() }
    val hovered by x.collectIsHoveredAsState()
    Box(
        Modifier.size(Fib.d21).hoverable(x).background(if (hovered) Chrome.darkGreen else bg).clickable(onClick = onClose),
        contentAlignment = Alignment.Center,
    ) { Label("x", color = if (hovered) Chrome.text else textColor, fontSize = 13.sp) }
}

/** The small icon on the left of the tab name: the tab's SVG in the icon colour, fully opaque, 21 dp. Nothing when the tab has no icon. */
@Composable
private fun TabIcon(look: TabLook, c: TabsController) {
    val file = c.look.icons.path(look.icon) ?: return
    val argb = IconColor.opaque(IconColor.parse(look.iconColor) ?: return)
    val density = androidx.compose.ui.platform.LocalDensity.current.density
    val px = Math.ceil(21 * density.toDouble()).toInt()
    val bmp = remember(file, px, argb) { IconRaster.renderFile(file, px, argb)?.toComposeImageBitmap() } ?: return
    androidx.compose.foundation.Image(bmp, contentDescription = null, modifier = Modifier.padding(end = Fib.d5).size(Fib.d21))
}
