package azoth.core

import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

/** "#RRGGBB" (opaque) or "#RRGGBBAA" (AA = alpha) for the icon colour. */
object IconColor {
    private val re = Regex("^#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?$")
    fun isValid(s: String) = re.matches(s)

    /** ARGB int (0xAARRGGBB), or null when [s] is not a valid icon colour. */
    fun parse(s: String): Int? {
        if (!isValid(s)) return null
        val rgb = s.substring(1, 7).toInt(16)
        val a = if (s.length == 9) s.substring(7, 9).toInt(16) else 255
        return (a shl 24) or rgb
    }

    fun opaque(argb: Int): Int = argb or (0xFF shl 24)
}

/** A stored icon's file name: the SHA-256 of its bytes plus ".svg". Nothing else is ever opened or deleted. */
object IconName {
    private val safe = Regex("^[0-9a-f]{64}\\.svg$")
    fun isSafe(s: String) = safe.matches(s)
}

/**
 * What a tab looks like besides its terminal colours: tab bar colours (active state) and the icon.
 * [icon] is a file name in the icon store (sha256 + ".svg"), never a path. [iconColor] has alpha for the watermark;
 * the small tab icon uses it opaque.
 */
@Serializable
data class TabLook(
    val tabBackground: String = "#0C0C0C",
    val tabText: String = "#FFFFFF",
    val icon: String? = null,
    val iconColor: String = "#6EE86A40",
) {
    val isValid: Boolean
        get() = Hex.isValid(tabBackground) && Hex.isValid(tabText) && IconColor.isValid(iconColor) &&
            (icon == null || IconName.isSafe(icon))

    /** The pin marker's colour (opaque ARGB): the icon colour when the tab has an icon, else null (the caller keeps its own). */
    fun pinArgb(): Int? = if (icon == null) null else IconColor.parse(iconColor)?.let(IconColor::opaque)

    /** This look, or the default one when something in it is invalid (a hand-edited file). */
    fun orDefault(): TabLook = if (isValid) this else TabLook()
}

/** Inactive and hover shades of a tab, derived from the chosen colours. The active tab uses the colours as chosen. */
object TabShade {
    private const val INACTIVE_TO_BLACK = 0.6
    private const val INACTIVE_TEXT_TO_BLACK = 0.5
    private const val HOVER_LIFT = 0.12

    fun blend(from: String, toward: String, t: Double): String {
        val a = Hex.parse(from) ?: 0
        val b = Hex.parse(toward) ?: 0
        fun ch(shift: Int): Int {
            val x = (a shr shift) and 255
            val y = (b shr shift) and 255
            return (x + (y - x) * t).roundToInt().coerceIn(0, 255)
        }
        return Hex.format((ch(16) shl 16) or (ch(8) shl 8) or ch(0))
    }

    fun inactiveBg(look: TabLook) = blend(look.tabBackground, "#000000", INACTIVE_TO_BLACK)
    fun inactiveText(look: TabLook) = blend(look.tabText, "#000000", INACTIVE_TEXT_TO_BLACK)

    /** Hover: the inactive shade lifted a little toward the text colour (visible on near-black backgrounds too). */
    fun hoverBg(look: TabLook) = blend(inactiveBg(look), look.tabText, HOVER_LIFT)
}
