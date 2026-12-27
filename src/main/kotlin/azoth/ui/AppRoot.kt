package azoth.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import azoth.app.TabsController
import azoth.core.Platform
import azoth.ui.tabs.TabBar
import azoth.ui.tabs.TabHost
import azoth.ui.tabs.TabHostView
import kotlinx.coroutines.delay

/** The window's content: tab bar over the active terminal, plus whatever dialog is open. */
@Composable
fun AppRoot(tabs: TabsController, host: TabHost, platform: Platform, window: java.awt.Window) {
    DisposableEffect(Unit) { onDispose { tabs.closeAll() } }
    LaunchedEffect(Unit) { while (true) { delay(5_000); tabs.sync() } }
    Column(Modifier.fillMaxSize().background(Color.Black)) {
        TabBar(tabs)
        TabHostView(host, tabs.terminals, tabs.list.activeId)
    }
    AppDialogs(tabs, platform, window)
}
