package azoth.icons

/** An SVG shipped inside the app, offered first in the Icon section. */
class BundledIcon(val title: String, private val resource: String) {
    fun bytes(): ByteArray? = BundledIcon::class.java.getResourceAsStream(resource)?.use { it.readBytes() }
}

object BundledIcons {
    val all = listOf(BundledIcon("Azoth symbol", "/icons/azoth-symbol.svg"))
}
