package com.leclaude.skyjobar.data.backup

import com.leclaude.skyjobar.domain.model.Player
import com.leclaude.skyjobar.domain.rules.SavedGame

/** Joueurs et parties de l'application, mis au format du fichier. */
internal object BackupWriter {

    fun toFile(players: List<Player>, games: List<SavedGame>, exportedAt: Long) = BackupFile(
        exportedAt = exportedAt,
        players = players.map { BackupPlayer(it.id.value, it.name, it.icon) },
        games = games.map(::toBackupGame),
    )

    private fun toBackupGame(game: SavedGame): BackupGame = BackupGame(
        id = game.id,
        createdAt = game.createdAt,
        lastActivityAt = game.lastActivityAt,
        finishedAt = game.finish?.at,
        finishedManually = game.finish?.manual ?: false,
        sourceGameId = game.sourceGameId,
        seats = game.setup.players.map { it.value },
        settings = BackupSettingsMapper.toBackup(game.setup.settings),
        rounds = game.records.map { record ->
            BackupRound(
                closer = record.input.closer.value,
                inherited = record.inherited,
                scores = record.input.scores.map { (player, cards) -> BackupScore(player.value, cards) },
            )
        },
        usedKits = game.usedKits.map { it.value },
        changes = game.changes.map { change ->
            BackupChange(
                beforeRound = change.beforeRound,
                seats = change.setup.players.map { it.value },
                settings = BackupSettingsMapper.toBackup(change.setup.settings),
                arrivals = change.arrivals.map { (player, score) -> BackupArrival(player.value, score) },
            )
        },
    )
}
