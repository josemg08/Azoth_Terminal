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
import azoth.core.HistoryEntry
import azoth.core.HistoryLog
import azoth.core.IconColor
import azoth.core.IconStore
import azoth.core.KeyAction
import azoth.core.Platform
import azoth.core.Reopen
import azoth.core.RestorePlan
import azoth.core.RestoreTab
import azoth.core.StartDir
import azoth.core.TabList
import azoth.core.TabLook
import azoth.core.TabState
import azoth.core.TabTitle
import azoth.history.HistoryStore
import azoth.term.TerminalTab
import azoth.term.Watermark
import java.io.File
import java.util.UUID

/**
 * Glue between the pure [TabList] and the live terminals: starts a shell for each new id, ends it for each closed id,
 * and keeps the saved history ([HistoryLog]) and the tabs that were open when the app ends.
 */
class TabsController(
    private val platform: Platform,
    private val shell: String = TabTitle.shellName(platform.shellCommand()),
    private val store: ColorStore = ColorStore(platform.appDir().resolve("colors.json")),
    private val history: HistoryStore = HistoryStore(platform.appDir().resolve("history.json")),
    val icons: IconStore = IconStore(platform.appDir().resolve("icons")),
    private val exists: (String) -> Boolean = { File(it).isDirectory },
    private val now: () -> Long = System::currentTimeMillis,
    private val home: String = platform.homeDir(),
) {
    private var log: HistoryLog = history.load()
    private var saved: HistoryLog = log

    /** Tabs to bring back from the last run (the restore plan), by the tab id they will get. */
    private val specs = mutableMapOf<Int, RestoreTab>()
    private val entryIds = mutableMapOf<Int, String>()
    private val plan: RestorePlan? = RestorePlan.of(log, exists, home)

    var list by mutableStateOf(
        plan?.let { p ->
            p.tabs.forEachIndexed { i, t -> specs[i] = t }
            TabList.restore(p.tabs.map { TabTitle.from(it.dir, shell) to it.entry.pinned }, p.activeIndex)
        } ?: TabList.first(TabTitle.from(home, shell)),
    )
        private set
    val terminals = mutableStateMapOf<Int, TerminalTab>()
    /** The look each tab shows right now, including an unapplied preview from Customize (the tab bar reads this). What is saved is [colorsOf]. */
    val looks = mutableStateMapOf<Int, TabLook>()
    val host = TabHost()
    /** Pinned tab waiting for the confirm dialog. */
    var confirmClose by mutableStateOf<Int?>(null)

    /** Tab whose Customize window is open. */
    var customizing by mutableStateOf<Int?>(null)

    /** The History panel is open. */
    var historyOpen by mutableStateOf(false)
    /** Previous terminals, newest first (tabs that are open are not listed). */
    var previous by mutableStateOf(log.closedNewestFirst())
        private set
    /** Row clicked in History: waiting for "Open this terminal again?". */
    var reopenAsk by mutableStateOf<HistoryEntry?>(null)
    /** Entry whose saved folder is gone: waiting for "Open in the home folder?". */
    var missingFolder by mutableStateOf<HistoryEntry?>(null)
    /** "Clear history?" is showing. */
    var clearAsk by mutableStateOf(false)

    init {
        store.retainOnly(emptySet())     // tab ids restart each run; colours come back from the history
        apply(list)
        cleanupIcons()
    }

    private fun apply(new: TabList) {
        val old = list
        list = new
        val ids = new.tabs.map { it.id }.toSet()
        for (id in ids) if (id !in terminals) startTab(id)
        for (t in old.tabs) if (t.id !in ids) {
            record(t.id, t, open = false, lastUsed = now())          // before the colours are forgotten below
            terminals.remove(t.id)?.let { host.remove(t.id, it); it.close() }
            entryIds.remove(t.id)
            store.remove(t.id)
            looks.remove(t.id)
            if (customizing == t.id) customizing = null
        }
        sync()
    }

    private fun startTab(id: Int) {
        val spec = specs.remove(id)
        val dir = spec?.dir ?: home
        entryIds[id] = spec?.entry?.id ?: UUID.randomUUID().toString()
        if (spec != null) store.set(spec.entry.tabColors(id)) else store.remove(id)
        val look = spec?.entry?.look ?: TabLook()
        looks[id] = look
        terminals[id] = TerminalTab(
            platform,
            colors = spec?.entry?.colors ?: Palettes.azoth.colors,
            watermark = watermarkOf(look),
            startDir = dir,
            onCwd = { d -> if (list.tabs.any { it.id == id }) { list = list.rename(id, TabTitle.from(d, shell)); sync() } },
            onTabKey = { a -> when (a) {
                KeyAction.NewTab -> newTab()
                KeyAction.NextTab -> select(list.next().activeId)
                KeyAction.PrevTab -> select(list.previous().activeId)
                else -> {}
            } },
        )
    }

    // ---- history ----

    private fun entryFor(id: Int, t: TabState, open: Boolean, lastUsed: Long): HistoryEntry {
        val c = colorsOf(id)
        val cwd = terminals[id]?.cwd ?: home
        return HistoryEntry(entryIds.getValue(id), TabTitle.from(cwd, shell), cwd, c.colors, c.paletteName, c.basedOn, t.pinned, lastUsed, open, c.look)
    }

    private fun record(id: Int, t: TabState, open: Boolean, lastUsed: Long) { log = log.upsert(entryFor(id, t, open, lastUsed)) }

    /** Write every open tab into the history (folder, title, colours, pinned) and save when something changed. Cheap; safe to call often. */
    fun sync() {
        val t = now()
        for (tab in list.tabs) {
            val before = log.get(entryIds[tab.id] ?: continue)
            val stamp = if (tab.id == list.activeId && (before == null || t - before.lastUsed >= REFRESH_MS)) t else before?.lastUsed ?: t
            record(tab.id, tab, open = true, lastUsed = stamp)
        }
        log = log.withSession(list.tabs.mapNotNull { entryIds[it.id] }, entryIds[list.activeId])
        if (log != saved) { if (history.save(log)) saved = log }
        val closed = log.closedNewestFirst()
        if (closed != previous) previous = closed
    }

    /** History row clicked: ask first. */
    fun requestReopen(e: HistoryEntry) { reopenAsk = e }

    /** "Open" in the confirm: same folder when it still exists, else ask about the home folder. */
    fun confirmReopen() {
        val e = reopenAsk ?: return
        reopenAsk = null
        when (val d = Reopen.pickDirectory(e.cwd, exists, home)) {
            is StartDir.Same -> openEntry(e, d.path)
            is StartDir.Missing -> missingFolder = e
        }
    }

    fun openInHome() { missingFolder?.let { openEntry(it, home) }; missingFolder = null }

    private fun openEntry(e: HistoryEntry, dir: String) {
        historyOpen = false
        val open = entryIds.entries.firstOrNull { it.value == e.id }
        if (open != null) { select(open.key); return }
        val added = list.add(TabTitle.from(dir, shell))
        val id = added.activeId
        specs[id] = RestoreTab(e, dir)
        apply(if (e.pinned) added.pin(id) else added)
    }

    fun confirmClear() { clearAsk = false; log = log.clearClosed(); sync(); cleanupIcons() }

    fun newTab() = apply(list.add(TabTitle.from(home, shell)))
    fun select(id: Int) = apply(list.select(id))
    fun pin(id: Int) = apply(list.pin(id))
    fun unpin(id: Int) = apply(list.unpin(id))

    /** The x button and the menu: a pinned tab goes to the confirm dialog first. */
    fun requestClose(id: Int) { if (list.needsConfirm(id)) confirmClose = id else close(id) }
    fun close(id: Int) { confirmClose = null; apply(list.close(id, TabTitle.from(home, shell))) }

    /** What this tab is saved as (the Azoth default when never changed). */
    fun colorsOf(id: Int): TabColors = store.get(id) ?: TabColors(id, Palettes.azoth.name, null, Palettes.azoth.colors)

    /** Pick a built-in palette: applied live and saved. */
    fun setPalette(id: Int, p: Palette) = setColors(id, p.colors, p.name)

    /** Show colours and look without saving (live preview while customizing). The saved ones stay in [colorsOf]. */
    fun preview(id: Int, c: TermColors, look: TabLook = colorsOf(id).look) {
        terminals[id]?.applyColors(c)
        showLook(id, look)
    }

    private fun showLook(id: Int, look: TabLook) {
        if (id !in terminals) return
        looks[id] = look
        terminals[id]?.applyWatermark(watermarkOf(look))
    }

    private fun watermarkOf(look: TabLook): Watermark? {
        val file = icons.path(look.icon) ?: return null
        return Watermark(file, IconColor.parse(look.iconColor) ?: return null)
    }

    /** Delete icon files nothing uses: not in the history, not in a tab's saved or live look. Safe while no Customize window is choosing one. */
    fun cleanupIcons() {
        val keep = log.iconNames() + store.all().mapNotNull { it.look.icon } + looks.values.mapNotNull { it.icon }
        runCatching { icons.cleanup(keep) }
    }

    /** Apply and save [c] for the tab. A set equal to a built-in palette is saved under its name; otherwise it remembers its base. */
    fun setColors(id: Int, c: TermColors, name: String? = null, look: TabLook = colorsOf(id).look) {
        if (id !in terminals || !c.isValid || !look.isValid) return
        val builtIn = Palettes.byName(name)?.takeIf { it.colors.sameAs(c) } ?: Palettes.matching(c)
        val before = colorsOf(id)
        val base = builtIn?.name ?: before.paletteName ?: before.basedOn
        store.set(TabColors(id, builtIn?.name, if (builtIn == null) base else null, c, look))
        terminals[id]?.applyColors(c)
        showLook(id, look)
        sync()
    }

    /** App ends: save what is open (it stays marked open, so the next start brings it back), then end the shells. */
    fun closeAll() { sync(); for (t in terminals.values) t.close(); terminals.clear() }

    private companion object { const val REFRESH_MS = 60_000L }
}
