package azoth.ui.customize

import azoth.app.CustomizeState
import azoth.icons.BundledIcon
import azoth.core.IconColor
import azoth.icons.BundledIcons
import azoth.icons.IconRaster
import azoth.ui.Chrome
import azoth.ui.DialogButton
import azoth.ui.Fib
import azoth.ui.Label
import azoth.ui.SectionLabel
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp

/** The "Icon" column: colour, choose or remove the SVG. */
@Composable
internal fun IconSection(window: java.awt.Dialog, state: CustomizeState) {
    SectionLabel("Icon")
    ColorField("Icon color", state.iconColor, IconColor::isValid, 9, swatchArgb(state.iconColor), state::editIconColor)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        DialogButton("Choose SVG...", width = Fib.d144) { chooseSvgFile(window)?.let(state::chooseIcon) }
        Spacer(Modifier.width(Fib.d8))
        DialogButton("Remove icon", enabled = state.look.icon != null, width = Fib.d89 + Fib.d21, onClick = state::removeIcon)
    }
    Spacer(Modifier.height(Fib.d5))
    BundledIcons.all.forEach { BundledIconRow(it, state) }
    Box(Modifier.height(Fib.d21 + Fib.d5), contentAlignment = Alignment.CenterStart) {
        state.iconNote?.let { Label(it.text, if (it.isError) invalid else Chrome.dim, 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
}

@Composable
private fun BundledIconRow(icon: BundledIcon, state: CustomizeState) {
    val bytes = remember(icon) { icon.bytes() }
    val argb = IconColor.opaque(IconColor.parse(state.iconColor) ?: 0x6EE86A)
    val preview = remember(bytes, argb) { bytes?.let { IconRaster.render(it, 55, argb)?.toComposeImageBitmap() } }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        preview?.let { Image(it, contentDescription = icon.title, modifier = Modifier.size(Fib.d34)) }
        Spacer(Modifier.width(Fib.d8))
        DialogButton(icon.title, enabled = bytes != null, width = Fib.d144) { bytes?.let { state.chooseBundledIcon(icon.title, it) } }
    }
}
