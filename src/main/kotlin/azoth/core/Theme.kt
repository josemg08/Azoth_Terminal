package azoth.core

import kotlinx.serialization.Serializable

/** A theme the user saved: terminal colours, tab colours and icon, under a name. */
@Serializable
data class Theme(val name: String, val colors: TermColors, val look: TabLook = TabLook()) {
    val isValid: Boolean get() = ThemeName.isValid(name) && colors.isValid && look.isValid

    fun matches(c: TermColors, l: TabLook) = colors.sameAs(c) && look == l
}

object ThemeName {
    const val MAX = 25

    /** 1 to [MAX] characters, not blank, and not the name of a built-in palette. */
    fun isValid(name: String) =
        name.isNotBlank() && name.length <= MAX && Palettes.all.none { it.name.equals(name.trim(), ignoreCase = true) }
}

/** [t] replaces the theme with the same name (any letter case) where it is; a new one goes last. */
fun List<Theme>.saving(t: Theme): List<Theme> {
    val i = indexOfFirst { it.name.equals(t.name, ignoreCase = true) }
    return if (i < 0) this + t else toMutableList().also { it[i] = t }
}
