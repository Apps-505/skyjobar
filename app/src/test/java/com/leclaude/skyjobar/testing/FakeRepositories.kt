package com.leclaude.skyjobar.testing

import androidx.compose.foundation.layout.size
import com.leclaude.skyjobar.data.repository.GameRepository
import com.leclaude.skyjobar.data.repository.LastSetup
import com.leclaude.skyjobar.data.repository.PlayerNameError
import com.leclaude.skyjobar.data.repository.PlayerRepository
import com.leclaude.skyjobar.data.settings.BackupSettings
import com.leclaude.skyjobar.data.settings.SettingsRepository
import com.leclaude.skyjobar.data.settings.ThemeMode
import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.domain.model.GameMode
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.model.Player
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.domain.model.RoundInput
import com.leclaude.skyjobar.domain.rules.FinishState
import com.leclaude.skyjobar.domain.rules.GameEdit
import com.leclaude.skyjobar.domain.rules.GameEditing
import com.leclaude.skyjobar.domain.rules.GameSetup
import com.leclaude.skyjobar.domain.rules.RoundRecord
import com.leclaude.skyjobar.domain.rules.SavedGame
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class FakePlayerRepository(initial: List<Player> = emptyList()) : PlayerRepository {
    val players = MutableStateFlow(initial)

    override fun observePlayers(): Flow<List<Player>> = players

    override suspend fun addPlayer(name: String, icon: String?): Result<Player> {
        val cleaned = name.trim()
        return when {
            cleaned.isEmpty() -> Result.failure(PlayerNameError.Blank())

            players.value.any { it.name.equals(cleaned, ignoreCase = true) } ->
                Result.failure(PlayerNameError.AlreadyUsed(cleaned))

            else -> {
                val player = Player(PlayerId(players.value.size + 1L), cleaned, icon ?: "fox")
                players.value += player
                Result.success(player)
            }
        }
    }

    override suspend fun setIcon(playerId: PlayerId, icon: String) {
        players.value = players.value.map { if (it.id == playerId) it.copy(icon = icon) else it }
    }
}

/** Faux dépôt en mémoire : ce que les écrans testés utilisent. */
class FakeGameRepository(
    private var last: LastSetup = LastSetup(emptyList(), GameMode.SKYJOBAR.settings),
    initialGames: List<SavedGame> = emptyList(),
) : GameRepository {
    val games = MutableStateFlow(initialGames)

    /** Parties rouvertes depuis l'historique, dans l'ordre. */
    val touched = mutableListOf<Long>()

    /** Fins de partie, signalées par le test. */
    val finished = MutableSharedFlow<Long>(extraBufferCapacity = 8)

    override val finishedGames: Flow<Long> = finished

    override fun observeGames(): Flow<List<SavedGame>> = games

    override fun observeGame(gameId: Long): Flow<SavedGame?> =
        games.map { list -> list.firstOrNull { it.id == gameId } }

    override suspend fun createGame(players: List<PlayerId>, settings: GameSettings): Long {
        last = LastSetup(players, settings)
        val id = games.value.size + 1L
        games.value += SavedGame(id, createdAt = id, GameSetup(players, settings), emptyList(), finish = null)
        return id
    }

    override suspend fun lastSetup(): LastSetup = last

    override suspend fun addRound(gameId: Long, input: RoundInput) =
        update(gameId) { it.copy(records = it.records + RoundRecord(input), usedKits = emptySet()) }

    override suspend fun replaceLastRound(gameId: Long, input: RoundInput) =
        update(gameId) { it.copy(records = it.records.dropLast(1) + RoundRecord(input)) }

    override suspend fun deleteLastRound(gameId: Long) = update(gameId) { it.copy(records = it.records.dropLast(1)) }

    override suspend fun setKitUsed(gameId: Long, player: PlayerId, used: Boolean) =
        update(gameId) { it.copy(usedKits = if (used) it.usedKits + player else it.usedKits - player) }

    override suspend fun finishGame(gameId: Long) =
        update(gameId) { it.copy(finish = FinishState(at = 1, manual = true)) }

    override suspend fun editGame(gameId: Long, edit: GameEdit) = update(gameId) { edited(it, edit) }

    override suspend fun resumeGame(gameId: Long, newEnd: GameEnd?) = update(gameId) { reopened(it, newEnd) }

    override suspend fun touchGame(gameId: Long) {
        touched += gameId
    }

    override suspend fun duplicateGame(gameId: Long, newEnd: GameEnd?): Long {
        val copy = games.value.first { it.id == gameId }.copy(id = games.value.maxOf { it.id } + 1)
        games.value += reopened(copy, newEnd)
        return copy.id
    }

    override suspend fun deleteGame(gameId: Long) {
        games.value = games.value.filter { it.id != gameId }
    }

    private fun reopened(game: SavedGame, newEnd: GameEnd?): SavedGame {
        val open = game.copy(finish = null)
        return newEnd?.let { edited(open, GameEditing.withEnd(open, it)) } ?: open
    }

    private fun edited(game: SavedGame, edit: GameEdit): SavedGame =
        game.copy(changes = GameEditing.base(game).changes + listOfNotNull(GameEditing.change(edit, game)))

    private fun update(gameId: Long, change: (SavedGame) -> SavedGame) {
        games.value = games.value.map { if (it.id == gameId) change(it) else it }
    }
}

/** Réglages en mémoire. */
class FakeSettingsRepository(initial: BackupSettings = BackupSettings()) : SettingsRepository {
    val backup = MutableStateFlow(initial)

    override fun observeThemeMode(): Flow<ThemeMode> = backup.map { ThemeMode.SYSTEM }

    override suspend fun setThemeMode(mode: ThemeMode) = Unit

    override fun observeBackup(): Flow<BackupSettings> = backup

    override suspend fun setLastExport(at: Long) {
        backup.value = backup.value.copy(lastExportAt = at, snoozedUntil = null)
    }

    override suspend fun snoozeBackupReminder(until: Long) {
        backup.value = backup.value.copy(snoozedUntil = until)
    }

    override suspend fun setAutoBackupUri(uri: String?) {
        backup.value = backup.value.copy(autoBackupUri = uri)
    }

    override suspend fun setProposeBackup(propose: Boolean) {
        backup.value = backup.value.copy(proposeBackup = propose)
    }

    override suspend fun setRestoreOfferDone() {
        backup.value = backup.value.copy(restoreOfferDone = true)
    }

    override suspend fun setStorageWarningShown() {
        backup.value = backup.value.copy(storageWarningShown = true)
    }
}
