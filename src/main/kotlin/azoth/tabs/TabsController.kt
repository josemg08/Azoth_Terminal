package azoth.tabs

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import azoth.colors.ColorStore
import azoth.colors.Palette
import azoth.colors.Palettes
import azoth.colors.TabColors
import azoth.colors.TermColors
import azoth.core.KeyAction
import azoth.core.TabList
import azoth.core.TabTitle
import azoth.platform.ShellLauncher
import azoth.term.TerminalTab

/** Glue between the pure [TabList] and the live terminals: starts a shell for each new id, ends it for each closed id. */
class TabsController(
    private val shell: String = TabTitle.shellName(ShellLauncher.command()),
    private val store: ColorStore = ColorStore(ColorStore.defaultPath()),
) {
    var list by mutableStateOf(TabList.first(shell))
        private set
    val terminals = mutableStateMapOf<Int, TerminalTab>()
    val host = TabHost()
    /** Pinned tab waiting for the confirm dialog. */
    var confirmClose by mutableStateOf<Int?>(null)

    /** Tab whose Customize window is open. */
    var customizing by mutableStateOf<Int?>(null)

    init { apply(list) }

    private fun apply(new: TabList) {
        val old = list
        list = new
        val ids = new.tabs.map { it.id }.toSet()
        for (id in ids) if (id !in terminals) terminals[id] = TerminalTab(
            colors = store.get(id)?.colors ?: Palettes.azoth.colors,
            onTitle = { raw -> if (id in list.tabs.map { it.id }) list = list.rename(id, TabTitle.from(raw, shell)) },
            onTabKey = { a -> when (a) {
                KeyAction.NewTab -> newTab()
                KeyAction.NextTab -> select(list.next().activeId)
                KeyAction.PrevTab -> select(list.previous().activeId)
                else -> {}
            } },
        )
        for (t in old.tabs) if (t.id !in ids) {
            terminals.remove(t.id)?.let { host.remove(t.id, it); it.close() }
            store.remove(t.id)
            if (customizing == t.id) customizing = null
        }
    }

    fun newTab() = apply(list.add(shell))
    fun select(id: Int) = apply(list.select(id))
    fun pin(id: Int) = apply(list.pin(id))
    fun unpin(id: Int) = apply(list.unpin(id))

    /** The x button and the menu: a pinned tab goes to the confirm dialog first. */
    fun requestClose(id: Int) { if (list.needsConfirm(id)) confirmClose = id else close(id) }
    fun close(id: Int) { confirmClose = null; apply(list.close(id, shell)) }

    /** What this tab is saved as (the Azoth default when never changed). */
    fun colorsOf(id: Int): TabColors = store.get(id) ?: TabColors(id, Palettes.azoth.name, null, Palettes.azoth.colors)

    /** Pick a built-in palette: applied live and saved. */
    fun setPalette(id: Int, p: Palette) = setColors(id, p.colors, p.name)

    /** Show colours without saving (live preview while customizing). */
    fun preview(id: Int, c: TermColors) { terminals[id]?.applyColors(c) }

    /** Apply and save [c] for the tab. A set equal to a built-in palette is saved under its name; otherwise it remembers its base. */
    fun setColors(id: Int, c: TermColors, name: String? = null) {
        if (id !in terminals || !c.isValid) return
        val builtIn = Palettes.byName(name)?.takeIf { it.colors.sameAs(c) } ?: Palettes.matching(c)
        val before = colorsOf(id)
        val base = builtIn?.name ?: before.paletteName ?: before.basedOn
        store.set(TabColors(id, builtIn?.name, if (builtIn == null) base else null, c))
        terminals[id]?.applyColors(c)
    }

    fun closeAll() { for (t in terminals.values) t.close(); terminals.clear() }
}
