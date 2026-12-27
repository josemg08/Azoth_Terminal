package azoth.colors

import azoth.core.TermColors
/**
 * Built-in palettes. Sources (checked 2026-12-25):
 * - Campbell, One Half Dark, Tango Dark, Solarized Dark, Vintage: Windows Terminal `defaults.json` (microsoft/terminal, main).
 * - Dracula, Nord, Gruvbox Dark, Monokai (the Sublime Text scheme): iTerm2-Color-Schemes `windowsterminal folder (one json per scheme)`
 *   (mbadolato), cross-checked against each theme's own palette (draculatheme.com, nordtheme.com, morhetz/gruvbox, Monokai 272822/F8F8F2/49483E).
 * - Selection colours: from the same source when it has one; Campbell, Tango Dark, Vintage and Solarized Dark have none
 *   there, so those are chosen here (dark, readable under the text colour; Solarized uses base02).
 * - Azoth default: black, white, terminal green for Azoth's own chrome; the 16 ANSI colours are Campbell's, so programs (Claude Code warnings use yellow) keep their meaning.
 * Order of ANSI: black, red, green, yellow, blue, magenta, cyan, white, then the 8 bright ones.
 */
object Palettes {
    private fun p(name: String, bg: String, fg: String, cursor: String, sel: String, ansi: String) =
        Palette(name, TermColors(bg, fg, cursor, sel, ansi.trim().split(Regex("\\s+"))))

    val azoth = p(
        "Azoth default", "#000000", "#FFFFFF", "#6EE86A", "#1F5C2E",
        "#0C0C0C #C50F1F #13A10E #C19C00 #0037DA #881798 #3A96DD #CCCCCC #767676 #E74856 #16C60C #F9F1A5 #3B78FF #B4009E #61D6D6 #F2F2F2",
    )
    val campbell = p(
        "Campbell", "#0C0C0C", "#CCCCCC", "#FFFFFF", "#3A3A3A",
        "#0C0C0C #C50F1F #13A10E #C19C00 #0037DA #881798 #3A96DD #CCCCCC #767676 #E74856 #16C60C #F9F1A5 #3B78FF #B4009E #61D6D6 #F2F2F2",
    )
    val oneHalfDark = p(
        "One Half Dark", "#282C34", "#DCDFE4", "#FFFFFF", "#474E5D",
        "#282C34 #E06C75 #98C379 #E5C07B #61AFEF #C678DD #56B6C2 #DCDFE4 #5A6374 #E06C75 #98C379 #E5C07B #61AFEF #C678DD #56B6C2 #DCDFE4",
    )
    val tangoDark = p(
        "Tango Dark", "#000000", "#D3D7CF", "#FFFFFF", "#3D3F3A",
        "#000000 #CC0000 #4E9A06 #C4A000 #3465A4 #75507B #06989A #D3D7CF #555753 #EF2929 #8AE234 #FCE94F #729FCF #AD7FA8 #34E2E2 #EEEEEC",
    )
    val solarizedDark = p(
        "Solarized Dark", "#002B36", "#839496", "#FFFFFF", "#073642",
        "#002B36 #DC322F #859900 #B58900 #268BD2 #D33682 #2AA198 #EEE8D5 #073642 #CB4B16 #586E75 #657B83 #839496 #6C71C4 #93A1A1 #FDF6E3",
    )
    val gruvboxDark = p(
        "Gruvbox Dark", "#282828", "#EBDBB2", "#EBDBB2", "#665C54",
        "#282828 #CC241D #98971A #D79921 #458588 #B16286 #689D6A #A89984 #928374 #FB4934 #B8BB26 #FABD2F #83A598 #D3869B #8EC07C #EBDBB2",
    )
    val dracula = p(
        "Dracula", "#282A36", "#F8F8F2", "#F8F8F2", "#44475A",
        "#21222C #FF5555 #50FA7B #F1FA8C #BD93F9 #FF79C6 #8BE9FD #F8F8F2 #6272A4 #FF6E6E #69FF94 #FFFFA5 #D6ACFF #FF92DF #A4FFFF #FFFFFF",
    )
    val nord = p(
        "Nord", "#2E3440", "#D8DEE9", "#ECEFF4", "#434C5E",
        "#3B4252 #BF616A #A3BE8C #EBCB8B #81A1C1 #B48EAD #88C0D0 #E5E9F0 #596377 #BF616A #A3BE8C #EBCB8B #81A1C1 #B48EAD #8FBCBB #ECEFF4",
    )
    val monokai = p(
        "Monokai", "#272822", "#F8F8F2", "#F8F8F0", "#49483E",
        "#333333 #C4265E #86B42B #B3B42B #6A7EC8 #8C6BC8 #56ADBC #E3E3DD #666666 #F92672 #A6E22E #E2E22E #819AFF #AE81FF #66D9EF #F8F8F2",
    )
    val vintage = p(
        "Vintage", "#000000", "#C0C0C0", "#FFFFFF", "#404040",
        "#000000 #800000 #008000 #808000 #000080 #800080 #008080 #C0C0C0 #808080 #FF0000 #00FF00 #FFFF00 #0000FF #FF00FF #00FFFF #FFFFFF",
    )

    /** Menu order: the default first. */
    val all = listOf(azoth, campbell, oneHalfDark, tangoDark, solarizedDark, gruvboxDark, dracula, nord, monokai, vintage)

    fun byName(name: String?): Palette? = all.firstOrNull { it.name == name }

    /** The built-in palette with exactly these colours, if any. */
    fun matching(c: TermColors): Palette? = all.firstOrNull { it.colors.sameAs(c) }
}
