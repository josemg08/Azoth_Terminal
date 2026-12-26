package azoth.term

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.awt.SwingPanel
import azoth.colors.AzothSettings
import azoth.platform.ShellLauncher
import azoth.ui.Fib

@Composable
fun TerminalView(
    session: TerminalSession,
    modifier: Modifier = Modifier,
    newSession: () -> TerminalSession = { TerminalSession(ShellLauncher.command(), ShellLauncher.homeDir()) },
) {
    var current = session
    val widget = remember(session) {
        installDarkSwing()
        AzothWidget(AzothSettings()).apply {
            ttyConnector = session.connector
            commandRunning = { current.commandRunning() }
            start()
            onRestart = {
                current.close()
                current = newSession()
                shellEnded = false
                stop()
                terminal.reset(false)
                ttyConnector = current.connector
                start()
            }
            // The shell can end by itself (exit, crash): say so and wait for Enter.
            javax.swing.Timer(500) { if (!shellEnded && !current.pty.isAlive) showEnded() }.apply { isRepeats = true; start() }
        }
    }
    DisposableEffect(session) { onDispose { widget.close(); current.close() } }
    SwingPanel(
        factory = { widget.also { it.requestFocusInWindow() } },
        modifier = modifier.fillMaxSize().background(Color.Black).padding(Fib.d5),
        background = Color.Black,
    )
}
