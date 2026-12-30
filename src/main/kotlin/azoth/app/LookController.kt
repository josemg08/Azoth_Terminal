package azoth.app

import azoth.core.HistoryEntry
import azoth.core.IconColor
import azoth.core.Palette
import azoth.core.Palettes
import azoth.core.TabColors
import azoth.core.TabLook
import azoth.core.TermColors
import azoth.storage.ColorStore
import azoth.storage.IconStore
import azoth.storage.ThemeStore
import azoth.core.Theme
import azoth.term.TabTerminal
import azoth.term.Watermark
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** What each tab looks like: terminal colours, tab colours and icon. Applies them live and saves them through the [ColorStore]; [onSaved] runs after a save. */
class LookController(
    private val store: ColorStore,
    private val icons: IconStore,
    private val themes: ThemeStore,
    private val terminals: Map<Int, TabTerminal>,
    private val onSaved: () -> Unit,
) {
    /** The look each tab shows right now, including an unapplied preview from Customize (the tab bar reads this). What is saved is [colorsOf]. */
    val looks = mutableStateMapOf<Int, TabLook>()

    /** The themes the user saved, oldest first. */
    var savedThemes by mutableStateOf(themes.themes)
        private set

    /** Save [c] and [look] as theme [name] and apply it to the tab. False when it could not be saved. */
    fun saveTheme(id: Int, name: String, c: TermColors, look: TabLook): Boolean {
        if (!themes.save(Theme(name.trim(), c, look))) return false
        savedThemes = themes.themes
        setColors(id, c, look = look)
        return true
    }

    /** Remove a saved theme. Tabs that use it keep their look. */
    fun deleteTheme(name: String) { if (themes.delete(name)) savedThemes = themes.themes }

    /** A saved theme replaces the tab's colours, tab colours and icon. */
    fun setTheme(id: Int, t: Theme) = setColors(id, t.colors, look = t.look)

    /** The name the theme list marks for this tab: a saved theme it matches, else its built-in palette. */
    fun themeNameOf(id: Int): String? = colorsOf(id).let { now ->
        savedThemes.firstOrNull { it.matches(now.colors, now.look) }?.name ?: now.paletteName
    }

    /** Tab ids restart each run; the colours come back from the history. */
    fun forgetAll() = store.retainOnly(emptySet())

    /** A tab starts: its saved colours come from the history [entry], if any. Returns its look. */
    fun begin(id: Int, entry: HistoryEntry?): TabLook {
        if (entry != null) store.set(entry.tabColors(id).let { t -> Palettes.byName(t.paletteName)?.let { t.copy(colors = it.colors) } ?: t }) else store.remove(id) // a named palette follows the built-in one (an older yellow mapping is replaced)
        return (entry?.look ?: TabLook()).also { looks[id] = it }
    }

    fun forget(id: Int) { store.remove(id); looks.remove(id) }

    /** What this tab is saved as (the Azoth default when never changed). */
    fun colorsOf(id: Int): TabColors = store.get(id) ?: TabColors(id, Palettes.azoth.name, null, Palettes.azoth.colors)

    /** The stored SVG behind [look]'s icon, or null. */
    fun iconFile(look: TabLook) = icons.path(look.icon)

    fun watermarkOf(look: TabLook): Watermark? {
        val file = iconFile(look) ?: return null
        return Watermark(file, IconColor.parse(look.iconColor) ?: return null)
    }

    /** Pick a built-in palette: applied live and saved. */
    fun setPalette(id: Int, p: Palette) = setColors(id, p.colors, p.name)

    /** Show colours and look without saving (live preview while customizing). The saved ones stay in [colorsOf]. */
    fun preview(id: Int, c: TermColors, look: TabLook = colorsOf(id).look) {
        terminals[id]?.applyColors(c)
        show(id, look)
    }

    /** Apply and save [c] for the tab. A set equal to a built-in palette is saved under its name; otherwise it remembers its base. */
    fun setColors(id: Int, c: TermColors, name: String? = null, look: TabLook = colorsOf(id).look) {
        if (id !in terminals || !c.isValid || !look.isValid) return
        val builtIn = Palettes.byName(name)?.takeIf { it.colors.sameAs(c) } ?: Palettes.matching(c)
        val before = colorsOf(id)
        val base = builtIn?.name ?: before.paletteName ?: before.basedOn
        store.set(TabColors(id, builtIn?.name, if (builtIn == null) base else null, c, look))
        terminals[id]?.applyColors(c)
        show(id, look)
        onSaved()
    }

    /** Delete icon files nothing uses: not in [historyIcons], a saved theme, or a tab's saved or live look. Safe while no Customize window is choosing one. */
    fun cleanupIcons(historyIcons: Set<String>) {
        val keep = historyIcons + themes.themes.mapNotNull { it.look.icon } + store.all().mapNotNull { it.look.icon } + looks.values.mapNotNull { it.icon }
        runCatching { icons.cleanup(keep) }
    }

    private fun show(id: Int, look: TabLook) {
        if (id !in terminals) return
        looks[id] = look
        terminals[id]?.applyWatermark(watermarkOf(look))
    }
}
