package azoth.colors

import androidx.compose.runtime.Composable
import azoth.core.Hex
import azoth.core.TabLook

/** The "Tab" column: tab bar background and text colours, previewed live through [onLook]. */
@Composable
internal fun TabColorsSection(look: TabLook, tabBg: String, tabText: String, onTabBg: (String) -> Unit, onTabText: (String) -> Unit, onLook: (TabLook) -> Unit) {
    SectionLabel("Tab")
    ColorField("Tab background", tabBg) { onTabBg(it); if (Hex.isValid(it)) onLook(look.copy(tabBackground = it)) }
    ColorField("Tab text", tabText) { onTabText(it); if (Hex.isValid(it)) onLook(look.copy(tabText = it)) }
}
