package com.leclaude.skyjobar.testing

import androidx.compose.foundation.layout.size
import com.leclaude.skyjobar.data.repository.GameRepository
import com.leclaude.skyjobar.data.repository.LastSetup
import com.leclaude.skyjobar.data.repository.PlayerNameError
import com.leclaude.skyjobar.data.repository.PlayerRepository
import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.domain.model.GameMode
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.model.Player
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.domain.model.RoundInput
import com.leclaude.skyjobar.domain.rules.FinishState
import com.leclaude.skyjobar.domain.rules.GameEdit
import com.leclaude.skyjobar.domain.rules.GameSetup
import com.leclaude.skyjobar.domain.rules.RoundRecord
import com.leclaude.skyjobar.domain.rules.SavedGame
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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

    override suspend fun editGame(gameId: Long, edit: GameEdit) = unsupported()

    override suspend fun resumeGame(gameId: Long, newEnd: GameEnd?) = unsupported()

    override suspend fun touchGame(gameId: Long) = unsupported()

    override suspend fun duplicateGame(gameId: Long, newEnd: GameEnd?): Long = unsupported()

    override suspend fun deleteGame(gameId: Long) = unsupported()

    private fun update(gameId: Long, change: (SavedGame) -> SavedGame) {
        games.value = games.value.map { if (it.id == gameId) change(it) else it }
    }

    private fun unsupported(): Nothing = throw UnsupportedOperationException("Non utilisé dans ces tests")
}
