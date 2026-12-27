package azoth.ui.customize

import azoth.core.Hex
import azoth.core.TabLook
import azoth.ui.SectionLabel
import androidx.compose.runtime.Composable

/** The "Tab" column: tab bar background and text colours, previewed live through [onLook]. */
@Composable
internal fun TabColorsSection(look: TabLook, tabBg: String, tabText: String, onTabBg: (String) -> Unit, onTabText: (String) -> Unit, onLook: (TabLook) -> Unit) {
    SectionLabel("Tab")
    ColorField("Tab background", tabBg) { onTabBg(it); if (Hex.isValid(it)) onLook(look.copy(tabBackground = it)) }
    ColorField("Tab text", tabText) { onTabText(it); if (Hex.isValid(it)) onLook(look.copy(tabText = it)) }
}
