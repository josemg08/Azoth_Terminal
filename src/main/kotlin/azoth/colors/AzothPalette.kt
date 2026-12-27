package azoth.colors

import com.jediterm.core.Color
import com.jediterm.terminal.TerminalColor
import com.jediterm.terminal.TextStyle
import com.jediterm.terminal.emulator.ColorPalette
import com.jediterm.terminal.ui.settings.DefaultSettingsProvider
import azoth.core.Hex
import azoth.core.TermColors

private fun rgb(hex: String): Color {
    val v = Hex.parse(hex) ?: 0
    return Color((v shr 16) and 255, (v shr 8) and 255, v and 255)
}

/** Azoth chrome constants: the terminal green, its dark selection green and the UI grey (the default palette's values). */
object AzothPalette {
    val background: Color = rgb(Palettes.azoth.colors.background)
    val foreground: Color = rgb(Palettes.azoth.colors.foreground)
    val cursor: Color = rgb(Palettes.azoth.colors.cursor)
    val selection: Color = rgb(Palettes.azoth.colors.selection)
    val grey: Color = rgb(Palettes.azoth.colors.ansi[8])
}

/** JediTerm colour table for one [TermColors]: the 16 ANSI colours. */
class TermPalette(c: TermColors) : ColorPalette() {
    private val ansi = c.ansi.map(::rgb)
    override fun getForegroundByColorIndex(i: Int): Color = ansi[i] // JediTerm only asks for 0-15; it builds the rest itself
    override fun getBackgroundByColorIndex(i: Int): Color = ansi[i]
}

/** JediTerm settings for one terminal. Set [colors] and repaint to change them live. */
class AzothSettings(colors: TermColors = Palettes.azoth.colors) : DefaultSettingsProvider() {
    @Volatile var colors: TermColors = colors
        set(v) { field = v; palette = TermPalette(v) }
    @Volatile private var palette = TermPalette(colors)

    val foreground: Color get() = rgb(colors.foreground)
    val background: Color get() = rgb(colors.background)
    val cursor: Color get() = rgb(colors.cursor)

    override fun getTerminalColorPalette(): ColorPalette = palette
    override fun getDefaultForeground(): TerminalColor = TerminalColor(foreground)
    override fun getDefaultBackground(): TerminalColor = TerminalColor(background)
    /** The style of text with no colour of its own (JediTerm's own default is black on white). */
    override fun getDefaultStyle(): TextStyle = TextStyle(TerminalColor(foreground), TerminalColor(background))
    /** Selection: the palette's selection colour behind the palette's text colour (the JediTerm default is pale yellow). */
    override fun getSelectionColor(): TextStyle = TextStyle(TerminalColor(foreground), TerminalColor(rgb(colors.selection)))
    override fun useInverseSelectionColor(): Boolean = false
    /** Azoth owns drag, double and triple click selection: apps cannot swallow it with mouse reporting. */
    override fun enableMouseReporting(): Boolean = false
    /** Without this JediTerm still treats a plain drag as the app's (not a selection) once the app turns mouse tracking on, as Claude Code does; Shift is then needed. */
    override fun forceActionOnMouseReporting(): Boolean = true
    /** JediTerm turns the wheel into Up/Down arrow keys on the alternate screen (Claude Code's full-screen UI), which moves its input box. Off: AzothPanel sends mouse wheel reports instead (or nothing). */
    override fun simulateMouseScrollWithArrowKeysInAlternativeScreen(): Boolean = false
}
