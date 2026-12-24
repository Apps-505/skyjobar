package com.leclaude.skyjobar.resources

import org.junit.Test
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Règles des textes des ressources Compose Multiplatform, qui diffèrent de celles d'Android :
 * arguments toujours numérotés (`%1$d`, un `%d` seul n'est pas remplacé), pas d'échappement `\'`
 * (affiché tel quel), mêmes clés en anglais et en français.
 */
class StringResourcesTest {

    private val folder = File("../shared/src/commonMain/composeResources")
    private val files = listOf("values", "values-fr").map { File(folder, "$it/strings.xml") }

    private fun keys(file: File): Set<String> =
        Regex("""<(string|plurals|string-array) name="([^"]+)"""").findAll(file.readText()).map {
            it.groupValues[2]
        }.toSet()

    @Test
    fun formatArgumentsAreNumbered() {
        files.forEach { file ->
            val bad = file.readLines().filter { Regex("""%[sd]""").containsMatchIn(it) }
            assertTrue(bad.isEmpty(), "${file.path} : arguments non numérotés\n${bad.joinToString("\n")}")
        }
    }

    @Test
    fun noAndroidEscapes() {
        files.forEach { file ->
            val bad = file.readLines().filter { "\\'" in it || "\\\"" in it }
            assertTrue(bad.isEmpty(), "${file.path} : échappements Android\n${bad.joinToString("\n")}")
        }
    }

    @Test
    fun englishAndFrenchHaveTheSameKeys() {
        val (english, french) = files.map(::keys)
        // Le nom de l'appli n'est pas traduit.
        assertEquals(english - "app_name", french)
    }
}
