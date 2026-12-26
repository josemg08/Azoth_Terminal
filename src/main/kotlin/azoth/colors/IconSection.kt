package azoth.colors

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import azoth.core.IconColor
import azoth.core.IconImport
import azoth.core.IconStore
import azoth.core.TabLook
import azoth.icons.IconRaster
import azoth.platform.chooseSvgFile
import azoth.tabs.Label
import azoth.ui.Chrome
import azoth.ui.Fib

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
    Box(Modifier.height(Fib.d21 + Fib.d5), contentAlignment = Alignment.CenterStart) {
        note?.let { (m, bad) -> Label(m, if (bad) invalid else Chrome.dim, 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
}
