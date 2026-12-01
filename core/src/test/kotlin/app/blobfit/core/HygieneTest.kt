package app.blobfit.core

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/** Rules for the source itself, so the code stays consistent as it grows. */
class HygieneTest {
    private val sources = File("src/main/kotlin").walk().filter { it.extension == "kt" }.toList()

    @Test fun colorsLiveInThePalette() {
        // A 32 bit ARGB literal (0xAARRGGBB) anywhere but Gfx.kt is a color that skipped Pal.
        val argb = Regex("""0x[0-9A-Fa-f]{8}\b""")
        val bad = sources.filter { it.name != "Gfx.kt" }.flatMap { f ->
            f.readLines().mapIndexedNotNull { i, l -> if (argb.containsMatchIn(l)) "${f.name}:${i + 1}" else null }
        }
        assertTrue(sources.isNotEmpty(), "run from the core folder")
        assertTrue(bad.isEmpty(), "color literals outside Gfx.kt: $bad")
    }

    @Test fun noLongDashes() {
        val bad = sources.filter { it.readText().contains('—') }.map { it.name }
        assertTrue(bad.isEmpty(), "long dashes in $bad")
    }

    @Test fun noTodosInShippedCode() {
        val bad = sources.flatMap { f ->
            f.readLines().mapIndexedNotNull { i, l -> if (Regex("""\b(TODO|FIXME|XXX)\b""").containsMatchIn(l)) "${f.name}:${i + 1}" else null }
        }
        assertTrue(bad.isEmpty(), "open TODOs: $bad")
    }
}
