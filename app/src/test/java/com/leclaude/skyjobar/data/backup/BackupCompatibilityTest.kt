package com.leclaude.skyjobar.data.backup

import androidx.compose.runtime.getValue
import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.domain.model.GameMode
import com.leclaude.skyjobar.domain.model.Player
import com.leclaude.skyjobar.domain.model.PlayerId
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Rétrocompatibilité des sauvegardes. app/src/test/resources/backups contient un fichier de référence par version
 * publiée du format (v1.json, puis v2.json…) ; ces fichiers ne sont jamais modifiés.
 * - Chaque version publiée doit rester importable.
 * - Le format produit aujourd'hui doit être exactement celui du fichier de la version courante : un changement
 *   de format oblige à incrémenter BackupFile.CURRENT_VERSION et à ajouter le fichier de la nouvelle version.
 */
class BackupCompatibilityTest {

    private fun reference(version: Int): String =
        assertNotNull(javaClass.getResource("/backups/v$version.json"), "Fichier de référence v$version.json absent")
            .readText()

    @Test
    fun everyPublishedVersionCanStillBeImported() {
        for (version in 1..BackupFile.CURRENT_VERSION) {
            val content = BackupMapper.decode(reference(version))
            assertTrue(content.players.isNotEmpty() && content.games.isNotEmpty(), "Version $version vide")
        }
    }

    @Test
    fun version1IsReadWithAllItsDetails() {
        val content = BackupMapper.decode(reference(1))
        assertEquals(
            listOf("Camille" to "fox", "Paul" to "octopus", "Léa" to null),
            content.players.map { it.name to it.icon },
        )

        val finished = content.games.single { it.id == 1L }
        assertEquals(GameMode.SURVIVAL.settings, finished.setup.settings)
        assertTrue(assertNotNull(finished.finish).manual)
        assertEquals(mapOf(PlayerId(2) to 1), finished.progress.eliminations)

        val copy = content.games.single { it.id == 2L }
        assertEquals(1L, copy.sourceGameId)
        assertEquals(listOf(true, false), copy.records.map { it.inherited })
        assertEquals(setOf(PlayerId(1)), copy.usedKits)
        val change = copy.changes.single()
        assertEquals(2, change.beforeRound)
        assertEquals(mapOf(PlayerId(3) to 20), change.arrivals)
        assertEquals(GameEnd.RoundCount(6), change.setup.settings.end)
        assertEquals(listOf(25, 32), listOf(1L, 3L).map { copy.progress.totals[PlayerId(it)] })
    }

    @Test
    fun currentFormatMatchesItsReferenceFile() {
        val text = reference(BackupFile.CURRENT_VERSION)
        val exportedAt = Json.parseToJsonElement(text).jsonObject.getValue("exportedAt").jsonPrimitive.long
        val content = BackupMapper.decode(text)
        // L'appli donne toujours une icône ; le fichier de référence montre aussi un joueur qui n'en a pas.
        val players = content.players.map { Player(it.id, it.name, it.icon ?: NO_ICON) }
        val exported = BackupMapper.encode(players, content.games, exportedAt).replace("\"$NO_ICON\"", "null")
        assertEquals(
            Json.parseToJsonElement(text),
            Json.parseToJsonElement(exported),
            "Le format de sauvegarde a changé : incrémenter BackupFile.CURRENT_VERSION, ajouter le fichier " +
                "de référence de la nouvelle version et savoir relire les précédentes.",
        )
    }

    private companion object {
        const val NO_ICON = "sans-icone"
    }
}
