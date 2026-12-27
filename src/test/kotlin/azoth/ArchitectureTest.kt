package azoth

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/** The layer and size rules of CLAUDE.md, checked on the source files themselves. */
class ArchitectureTest {
    private val main = File("src/main/kotlin/azoth")
    private val sources = main.walk().filter { it.extension == "kt" }.toList()

    /** Which azoth layers each layer may use. "root" is Main and the wiring, which may use everything. */
    private val allowed = mapOf(
        "core" to emptySet(),
        "storage" to setOf("core"),
        "icons" to setOf("core"),
        "platform" to setOf("core"),
        "term" to setOf("core", "icons"),
        "app" to setOf("core", "storage", "term"),
        "ui" to setOf("core", "app", "term", "icons"),
    )
    /** What a layer must never name, imported or written out in full. */
    private val forbidden = mapOf(
        "core" to listOf("java.awt", "javax.swing", "androidx.", "com.jediterm", "com.pty4j", "java.io.File", "java.nio.file.Files"),
        "app" to listOf("java.awt", "androidx.compose.ui", "androidx.compose.foundation", "com.jediterm", "com.pty4j", "java.io.File", "java.nio.file.Files"),
        "storage" to listOf("java.awt", "javax.swing", "androidx.", "com.jediterm", "com.pty4j"),
    )

    private fun layerOf(f: File) = f.relativeTo(main).invariantSeparatorsPath.substringBefore('/', "root")
    private fun code(f: File) = f.readText().replace(Regex("(?s)/\\*.*?\\*/"), " ").replace(Regex("(?m)//.*$"), " ")

    @Test fun noSourceFileIsLongerThan200Lines() {
        val long = File("src").walk().filter { it.extension == "kt" && it.readLines().size > 200 }.map { it.name }.toList()
        assertEquals(emptyList(), long, "split these files")
    }

    @Test fun everyFileIsInAKnownLayer() {
        assertEquals(emptyList(), sources.map(::layerOf).filter { it != "root" && it !in allowed }.distinct())
    }

    @Test fun layersOnlyDependInward() {
        val bad = sources.flatMap { f ->
            val layer = layerOf(f)
            val may = allowed[layer] ?: return@flatMap emptyList()
            Regex("(?<![\\w.])azoth\\.(\\w+)\\.").findAll(code(f)).map { it.groupValues[1] }
                .filter { it != layer && it !in may }.distinct().map { "${f.name}: $layer uses $it" }.toList()
        }
        assertEquals(emptyList(), bad)
    }

    @Test fun innerLayersStayFreeOfUiAndFiles() {
        val bad = sources.flatMap { f ->
            val names = forbidden[layerOf(f)].orEmpty()
            val text = code(f)
            names.filter { it in text }.map { "${f.name}: $it" }
        }
        assertEquals(emptyList(), bad)
    }
}
