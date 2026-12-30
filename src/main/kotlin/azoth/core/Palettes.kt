package azoth.core

/**
 * Built-in palettes. Sources (checked 2026-12-25):
 * - One Half Dark, Solarized Dark: Windows Terminal `defaults.json` (microsoft/terminal, main). Solarized has no selection
 *   colour there, so base02 is used.
 * - Dracula: iTerm2-Color-Schemes (mbadolato), cross-checked against draculatheme.com.
 * - Azoth default: black, white, terminal green for Azoth's own chrome; the 16 ANSI colours are Windows Terminal's
 *   Campbell, so programs (Claude Code warnings use yellow) keep their meaning.
 * Order of ANSI: black, red, green, yellow, blue, magenta, cyan, white, then the 8 bright ones.
 */
object Palettes {
    private fun p(name: String, bg: String, fg: String, cursor: String, sel: String, ansi: String) =
        Palette(name, TermColors(bg, fg, cursor, sel, ansi.trim().split(Regex("\\s+"))))

    val azoth = p(
        "Azoth default", "#000000", "#FFFFFF", "#6EE86A", "#1F5C2E",
        "#0C0C0C #C50F1F #13A10E #C19C00 #0037DA #881798 #3A96DD #CCCCCC #767676 #E74856 #16C60C #F9F1A5 #3B78FF #B4009E #61D6D6 #F2F2F2",
    )
    val oneHalfDark = p(
        "One Half Dark", "#282C34", "#DCDFE4", "#FFFFFF", "#474E5D",
        "#282C34 #E06C75 #98C379 #E5C07B #61AFEF #C678DD #56B6C2 #DCDFE4 #5A6374 #E06C75 #98C379 #E5C07B #61AFEF #C678DD #56B6C2 #DCDFE4",
    )
    val solarizedDark = p(
        "Solarized Dark", "#002B36", "#839496", "#FFFFFF", "#073642",
        "#002B36 #DC322F #859900 #B58900 #268BD2 #D33682 #2AA198 #EEE8D5 #073642 #CB4B16 #586E75 #657B83 #839496 #6C71C4 #93A1A1 #FDF6E3",
    )
    val dracula = p(
        "Dracula", "#282A36", "#F8F8F2", "#F8F8F2", "#44475A",
        "#21222C #FF5555 #50FA7B #F1FA8C #BD93F9 #FF79C6 #8BE9FD #F8F8F2 #6272A4 #FF6E6E #69FF94 #FFFFA5 #D6ACFF #FF92DF #A4FFFF #FFFFFF",
    )

    /** Menu order: the default first. */
    val all = listOf(azoth, oneHalfDark, solarizedDark, dracula)

    fun byName(name: String?): Palette? = all.firstOrNull { it.name == name }

    /** The built-in palette with exactly these colours, if any. */
    fun matching(c: TermColors): Palette? = all.firstOrNull { it.colors.sameAs(c) }
}
