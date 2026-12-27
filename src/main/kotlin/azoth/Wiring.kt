package azoth

import azoth.app.ShellContext
import azoth.app.Stores
import azoth.app.TabsController
import azoth.core.Platform
import azoth.core.TabTitle
import azoth.term.TabTerminal
import azoth.term.terminalTabs
import java.io.File

/** Builds the real app: real shells, real files, real clock. */
fun createTabs(platform: Platform, onRemoved: (Int, TabTerminal) -> Unit = { _, _ -> }) = TabsController(
    ShellContext(
        shell = TabTitle.shellName(platform.shellCommand()),
        home = platform.homeDir(),
        exists = { File(it).isDirectory },
        now = System::currentTimeMillis,
        newTerminal = terminalTabs(platform),
    ),
    Stores.under(platform.appDir()),
    onRemoved,
)
