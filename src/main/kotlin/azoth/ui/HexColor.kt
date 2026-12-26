package azoth.ui

import androidx.compose.ui.graphics.Color
import azoth.colors.Hex

/** The opaque Compose colour for "#RRGGBB"; [fallback] (black) when the text is not valid. */
fun hexColor(hex: String, fallback: Color = Color.Black): Color = Hex.parse(hex)?.let { Color(it or (0xFF shl 24)) } ?: fallback
