package azoth.colors

import azoth.core.TermColors

/** The 20 editable values in order: background, text, cursor, selection, then ANSI 0-15. */
internal fun TermColors.fields() = listOf(background, foreground, cursor, selection) + ansi

internal fun TermColors.withField(i: Int, hex: String) = when (i) {
    0 -> copy(background = hex)
    1 -> copy(foreground = hex)
    2 -> copy(cursor = hex)
    3 -> copy(selection = hex)
    else -> withAnsi(i - 4, hex)
}
