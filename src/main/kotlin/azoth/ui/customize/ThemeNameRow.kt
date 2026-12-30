package azoth.ui.customize

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import azoth.app.CustomizeState
import azoth.core.ThemeName
import azoth.ui.Chrome
import azoth.ui.DialogButton
import azoth.ui.Fib
import azoth.ui.Label

/** The theme's name and "Save theme". */
@Composable
internal fun ThemeNameRow(state: CustomizeState, onSave: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        BasicTextField(
            value = state.themeName, onValueChange = state::editThemeName, singleLine = true,
            textStyle = TextStyle(color = Chrome.text, fontSize = 13.sp, fontFamily = FontFamily.Monospace),
            cursorBrush = SolidColor(Chrome.green),
            modifier = Modifier.width(Fib.d233).background(Chrome.panel).border(1.dp, Chrome.dim)
                .padding(horizontal = Fib.d8, vertical = Fib.d5),
            decorationBox = { field ->
                Box { if (state.themeName.isEmpty()) Label("Theme name (max ${ThemeName.MAX})", Chrome.dim, 13.sp); field() }
            },
        )
        Spacer(Modifier.width(Fib.d13))
        DialogButton("Save theme", enabled = state.canSaveTheme, onClick = onSave)
        Spacer(Modifier.width(Fib.d13))
        state.saveError?.let { Label(it, invalid, 12.sp) }
    }
}
