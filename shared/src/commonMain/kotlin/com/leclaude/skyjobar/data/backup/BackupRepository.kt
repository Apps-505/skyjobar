package com.leclaude.skyjobar.data.backup

import androidx.compose.runtime.getValue
import androidx.room3.withWriteTransaction
import com.leclaude.skyjobar.core.TimeSource
import com.leclaude.skyjobar.data.db.GameDao
import com.leclaude.skyjobar.data.db.GameEntity
import com.leclaude.skyjobar.data.db.GameMapper
import com.leclaude.skyjobar.data.db.PlayerDao
import com.leclaude.skyjobar.data.db.PlayerEntity
import com.leclaude.skyjobar.data.db.SettingsMapper
import com.leclaude.skyjobar.data.db.SkyjobarDatabase
import com.leclaude.skyjobar.data.db.UsedKitEntity
import com.leclaude.skyjobar.domain.model.Player
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.domain.model.RoundInput
import com.leclaude.skyjobar.domain.rules.GameSetup
import com.leclaude.skyjobar.domain.rules.SavedGame
import com.leclaude.skyjobar.ui.icons.PlayerIcons

/** Fusionner : ajouter ce qui manque. Remplacer : effacer les données actuelles, puis importer. */
enum class ImportMode { MERGE, REPLACE }

/** Bilan d'un import : parties ajoutées, parties déjà présentes (ignorées), joueurs créés. */
data class ImportResult(val gamesAdded: Int, val gamesSkipped: Int, val playersAdded: Int)

/** Export et import de toutes les données (joueurs et parties). */
interface BackupRepository {
    /** Fichier JSON de toutes les données. */
    suspend fun export(): String

    /** Vrai si l'application contient au moins un joueur ou une partie. */
    suspend fun hasData(): Boolean

    /**
     * Importe un contenu déjà vérifié ([BackupMapper.decode]), en une transaction.
     *
     * Les joueurs sont rapprochés par leur nom (sans tenir compte de la casse) ; les autres sont créés.
     * En fusion, une partie déjà présente (même date de création, mêmes joueurs aux mêmes places) est ignorée.
     */
    suspend fun import(content: BackupContent, mode: ImportMode): ImportResult
}

class DefaultBackupRepository(
    private val database: SkyjobarDatabase,
    private val playerDao: PlayerDao,
    private val gameDao: GameDao,
    private val timeSource: TimeSource,
) : BackupRepository {

    override suspend fun export(): String = database.withWriteTransaction {
        val players = playerDao.getAll().map { Player(PlayerId(it.id), it.name, it.icon) }
        val games = gameDao.getAll().map(GameMapper::toDomain)
        BackupMapper.encode(players, games, timeSource.now())
    }

    override suspend fun hasData(): Boolean = playerDao.getAll().isNotEmpty() || gameDao.getAll().isNotEmpty()

    override suspend fun import(content: BackupContent, mode: ImportMode): ImportResult =
        database.withWriteTransaction {
            if (mode == ImportMode.REPLACE) {
                gameDao.deleteAll()
                playerDao.deleteAll()
            }
            val now = timeSource.now()
            var playersAdded = 0
            val playerIds = content.players.associate { player ->
                // Un joueur déjà présent garde son icône ; un nouveau prend celle du fichier, ou une tirée au hasard.
                val existing = playerDao.findByName(player.name)
                player.id to PlayerId(
                    existing?.id ?: playerDao.insert(
                        PlayerEntity(name = player.name, createdAt = now, icon = importedIcon(player.icon)),
                    ).also { playersAdded++ },
                )
            }
            val existingKeys = gameDao.getAll().associate { details ->
                GameKey(details.game.createdAt, details.players.sortedBy { it.seat }.map { it.playerId }) to
                    details.game.id
            }
            val gameIds = mutableMapOf<Long, Long>()
            var skipped = 0
            content.games.sortedBy { it.createdAt }.forEach { game ->
                val remapped = remap(game, playerIds)
                val existingId = existingKeys[GameKey(remapped.createdAt, remapped.setup.players.map { it.value })]
                if (existingId != null) {
                    gameIds[game.id] = existingId
                    skipped++
                } else {
                    gameIds[game.id] = insert(remapped, sourceGameId = game.sourceGameId?.let(gameIds::get))
                }
            }
            ImportResult(gamesAdded = content.games.size - skipped, gamesSkipped = skipped, playersAdded = playersAdded)
        }

    /** Icône du fichier si elle existe dans le catalogue, sinon une icône libre tirée au hasard. */
    private suspend fun importedIcon(icon: String?): String =
        icon?.takeIf { PlayerIcons.find(it) != null } ?: PlayerIcons.randomId(playerDao.getAll().map { it.icon })

    private suspend fun insert(game: SavedGame, sourceGameId: Long?): Long {
        val gameId = gameDao.createGame(
            GameEntity(
                createdAt = game.createdAt,
                lastActivityAt = game.lastActivityAt,
                finishedAt = game.finish?.at,
                finishedManually = game.finish?.manual ?: false,
                sourceGameId = sourceGameId,
                settings = SettingsMapper.toColumns(game.setup.settings),
            ),
            game.setup.players.map { it.value },
        )
        game.records.forEachIndexed { index, record ->
            gameDao.insertRoundWithScores(
                GameMapper.toRoundEntity(gameId, index + 1, record),
                GameMapper.toScoreEntities(record.input),
            )
        }
        game.changes.forEach {
            gameDao.insertChangeWithPlayers(
                GameMapper.toChangeEntity(gameId, it),
                GameMapper.toChangePlayerEntities(it),
            )
        }
        game.usedKits.forEach { gameDao.insertUsedKit(UsedKitEntity(gameId, it.value)) }
        return gameId
    }

    /** Remplace les identifiants de joueurs du fichier par ceux de la base. */
    private fun remap(game: SavedGame, ids: Map<PlayerId, PlayerId>): SavedGame {
        fun PlayerId.mapped(): PlayerId = ids.getValue(this)

        fun GameSetup.mapped(): GameSetup = copy(players = players.map { it.mapped() })
        return game.copy(
            setup = game.setup.mapped(),
            records = game.records.map { record ->
                val input = record.input
                record.copy(input = RoundInput(input.scores.mapKeys { it.key.mapped() }, input.closer.mapped()))
            },
            usedKits = game.usedKits.map { it.mapped() }.toSet(),
            changes = game.changes.map { change ->
                change.copy(setup = change.setup.mapped(), arrivals = change.arrivals.mapKeys { it.key.mapped() })
            },
        )
    }

    private data class GameKey(val createdAt: Long, val seats: List<Long>)
}
