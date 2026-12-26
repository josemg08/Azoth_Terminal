package azoth.core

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

/**
 * One tab's saved colours. [paletteName] is set when they are exactly a built-in palette; [basedOn] is the built-in
 * palette a customised set started from (what "Reset to palette" returns to).
 */
@Serializable
data class TabColors(
    val tabId: Int, val paletteName: String? = null, val basedOn: String? = null, val colors: TermColors,
    val look: TabLook = TabLook(),
)
