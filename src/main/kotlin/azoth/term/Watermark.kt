package azoth.term

import java.nio.file.Path

/** The background icon of one terminal: the stored SVG file and its colour as 0xAARRGGBB. */
data class Watermark(val file: Path, val argb: Int)
