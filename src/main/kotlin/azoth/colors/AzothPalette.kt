package azoth.colors

import com.jediterm.core.Color
import com.jediterm.terminal.TerminalColor
import com.jediterm.terminal.TextStyle
import com.jediterm.terminal.emulator.ColorPalette
import com.jediterm.terminal.emulator.ColorPaletteImpl
import com.jediterm.terminal.ui.settings.DefaultSettingsProvider

/** Azoth default: black background, white text, 16 ANSI colours (Campbell-like). */
object AzothPalette : ColorPalette() {
    val background = Color(0, 0, 0)
    val foreground = Color(255, 255, 255)

    private val ansi = listOf(
        0x0C0C0C, 0xC50F1F, 0x13A10E, 0x16C60C, 0x0037DA, 0x881798, 0x3A96DD, 0xCCCCCC,
        0x767676, 0xE74856, 0x16C60C, 0x6EE86A, 0x3B78FF, 0xB4009E, 0x61D6D6, 0xF2F2F2,
    ).map { Color((it shr 16) and 255, (it shr 8) and 255, it and 255) }

    /** Selection background: dark green. */
    val selection = Color(0x1F, 0x5C, 0x2E)

    /** Terminal green: the cursor block (text under it is drawn in the background colour). */
    val cursor = Color(0x6E, 0xE8, 0x6A)

    /** Bright black (ANSI 8): the UI grey for thumbs and borders. */
    val grey: Color get() = ansi[8]

    override fun getForegroundByColorIndex(i: Int): Color =
        if (i < 16) ansi[i] else ColorPaletteImpl.XTERM_PALETTE.getForeground(TerminalColor.index(i))

    override fun getBackgroundByColorIndex(i: Int): Color = getForegroundByColorIndex(i)
}

class AzothSettings : DefaultSettingsProvider() {
    override fun getTerminalColorPalette(): ColorPalette = AzothPalette
    override fun getDefaultForeground(): TerminalColor = TerminalColor(AzothPalette.foreground)
    /** Dark green highlight with white text (the JediTerm default is pale yellow). */
    override fun getSelectionColor(): TextStyle = TextStyle(TerminalColor(AzothPalette.foreground), TerminalColor(AzothPalette.selection))
    override fun useInverseSelectionColor(): Boolean = false
    /** Azoth owns drag, double and triple click selection: apps cannot swallow it with mouse reporting. */
    override fun enableMouseReporting(): Boolean = false
    override fun getDefaultBackground(): TerminalColor = TerminalColor(AzothPalette.background)
}
