package com.leclaude.skyjobar.data.backup

import androidx.compose.foundation.layout.size
import com.leclaude.skyjobar.data.settings.BackupSettings
import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.rules.FinishState
import com.leclaude.skyjobar.domain.rules.GameSetup
import com.leclaude.skyjobar.domain.rules.SavedGame
import com.leclaude.skyjobar.domain.rules.SetupChange
import com.leclaude.skyjobar.testing.SampleGames
import com.leclaude.skyjobar.testing.SampleGames.ids
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class BackupMapperTest {

    private val game = SampleGames.skyjobar().copy(createdAt = 1_000, lastActivityAt = 1_500, usedKits = setOf(ids[0]))
    private val text = encode(game)

    private fun encode(vararg games: SavedGame) =
        BackupMapper.encode(SampleGames.players, games.toList(), exportedAt = 3_000)

    private fun refusal(text: String) = assertFailsWith<BackupException> { BackupMapper.decode(text) }.error

    @Test
    fun `export then import gives back the same players and games`() {
        val finished = SampleGames.survival().copy(id = 2, finish = FinishState(1_500, manual = true))
        val copy = SampleGames.skyjobar().let { source ->
            val setup = GameSetup(listOf(ids[4], ids[0], ids[1]), GameSettings(GameEnd.RoundCount(8)))
            source.copy(
                id = 3,
                sourceGameId = 1,
                records = source.records.map { it.copy(inherited = true) },
                changes = listOf(SetupChange(beforeRound = 5, setup = setup, arrivals = mapOf(ids[4] to 40))),
            )
        }
        val content = BackupMapper.decode(encode(game, finished, copy))
        assertEquals(SampleGames.players.map { ImportedPlayer(it.id, it.name, it.icon) }, content.players)
        assertEquals(listOf(game, finished, copy), content.games)
    }

    @Test
    fun `unknown fields are ignored, other files are refused`() {
        assertEquals(1, BackupMapper.decode(text.replaceFirst("{", "{\n  \"comment\": \"ajouté\",")).games.size)
        assertEquals(BackupError.NOT_A_BACKUP, refusal("pas du JSON"))
        assertEquals(BackupError.NOT_A_BACKUP, refusal("{}"))
    }

    @Test
    fun `a papayo-reloaded backup is refused, even with players only`() {
        val playersOnly = """{"format": "papayoo-reloaded", "version": 1, "exportedAt": 1,
            "players": [{"id": 1, "name": "Camille", "icon": "fox"}], "games": []}"""
        assertEquals(BackupError.NOT_A_BACKUP, refusal(playersOnly))
        // Même contenu avec le format de Skyjobar : accepté, c'est donc bien le format qui décide.
        assertEquals(1, BackupMapper.decode(playersOnly.replace("papayoo-reloaded", "skyjobar")).players.size)
    }

    @Test
    fun `a newer version is recognised even if its content changed`() {
        assertEquals(BackupError.NEWER_VERSION, refusal("""{"format": "skyjobar", "version": 99, "tables": []}"""))
    }

    @Test
    fun `a damaged file is refused as a whole`() {
        val damaged = listOf(
            // Score impossible avec 12 cartes, puis score d'un joueur absent.
            text.replaceFirst("\"cards\": 31", "\"cards\": 200"),
            text.replaceFirst(Regex("\"closer\": \\d+"), "\"closer\": 5"),
            // Joueur inconnu à la table, réglages sans fin de partie, champ obligatoire manquant.
            text.replaceFirst(Regex("\"seats\": \\[\\s*1"), "\"seats\": [ 77"),
            text.replaceFirst("\"pointLimit\": 100", "\"pointLimit\": null"),
            text.replaceFirst(Regex("\"createdAt\": \\d+,"), ""),
            text.replaceFirst("\"name\": \"Paul\"", "\"name\": \"camille\""),
        )
        damaged.forEach {
            assert(it != text) { "Le fichier d'essai n'a pas été abîmé" }
            assertEquals(BackupError.INVALID_CONTENT, refusal(it))
        }
    }

    @Test
    fun `the reminder waits 30 days and needs something new`() {
        val day = BackupReminder.DAY_MS
        val games = listOf(game.copy(createdAt = 0, lastActivityAt = 10 * day))
        // Jamais exporté : compté depuis la première partie.
        assertNull(BackupReminder.check(29 * day, BackupSettings(), games))
        assertEquals(BackupReminder.Reminder(null), BackupReminder.check(30 * day, BackupSettings(), games))
        // Exporté après la dernière activité : rien de nouveau.
        assertNull(BackupReminder.check(90 * day, BackupSettings(lastExportAt = 20 * day), games))
        // Exporté avant : rappel 30 jours après l'export, sauf s'il est reporté.
        val exported = BackupSettings(lastExportAt = 5 * day)
        assertEquals(BackupReminder.Reminder(35), assertNotNull(BackupReminder.check(40 * day, exported, games)))
        assertNull(BackupReminder.check(40 * day, exported.copy(snoozedUntil = 41 * day), games))
        assertNull(BackupReminder.check(400 * day, BackupSettings(), emptyList()))
        // Sauvegarde automatique active : pas de rappel.
        assertNull(BackupReminder.check(30 * day, BackupSettings(), games, autoBackupActive = true))
    }
}
