package azoth.ui.customize

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import java.awt.Window

/** What a colour square asks for: [initial] is the field's text now, [onChange] writes the field (live). */
internal class PickRequest(val initial: String, val allowAlpha: Boolean, val onChange: (String) -> Unit)

/** Holds the one open picker: opening another cancels the first (its field gets its old colour back). */
internal class ColorPickerHost {
    var request by mutableStateOf<PickRequest?>(null)
        private set

    fun open(r: PickRequest) { cancel(); request = r }
    fun cancel() { request?.let { it.onChange(it.initial) }; request = null }
    /** Closes without touching any field (the window is resetting or closing). */
    fun dismiss() { request = null }
    fun ok() { request = null }
}

/** The host of the Customize window; the colour squares find it here. Null outside Customize (squares do nothing). */
internal val LocalColorPicker = staticCompositionLocalOf<ColorPickerHost?> { null }

/** Shows the picker for the open request, centred over [owner]. */
@Composable
internal fun ColorPickerLayer(host: ColorPickerHost, owner: Window) {
    host.request?.let { r ->
        key(r) { ColorPickerDialog(owner, r.initial, r.allowAlpha, r.onChange, host::ok, host::cancel) }
    }
}
