package azoth

import azoth.ui.tabs.TabHostView
import azoth.core.Palettes
import azoth.platform.WindowsPlatform
import azoth.ui.ConfirmCloseDialog
import azoth.ui.ConfirmDialog
import azoth.ui.customize.CustomizeScreen
import azoth.ui.history.HistoryPanel
import azoth.ui.tabs.TabBar
import azoth.ui.tabs.TabHost
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.res.loadImageBitmap
import androidx.compose.ui.res.useResource
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import kotlinx.coroutines.delay

fun main() = application {
    Window(onCloseRequest = ::exitApplication, title = "Azoth", icon = BitmapPainter(useResource("icons/azoth-256.png", ::loadImageBitmap))) {
        LaunchedEffect(Unit) {
            // Dark native title bar; nudge the size so Windows repaints the frame.
            if (WindowsPlatform.darkTitleBar(window.windowHandle)) {
                val s = window.size
                window.setSize(s.width + 1, s.height)
                window.setSize(s.width, s.height)
            }
        }
        val host = remember { TabHost() }
        val tabs = remember { createTabs(WindowsPlatform, host::remove) }
        DisposableEffect(Unit) { onDispose { tabs.closeAll() } }
        LaunchedEffect(Unit) { while (true) { delay(5_000); tabs.sync() } }
        Column(Modifier.fillMaxSize().background(Color.Black)) {
            TabBar(tabs)
            TabHostView(host, tabs.terminals, tabs.list.activeId)
        }
        tabs.dialogs.customizing?.let { id ->
            val saved = tabs.look.colorsOf(id)
            CustomizeScreen(
                platform = WindowsPlatform,
                tabTitle = tabs.list.tabs.firstOrNull { it.id == id }?.title.orEmpty(),
                initial = saved.colors,
                initialLook = saved.look,
                resetTo = Palettes.byName(saved.paletteName ?: saved.basedOn) ?: Palettes.azoth,
                icons = tabs.look.icons,
                onPreview = { c, look -> tabs.look.preview(id, c, look) },
                onApply = { c, look -> tabs.look.setColors(id, c, look = look); tabs.dialogs.customizing = null; tabs.cleanupIcons() },
                onCancel = { tabs.dialogs.customizing = null; tabs.cleanupIcons() },
            )
        }
        tabs.dialogs.confirmClose?.let { id ->
            ConfirmCloseDialog(
                owner = window, tabTitle = tabs.list.tabs.firstOrNull { it.id == id }?.title.orEmpty(),
                onCancel = { tabs.dialogs.confirmClose = null },
                onClose = { tabs.close(id) },
            )
        }
        if (tabs.dialogs.historyOpen) HistoryPanel(window, tabs)
        tabs.dialogs.reopenAsk?.let { e ->
            ConfirmDialog(window, "Open this terminal again?", e.cwd, "Cancel", "Open",
                onCancel = { tabs.dialogs.reopenAsk = null }, onOk = { tabs.history.confirmReopen() })
        }
        tabs.dialogs.missingFolder?.let { e ->
            ConfirmDialog(window, "Folder no longer exists", "${e.cwd}\nOpen it in the home folder instead?", "Cancel", "Open in home",
                onCancel = { tabs.dialogs.missingFolder = null }, onOk = { tabs.history.openInHome() })
        }
        if (tabs.dialogs.clearAsk) {
            ConfirmDialog(window, "Clear history?", "Removes all previous terminals. Open tabs stay.", "Cancel", "Clear",
                onCancel = { tabs.dialogs.clearAsk = false }, onOk = { tabs.history.confirmClear() })
        }
    }
}
