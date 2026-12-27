package azoth

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.res.loadImageBitmap
import androidx.compose.ui.res.useResource
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import azoth.platform.WindowsPlatform
import azoth.ui.AppRoot
import azoth.ui.tabs.TabHost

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
        AppRoot(tabs, host, WindowsPlatform, window)
    }
}
