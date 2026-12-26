package azoth.colors

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import azoth.tabs.Label
import azoth.ui.Chrome
import azoth.ui.Fib

@Composable
internal fun SectionLabel(text: String) {
    Box(Modifier.height(Fib.d21), contentAlignment = Alignment.CenterStart) { Label(text, Chrome.green, 12.sp) }
}

@Composable
internal fun DialogButton(text: String, enabled: Boolean = true, strong: Boolean = false, width: Dp? = null, onClick: () -> Unit) {
    Box(
        Modifier.width(width ?: if (text.length > 8) Fib.d144 else Fib.d89).height(Fib.d34 - Fib.d3)
            .background(if (strong && enabled) Chrome.darkGreen else Chrome.panel)
            .border(1.dp, if (enabled) Chrome.green else Chrome.dim)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) { Label(text, if (enabled) Chrome.text else Chrome.dim, 13.sp) }
}
