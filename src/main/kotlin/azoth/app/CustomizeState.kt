package azoth.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import azoth.core.Hex
import azoth.core.IconColor
import azoth.core.Palette
import azoth.core.TabLook
import azoth.core.ThemeName
import azoth.core.TermColors
import azoth.core.fields
import azoth.core.withField
import azoth.storage.IconImport
import azoth.storage.IconStore
import azoth.storage.ImportResult
import java.nio.file.Path

/** A line under the icon buttons: the chosen icon's name, or why it was refused. */
class IconNote(val text: String, val isError: Boolean)

/**
 * The editing rules of the Customize window. Every field keeps what was typed; only valid values reach [colors] and
 * [look], and each change to those shows at once through [onPreview]. Nothing is saved here.
 */
class CustomizeState(
    private val initial: TermColors,
    private val initialLook: TabLook,
    /** What [reset] returns to. */
    val resetTo: Palette,
    private val icons: IconStore,
    private val drawable: (ByteArray) -> Boolean,
    private val onPreview: (TermColors, TabLook) -> Unit,
) {
    var colors by mutableStateOf(initial)
        private set
    var look by mutableStateOf(initialLook)
        private set
    /** The 20 colour fields as typed (the order of [fields]). */
    val texts = mutableStateListOf(*initial.fields().toTypedArray())
    var tabBackground by mutableStateOf(initialLook.tabBackground)
        private set
    var tabText by mutableStateOf(initialLook.tabText)
        private set
    var iconColor by mutableStateOf(initialLook.iconColor)
        private set
    var iconNote by mutableStateOf(if (initialLook.icon != null) IconNote("Current icon", false) else null)
        private set

    var themeName by mutableStateOf("")
        private set
    /** Why the last "Save theme" failed, if it did. */
    var saveError by mutableStateOf<String?>(null)

    fun editThemeName(v: String) { themeName = v.take(ThemeName.MAX); saveError = null }

    val canSaveTheme: Boolean get() = isValid && ThemeName.isValid(themeName)

    val isValid: Boolean
        get() = texts.all(Hex::isValid) && Hex.isValid(tabBackground) && Hex.isValid(tabText) && IconColor.isValid(iconColor)

    fun editColor(i: Int, v: String) {
        texts[i] = v
        if (Hex.isValid(v)) { colors = colors.withField(i, v); preview() }
    }

    fun editTabBackground(v: String) { tabBackground = v; if (Hex.isValid(v)) show(look.copy(tabBackground = v)) }
    fun editTabText(v: String) { tabText = v; if (Hex.isValid(v)) show(look.copy(tabText = v)) }
    fun editIconColor(v: String) { iconColor = v; if (IconColor.isValid(v)) show(look.copy(iconColor = v)) }

    /** A file the user picked: checked and copied into the icon store. */
    fun chooseIcon(path: Path) = use(IconImport.import(path, icons, drawable), path.fileName.toString())

    /** An icon shipped with the app. */
    fun chooseBundledIcon(title: String, bytes: ByteArray) = use(IconImport.importBytes(bytes, icons, drawable), title)

    fun removeIcon() { show(look.copy(icon = null)); iconNote = null }

    /** Back to the palette's colours and the default tab and icon colours; the icon itself stays. */
    fun reset() {
        colors = resetTo.colors
        colors.fields().forEachIndexed { i, v -> texts[i] = v }
        val d = TabLook()
        tabBackground = d.tabBackground
        tabText = d.tabText
        iconColor = d.iconColor
        show(look.copy(tabBackground = d.tabBackground, tabText = d.tabText, iconColor = d.iconColor))
    }

    /** Cancel: show again what the tab had when the window opened. */
    fun revert() = onPreview(initial, initialLook)

    private fun use(r: ImportResult, label: String) {
        val error = r.error
        if (error != null) iconNote = IconNote(error, true)
        else { show(look.copy(icon = r.name)); iconNote = IconNote(label, false) }
    }

    private fun show(l: TabLook) { look = l; preview() }
    private fun preview() = onPreview(colors, look)
}
