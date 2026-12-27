package azoth.ui.customize

import java.nio.file.Path

/** The native file dialog (Windows draws it in the system theme, so it may look light), filtered to .svg. Null when cancelled. */
fun chooseSvgFile(owner: java.awt.Dialog): Path? {
    val dlg = java.awt.FileDialog(owner, "Choose SVG icon", java.awt.FileDialog.LOAD)
    dlg.file = "*.svg"
    dlg.setFilenameFilter { _, n -> n.endsWith(".svg", ignoreCase = true) }
    dlg.isVisible = true
    val name = dlg.file ?: return null
    return Path.of(dlg.directory ?: "", name)
}
