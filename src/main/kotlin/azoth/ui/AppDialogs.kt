package azoth.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import azoth.app.TabsController
import azoth.core.Platform
import azoth.icons.IconRaster
import azoth.ui.customize.CustomizeScreen
import azoth.ui.history.HistoryPanel

/** Every window Azoth opens over the main one, each shown while [TabsController.dialogs] asks for it. */
@Composable
internal fun AppDialogs(tabs: TabsController, platform: Platform, window: java.awt.Window) {
    fun titleOf(id: Int) = tabs.list.tabs.firstOrNull { it.id == id }?.title.orEmpty()
    tabs.dialogs.customizing?.let { id -> CustomizeDialog(tabs, platform, id, titleOf(id)) }
    tabs.dialogs.confirmClose?.let { id ->
        ConfirmCloseDialog(window, titleOf(id), onCancel = { tabs.dialogs.confirmClose = null }, onClose = { tabs.close(id) })
    }
    tabs.dialogs.deleteTheme?.let { name ->
        fun done() { tabs.dialogs.deleteTheme = null }
        ConfirmDialog(window, "Delete theme?", "\"$name\" leaves the list. Tabs using it keep their look.", "Cancel", "Delete",
            onCancel = ::done, onOk = { tabs.look.deleteTheme(name); done(); tabs.cleanupIcons() })
    }
    if (tabs.dialogs.historyOpen) HistoryPanel(window, tabs)
    HistoryQuestions(tabs, window)
}

@Composable
private fun CustomizeDialog(tabs: TabsController, platform: Platform, id: Int, title: String) {
    fun done() { tabs.dialogs.customizing = null; tabs.cleanupIcons() }
    key(id) {
        val state = remember { tabs.customize(id, IconRaster::parses) }
        CustomizeScreen(
            platform, title, state,
            onApply = { c, look -> tabs.look.setColors(id, c, look = look); done() },
            onCancel = ::done,
            onSaveTheme = { tabs.look.saveTheme(id, state.themeName, state.colors, state.look).also { if (it) done() } },
        )
    }
}

/** The questions History leads to: open again? folder gone? clear everything? */
@Composable
private fun HistoryQuestions(tabs: TabsController, window: java.awt.Window) {
    val d = tabs.dialogs
    d.reopenAsk?.let { e ->
        ConfirmDialog(window, "Open this terminal again?", e.cwd, "Cancel", "Open",
            onCancel = { d.reopenAsk = null }, onOk = { tabs.history.confirmReopen() })
    }
    d.missingFolder?.let { e ->
        ConfirmDialog(window, "Folder no longer exists", "${e.cwd}\nOpen it in the home folder instead?", "Cancel", "Open in home",
            onCancel = { d.missingFolder = null }, onOk = { tabs.history.openInHome() })
    }
    if (d.clearAsk) {
        ConfirmDialog(window, "Clear history?", "Removes all previous terminals. Open tabs stay.", "Cancel", "Clear",
            onCancel = { d.clearAsk = false }, onOk = { tabs.history.confirmClear() })
    }
}
