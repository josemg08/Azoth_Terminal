package azoth.ui.customize

import azoth.app.CustomizeState
import azoth.ui.SectionLabel
import androidx.compose.runtime.Composable

/** The "Tab" column: tab bar background and text colours. */
@Composable
internal fun TabColorsSection(state: CustomizeState) {
    SectionLabel("Tab")
    ColorField("Tab background", state.tabBackground, onChange = state::editTabBackground)
    ColorField("Tab text", state.tabText, onChange = state::editTabText)
}
