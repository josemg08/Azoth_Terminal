package azoth.ui

import androidx.compose.ui.graphics.Color
import azoth.colors.AzothPalette

/** Window chrome colours: terminal colours only (black, white, terminal green, greys). Never yellow, never a white surface. */
object Chrome {
    val black = Color.Black
    val text = Color.White
    val dim = Color(AzothPalette.grey.red, AzothPalette.grey.green, AzothPalette.grey.blue)
    val green = Color(AzothPalette.cursor.red, AzothPalette.cursor.green, AzothPalette.cursor.blue)
    val darkGreen = Color(AzothPalette.selection.red, AzothPalette.selection.green, AzothPalette.selection.blue)
    val panel = Color(0x0C, 0x0C, 0x0C)
    val hover = Color(0x1C, 0x1C, 0x1C)
}
