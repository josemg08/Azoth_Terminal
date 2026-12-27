package azoth.ui.customize

import azoth.core.IconColor
import azoth.core.TabLook
import azoth.icons.BundledIcons
import azoth.icons.IconRaster
import azoth.storage.IconImport
import azoth.storage.IconStore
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

/** The "Icon" column: colour, choose or remove the SVG. [note] is a message plus whether it is an error. */
@Composable
internal fun IconSection(
    window: java.awt.Dialog, icons: IconStore, look: TabLook, iconColor: String, note: Pair<String, Boolean>?,
    onIconColor: (String) -> Unit, onNote: (Pair<String, Boolean>?) -> Unit, onLook: (TabLook) -> Unit,
) {
    SectionLabel("Icon")
    ColorField("Icon color", iconColor, IconColor::isValid, 9, swatchArgb(iconColor)) { onIconColor(it); if (IconColor.isValid(it)) onLook(look.copy(iconColor = it)) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        DialogButton("Choose SVG...", width = Fib.d144) {
            val path = chooseSvgFile(window) ?: return@DialogButton
            onNote(IconImport.import(path, icons, IconRaster::parses).let { r ->
                r.error?.let { it to true } ?: run { onLook(look.copy(icon = r.name)); path.fileName.toString() to false }
            })
        }
        Spacer(Modifier.width(Fib.d8))
        DialogButton("Remove icon", enabled = look.icon != null, width = Fib.d89 + Fib.d21) { onLook(look.copy(icon = null)); onNote(null) }
    }
    Spacer(Modifier.height(Fib.d5))
    BundledIcons.all.forEach { icon ->
        val bytes = remember(icon) { icon.bytes() }
        val argb = IconColor.opaque(IconColor.parse(iconColor) ?: 0x6EE86A)
        val preview = remember(bytes, argb) { bytes?.let { IconRaster.render(it, 55, argb)?.toComposeImageBitmap() } }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            preview?.let { Image(it, contentDescription = icon.title, modifier = Modifier.size(Fib.d34)) }
            Spacer(Modifier.width(Fib.d8))
            DialogButton(icon.title, enabled = bytes != null, width = Fib.d144) {
                val r = bytes?.let { IconImport.importBytes(it, icons, IconRaster::parses) } ?: return@DialogButton
                onNote(r.error?.let { it to true } ?: run { onLook(look.copy(icon = r.name)); icon.title to false })
            }
        }
    }
    Box(Modifier.height(Fib.d21 + Fib.d5), contentAlignment = Alignment.CenterStart) {
        note?.let { (m, bad) -> Label(m, if (bad) invalid else Chrome.dim, 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
}
