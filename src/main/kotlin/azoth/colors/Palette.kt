package azoth.colors

import azoth.core.TermColors

/** A named, built-in colour set. */
data class Palette(val name: String, val colors: TermColors)

object AnsiNames {
    val all = listOf(
        "Black", "Red", "Green", "Yellow", "Blue", "Magenta", "Cyan", "White",
        "Bright black", "Bright red", "Bright green", "Bright yellow", "Bright blue", "Bright magenta", "Bright cyan", "Bright white",
    )
}
