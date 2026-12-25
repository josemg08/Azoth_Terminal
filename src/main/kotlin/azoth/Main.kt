package azoth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.res.loadImageBitmap
import androidx.compose.ui.res.useResource
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import azoth.platform.ShellLauncher
import azoth.platform.WindowTheme
import azoth.term.TerminalSession
import azoth.term.TerminalView

fun main() = application {
    Window(onCloseRequest = ::exitApplication, title = "Azoth", icon = BitmapPainter(useResource("icons/azoth-256.png", ::loadImageBitmap))) {
        LaunchedEffect(Unit) {
            // Dark native title bar; nudge the size so Windows repaints the frame.
            if (WindowTheme.darkTitleBar(window.windowHandle)) {
                val s = window.size
                window.setSize(s.width + 1, s.height)
                window.setSize(s.width, s.height)
            }
        }
        val session = remember { TerminalSession(ShellLauncher.command(), ShellLauncher.homeDir()) }
        Box(Modifier.fillMaxSize().background(Color.Black)) { TerminalView(session) }
    }
}
