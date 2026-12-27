package azoth.core

/** What a tab cell shows besides its icon and name. Busy never hides the pin or the close X: it only adds the dot. */
data class TabSlots(val pin: Boolean, val dot: Boolean, val close: Boolean) {
    companion object {
        fun of(pinned: Boolean, busy: Boolean) = TabSlots(pin = pinned, dot = busy, close = !pinned)
    }
}
