package azoth.ui.customize

import azoth.core.AnsiNames
import azoth.ui.Fib
import azoth.ui.SectionLabel
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

private val mainNames = listOf("Background", "Text", "Cursor", "Selection")

/** Two columns of fields: [left] and [right] are indexes into [texts] (the 20 values of [fields]). */
@Composable
private fun TwoColumns(
    leftTitle: String?, left: IntRange, right: IntRange, name: (Int) -> String, texts: List<String>, onEdit: (Int, String) -> Unit,
) {
    Row(Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
            leftTitle?.let { SectionLabel(it) }
            for (i in left) ColorField(name(i), texts[i]) { onEdit(i, it) }
        }
        Spacer(Modifier.width(Fib.d21))
        Column(Modifier.weight(1f)) {
            if (leftTitle != null) SectionLabel("")
            for (i in right) ColorField(name(i), texts[i]) { onEdit(i, it) }
        }
    }
}

@Composable
internal fun MainColorsSection(texts: List<String>, onEdit: (Int, String) -> Unit) =
    TwoColumns("Main", 0..1, 2..3, mainNames::get, texts, onEdit)

@Composable
internal fun AnsiGrid(texts: List<String>, onEdit: (Int, String) -> Unit) =
    TwoColumns(null, 4..11, 12..19, { AnsiNames.all[it - 4] }, texts, onEdit)
