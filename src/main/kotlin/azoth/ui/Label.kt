package azoth.ui

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit

/** The one text element of Azoth's own chrome: monospace, one line, unless told otherwise. */
@Composable
internal fun Label(
    text: String, color: Color, fontSize: TextUnit, modifier: Modifier = Modifier,
    maxLines: Int = 1, overflow: TextOverflow = TextOverflow.Clip, fontFamily: FontFamily = FontFamily.Monospace,
) = BasicText(text, modifier, TextStyle(color = color, fontSize = fontSize, fontFamily = fontFamily), overflow = overflow, maxLines = maxLines)
