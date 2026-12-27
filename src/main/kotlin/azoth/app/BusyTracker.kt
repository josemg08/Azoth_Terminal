package azoth.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import azoth.term.TabTerminal

/** Which tabs say a program is working (see [azoth.core.TabActivity]). Call everything on the UI thread. */
class BusyTracker(private val terminals: Map<Int, TabTerminal>) {
    var ids by mutableStateOf(emptySet<Int>())
        private set

    /** Runs once a second, only while some tab is busy, so a signal that is never repeated still expires. */
    private val timer = javax.swing.Timer(1000) { refresh() }

    fun refresh() {
        val now = terminals.filterValues { it.busy }.keys.toSet()
        if (now != ids) ids = now
        if (now.isEmpty()) timer.stop() else if (!timer.isRunning) timer.start()
    }

    fun stop() = timer.stop()
}
