package com.leclaude.skyjobar.data.repository

import com.leclaude.skyjobar.core.TimeSource
import com.leclaude.skyjobar.data.db.PlayerDao
import com.leclaude.skyjobar.data.db.PlayerEntity
import com.leclaude.skyjobar.domain.model.Player
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.ui.icons.PlayerIcons
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DefaultPlayerRepository(private val playerDao: PlayerDao, private val timeSource: TimeSource) :
    PlayerRepository {

    override fun observePlayers(): Flow<List<Player>> = playerDao.observeAll().map { players ->
        players.map { Player(PlayerId(it.id), it.name, it.icon) }
    }

    override suspend fun addPlayer(name: String, icon: String?): Result<Player> {
        val cleaned = name.trim()
        return when {
            cleaned.isEmpty() -> Result.failure(PlayerNameError.Blank())

            playerDao.findByName(cleaned) != null -> Result.failure(PlayerNameError.AlreadyUsed(cleaned))

            else -> {
                val chosen = icon?.takeIf { PlayerIcons.find(it) != null } ?: freeIcon()
                val id = playerDao.insert(PlayerEntity(name = cleaned, createdAt = timeSource.now(), icon = chosen))
                Result.success(Player(PlayerId(id), cleaned, chosen))
            }
        }
    }

    override suspend fun setIcon(playerId: PlayerId, icon: String) {
        require(PlayerIcons.find(icon) != null) { "Icône inconnue : $icon" }
        playerDao.updateIcon(playerId.value, icon)
    }

    private suspend fun freeIcon(): String = PlayerIcons.randomId(playerDao.getAll().map { it.icon })
}
