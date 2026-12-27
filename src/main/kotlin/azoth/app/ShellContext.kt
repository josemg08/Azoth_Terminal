package azoth.app

import azoth.term.TerminalFactory

/** What the tab logic needs from the outside world, so tests can set all of it. */
class ShellContext(
    /** The shell's name, the title of a tab with no folder of its own. */
    val shell: String,
    val home: String,
    val exists: (String) -> Boolean,
    val now: () -> Long,
    val newTerminal: TerminalFactory,
)
