package azoth.ui

import azoth.core.Palettes
import androidx.compose.ui.graphics.Color

/** Window chrome colours: terminal colours only (black, white, terminal green, greys). Never yellow, never a white surface. */
object Chrome {
    private val brand = Palettes.azoth.colors
    val black = Color.Black
    val text = Color.White
    val dim = hexColor(brand.ansi[8])
    val green = hexColor(brand.cursor)
    val darkGreen = hexColor(brand.selection)
    val panel = Color(0x0C, 0x0C, 0x0C)
    val hover = Color(0x1C, 0x1C, 0x1C)
}
