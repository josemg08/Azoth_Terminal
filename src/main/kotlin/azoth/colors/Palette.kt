package azoth.colors

import kotlinx.serialization.Serializable

/** "#RRGGBB" text and the RGB int behind it. */
object Hex {
    private val re = Regex("^#[0-9A-Fa-f]{6}$")
    fun isValid(s: String) = re.matches(s)

    /** The 0xRRGGBB value, or null when [s] is not exactly "#RRGGBB". */
    fun parse(s: String): Int? = if (isValid(s)) s.substring(1).toInt(16) else null
    fun format(rgb: Int): String = "#%06X".format(rgb and 0xFFFFFF)
}

/** A full colour set for one terminal. All values are "#RRGGBB"; [ansi] has 16 entries (0-7 normal, 8-15 bright). */
@Serializable
data class TermColors(
    val background: String,
    val foreground: String,
    val cursor: String,
    val selection: String,
    val ansi: List<String>,
) {
    val isValid: Boolean
        get() = ansi.size == 16 && (listOf(background, foreground, cursor, selection) + ansi).all(Hex::isValid)

    fun withAnsi(i: Int, hex: String) = copy(ansi = ansi.mapIndexed { j, c -> if (j == i) hex else c })

    /** Same colours ignoring hex letter case. */
    fun sameAs(o: TermColors) = normalized() == o.normalized()
    private fun normalized() = copy(
        background = background.uppercase(), foreground = foreground.uppercase(),
        cursor = cursor.uppercase(), selection = selection.uppercase(), ansi = ansi.map { it.uppercase() },
    )
}

/** A named, built-in colour set. */
data class Palette(val name: String, val colors: TermColors)

object AnsiNames {
    val all = listOf(
        "Black", "Red", "Green", "Yellow", "Blue", "Magenta", "Cyan", "White",
        "Bright black", "Bright red", "Bright green", "Bright yellow", "Bright blue", "Bright magenta", "Bright cyan", "Bright white",
    )
}
