package azoth.app

import azoth.core.HistoryEntry
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Which dialog or window is open right now (Main draws them, the tab bar and History panel open them). */
class DialogState {
    /** Pinned tab waiting for the confirm dialog. */
    var confirmClose by mutableStateOf<Int?>(null)
    /** Tab whose Customize window is open. */
    var customizing by mutableStateOf<Int?>(null)
    /** Saved theme waiting for "Delete theme?". */
    var deleteTheme by mutableStateOf<String?>(null)
    var historyOpen by mutableStateOf(false)
    /** Row clicked in History: waiting for "Open this terminal again?". */
    var reopenAsk by mutableStateOf<HistoryEntry?>(null)
    /** Entry whose saved folder is gone: waiting for "Open in the home folder?". */
    var missingFolder by mutableStateOf<HistoryEntry?>(null)
    var clearAsk by mutableStateOf(false)
}
