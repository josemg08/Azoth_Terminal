package azoth

import azoth.app.TabsController
import azoth.storage.HistoryStore
import java.nio.file.Files

/** A real [TabsController] over a temp app folder, fake terminals, a settable clock and a settable disk. */
class AppFixture(val dir: java.nio.file.Path = Files.createTempDirectory("azoth-app")) {
    val terminals = FakeTerminals()
    val missing = mutableSetOf<String>()
    var time = 1_000_000L
    val history = HistoryStore(dir.resolve("history.json"))
    val app = TabsController(
        FakePlatform(dir), exists = { it !in missing }, now = { time }, home = "home", newTerminal = terminals,
    )

    fun terminal(id: Int = app.list.activeId) = app.terminals.getValue(id) as FakeTerminal

    /** The app is closed and started again on the same folder. */
    fun restart(): AppFixture { app.closeAll(); return AppFixture(dir).also { it.time = time } }
}
