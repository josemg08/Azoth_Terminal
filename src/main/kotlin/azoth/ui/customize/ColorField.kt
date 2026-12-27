package azoth.ui.customize

import azoth.core.Hex
import azoth.core.IconColor
import azoth.ui.Chrome
import azoth.ui.Fib
import azoth.ui.Label
import azoth.ui.hexColor
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val invalid = Color(0xE7, 0x48, 0x56) // terminal bright red

internal fun swatch(hex: String): Color = hexColor(hex, Color.Transparent)
internal fun swatchArgb(text: String): Color = IconColor.parse(text)?.let { Color(it) } ?: Color.Transparent

/** The one reusable row: colour swatch, name and a validated hex field. [onChange] gets every edit, valid or not. */
@Composable
internal fun ColorField(
    name: String, text: String, isValid: (String) -> Boolean = Hex::isValid, maxLen: Int = 7,
    swatchColor: Color = swatch(text), onChange: (String) -> Unit,
) {
    val ok = isValid(text)
    val picker = LocalColorPicker.current
    val change by rememberUpdatedState(onChange)
    val focus = remember { MutableInteractionSource() }
    val focused by focus.collectIsFocusedAsState()
    Row(Modifier.fillMaxWidth().height(Fib.d34), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(Fib.d21).background(Chrome.panel).background(swatchColor).border(1.dp, if (ok) Chrome.dim else invalid)
                .pointerHoverIcon(PointerIcon.Hand)
                .clickable(enabled = picker != null) { picker?.open(PickRequest(text, isValid("#AABBCCDD")) { change(it) }) },
        )
        Spacer(Modifier.width(Fib.d8))
        Label(name, Chrome.text, 12.sp, Modifier.weight(1f))
        BasicTextField(
            value = text, onValueChange = { if (it.length <= maxLen) onChange(it) }, singleLine = true, interactionSource = focus,
            textStyle = TextStyle(color = Chrome.text, fontSize = 13.sp, fontFamily = FontFamily.Monospace),
            cursorBrush = SolidColor(Chrome.green),
            modifier = Modifier.width(Fib.d89 + Fib.d8).background(Chrome.panel)
                .border(1.dp, if (!ok) invalid else if (focused) Chrome.green else Chrome.dim)
                .padding(horizontal = Fib.d8, vertical = Fib.d5),
        )
    }
}
