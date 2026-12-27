package azoth.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import azoth.core.ColorPick

/**
 * The colour picker's state: the picked colour and the hex text, kept in step. [initial] is the field's text when it
 * opened (invalid text starts from black); every change goes to [onChange] as hex text at once.
 */
class PickerState(initial: String, val allowAlpha: Boolean, private val onChange: (String) -> Unit) {
    val start = ColorPick.fromText(initial, allowAlpha) ?: ColorPick(0.0, 0.0, 0.0)
    var pick by mutableStateOf(start)
        private set
    var hex by mutableStateOf(start.toText(allowAlpha))
        private set

    val hexOk: Boolean get() = ColorPick.fromText(hex, allowAlpha) != null

    /** A colour picked with the square or a slider. */
    fun set(p: ColorPick) { pick = p; hex = p.toText(allowAlpha); onChange(hex) }

    /** Text typed in the hex field: kept as typed, applied once it is a colour. */
    fun type(t: String) {
        if (t.length > (if (allowAlpha) 9 else 7)) return
        hex = t
        ColorPick.fromText(t, allowAlpha, pick)?.let { pick = it; onChange(it.toText(allowAlpha)) }
    }
}
