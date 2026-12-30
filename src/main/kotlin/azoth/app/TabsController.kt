package azoth.app

import azoth.core.Palettes
import azoth.core.RestorePlan
import azoth.term.TabTerminal
import androidx.compose.runtime.mutableStateMapOf

/** What the UI talks to: wires the live tabs ([TabSession]), their looks ([LookController]), the saved history ([HistoryController]) and the open dialogs ([DialogState]). */
class TabsController(
    ctx: ShellContext,
    stores: Stores,
    onRemoved: (Int, TabTerminal) -> Unit = { _, _ -> },
) {
    val dialogs = DialogState()
    val terminals = mutableStateMapOf<Int, TabTerminal>()
    val look = LookController(stores.colors, stores.icons, stores.themes, terminals, ::sync)
    private val icons = stores.icons
    private val loaded = stores.history.load()
    private val session = TabSession(
        ctx, RestorePlan.of(loaded, ctx.exists, ctx.home), look, terminals,
        TabEvents(
            onClosing = { history.closed(it); if (dialogs.customizing == it.id) dialogs.customizing = null },
            onRemoved = onRemoved,
            onChange = ::sync,
        ),
    )
    val history: HistoryController = HistoryController(loaded, stores.history, session, look, dialogs, ctx)
    val list get() = session.list
    /** Tabs where the AI is working now (drives the tab spinner). */
    val busy get() = session.busy

    init {
        look.forgetAll()
        session.start()
        cleanupIcons()
    }

    /** The Customize window's state for tab [id]; [drawable] says whether the renderer can draw an SVG. */
    fun customize(id: Int, drawable: (ByteArray) -> Boolean): CustomizeState {
        val saved = look.colorsOf(id)
        return CustomizeState(
            saved.colors, saved.look, Palettes.byName(saved.paletteName ?: saved.basedOn) ?: Palettes.azoth,
            icons, drawable, onPreview = { c, l -> look.preview(id, c, l) },
        )
    }

    fun sync() = history.sync()
    fun cleanupIcons() = history.cleanupIcons()
    fun newTab() = session.newTab()
    fun select(id: Int) = session.select(id)
    fun pin(id: Int) = session.pin(id)
    fun unpin(id: Int) = session.unpin(id)

    /** Right-click "Duplicate tab": a new default-look tab in the same folder, right after tab [id]. */
    fun duplicate(id: Int) = session.duplicate(id)

    /** Drag-reorder: the new order is saved by the same sync as any other change. */
    fun move(id: Int, to: Int) = session.move(id, to)

    /** The x button and the menu: a pinned tab goes to the confirm dialog first. */
    fun requestClose(id: Int) { if (list.needsConfirm(id)) dialogs.confirmClose = id else close(id) }
    fun close(id: Int) { dialogs.confirmClose = null; session.close(id) }

    /** App ends: save what is open (it stays marked open, so the next start brings it back), then end the shells. */
    fun closeAll() { sync(); session.closeAll() }
}
