package com.leclaude.skyjobar.data.repository

import androidx.room3.withWriteTransaction
import com.leclaude.skyjobar.core.TimeSource
import com.leclaude.skyjobar.data.db.GameDao
import com.leclaude.skyjobar.data.db.GameEntity
import com.leclaude.skyjobar.data.db.GameMapper
import com.leclaude.skyjobar.data.db.GameWithDetails
import com.leclaude.skyjobar.data.db.LastSetupDao
import com.leclaude.skyjobar.data.db.SettingsMapper
import com.leclaude.skyjobar.data.db.SkyjobarDatabase
import com.leclaude.skyjobar.data.db.UsedKitEntity
import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.domain.model.GameMode
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.domain.model.RoundInput
import com.leclaude.skyjobar.domain.rules.GameEdit
import com.leclaude.skyjobar.domain.rules.GameEditing
import com.leclaude.skyjobar.domain.rules.GameLifecycle
import com.leclaude.skyjobar.domain.rules.GameSetup
import com.leclaude.skyjobar.domain.rules.RoundRecord
import com.leclaude.skyjobar.domain.rules.RoundRules
import com.leclaude.skyjobar.domain.rules.RoundScorer
import com.leclaude.skyjobar.domain.rules.SavedGame
import com.leclaude.skyjobar.domain.rules.SetupChange
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map

class DefaultGameRepository(
    private val database: SkyjobarDatabase,
    private val gameDao: GameDao,
    private val lastSetupDao: LastSetupDao,
    private val timeSource: TimeSource,
) : GameRepository {

    private val finished = MutableSharedFlow<Long>(extraBufferCapacity = FINISH_EVENTS_BUFFER)

    override val finishedGames: Flow<Long> = finished.asSharedFlow()

    override fun observeGames(): Flow<List<SavedGame>> =
        gameDao.observeAll().map { games -> games.map(GameMapper::toDomain) }

    override fun observeGame(gameId: Long): Flow<SavedGame?> =
        gameDao.observe(gameId).map { it?.let(GameMapper::toDomain) }

    override suspend fun createGame(players: List<PlayerId>, settings: GameSettings): Long {
        val setup = GameSetup(players, settings)
        val columns = SettingsMapper.toColumns(settings)
        val seating = setup.players.map { it.value }
        return database.withWriteTransaction {
            lastSetupDao.save(columns, seating)
            val now = timeSource.now()
            gameDao.createGame(
                GameEntity(
                    createdAt = now,
                    lastActivityAt = now,
                    finishedAt = null,
                    finishedManually = false,
                    sourceGameId = null,
                    settings = columns,
                ),
                seating,
            )
        }
    }

    override suspend fun lastSetup(): LastSetup = LastSetup(
        players = lastSetupDao.players().map(::PlayerId),
        settings = lastSetupDao.settings()?.let { SettingsMapper.toDomain(it.settings) } ?: GameMode.SKYJOBAR.settings,
    )

    override suspend fun addRound(gameId: Long, input: RoundInput) = finishing(gameId) {
        val (details, game) = load(gameId)
        require(!game.isFinished) { "La partie $gameId est terminée" }
        requireValid(input, game.progress.nextRound)
        val record = RoundRecord(input)
        gameDao.insertRoundWithScores(
            GameMapper.toRoundEntity(gameId, game.records.size + 1, record),
            GameMapper.toScoreEntities(input),
        )
        gameDao.clearUsedKits(gameId)
        save(details.game, game.copy(records = game.records + record))
    }

    override suspend fun replaceLastRound(gameId: Long, input: RoundInput) = finishing(gameId) {
        val (details, game) = load(gameId)
        val old = lastRound(details)
        // La manche corrigée garde ses propres règles (joueurs, variantes).
        requireValid(input, game.progress.rounds.last().rules)
        val record = game.records.last().copy(input = input)
        gameDao.replaceRound(
            oldRoundId = old.id,
            round = GameMapper.toRoundEntity(gameId, old.number, record),
            scores = GameMapper.toScoreEntities(input),
        )
        gameDao.clearUsedKits(gameId)
        save(details.game, game.copy(records = game.records.dropLast(1) + record))
    }

    override suspend fun deleteLastRound(gameId: Long) = finishing(gameId) {
        val (details, game) = load(gameId)
        val last = lastRound(details)
        gameDao.deleteRound(last.id)
        // Un changement prévu après la manche supprimée ne précède plus aucune manche.
        gameDao.deleteChangesFrom(gameId, last.number + 1)
        gameDao.clearUsedKits(gameId)
        val changes = game.changes.filter { it.beforeRound <= last.number }
        save(details.game, game.copy(records = game.records.dropLast(1), changes = changes))
    }

    override suspend fun setKitUsed(gameId: Long, player: PlayerId, used: Boolean) = database.withWriteTransaction {
        val (_, game) = load(gameId)
        require(!game.isFinished && player in game.progress.kitHolders) { "Ce joueur n'a pas de kit de secours" }
        if (used) {
            gameDao.insertUsedKit(UsedKitEntity(gameId, player.value))
        } else {
            gameDao.deleteUsedKit(gameId, player.value)
        }
        gameDao.touch(gameId, timeSource.now())
    }

    override suspend fun editGame(gameId: Long, edit: GameEdit) = database.withWriteTransaction {
        val (_, game) = load(gameId)
        require(!game.isFinished) { "La partie $gameId est terminée" }
        applyEdit(game, edit)
        gameDao.touch(gameId, timeSource.now())
    }

    override suspend fun finishGame(gameId: Long) = finishing(gameId) {
        val (details, game) = load(gameId)
        require(!game.isFinished) { "La partie $gameId est déjà terminée" }
        gameDao.updateGame(details.game.copy(finishedAt = timeSource.now(), finishedManually = true))
        true
    }

    override suspend fun resumeGame(gameId: Long, newEnd: GameEnd?) = database.withWriteTransaction {
        val (details, game) = load(gameId)
        require(game.isFinished) { "La partie $gameId est déjà en cours" }
        reopen(game, newEnd)
        gameDao.updateGame(
            details.game.copy(finishedAt = null, finishedManually = false, lastActivityAt = timeSource.now()),
        )
    }

    override suspend fun touchGame(gameId: Long) = gameDao.touch(gameId, timeSource.now())

    override suspend fun duplicateGame(gameId: Long, newEnd: GameEnd?): Long = database.withWriteTransaction {
        val (details, game) = load(gameId)
        val now = timeSource.now()
        val copyId = gameDao.createGame(
            details.game.copy(
                id = 0,
                createdAt = now,
                lastActivityAt = now,
                finishedAt = null,
                finishedManually = false,
                sourceGameId = gameId,
            ),
            game.setup.players.map { it.value },
        )
        game.records.forEachIndexed { index, record ->
            gameDao.insertRoundWithScores(
                GameMapper.toRoundEntity(copyId, index + 1, record.copy(inherited = true)),
                GameMapper.toScoreEntities(record.input),
            )
        }
        game.changes.forEach { insertChange(copyId, it) }
        reopen(game.copy(id = copyId), newEnd)
        copyId
    }

    override suspend fun deleteGame(gameId: Long) = database.withWriteTransaction {
        val (details, _) = load(gameId)
        val ownRounds = details.rounds.associate { it.round.number to it.round.inherited }
        gameDao.copiesOf(gameId).forEach { copy ->
            copy.rounds
                .filter { it.round.inherited && ownRounds[it.round.number] == false }
                .forEach { gameDao.setRoundInherited(it.round.id, inherited = false) }
        }
        gameDao.deleteGame(gameId)
    }

    private suspend fun load(gameId: Long): Pair<GameWithDetails, SavedGame> {
        val details = requireNotNull(gameDao.get(gameId)) { "Partie $gameId introuvable" }
        return details to GameMapper.toDomain(details)
    }

    private fun lastRound(details: GameWithDetails) =
        requireNotNull(details.rounds.maxByOrNull { it.round.number }?.round) { "La partie n'a aucune manche" }

    /** Applique [newEnd] s'il est fourni, puis vérifie que la partie peut continuer. */
    private suspend fun reopen(game: SavedGame, newEnd: GameEnd?) {
        if (newEnd == null) {
            require(!game.progress.isOver) { "Une nouvelle limite ou un nouveau nombre de manches est nécessaire" }
        } else {
            applyEdit(game, GameEditing.withEnd(game, newEnd))
        }
    }

    private suspend fun applyEdit(game: SavedGame, edit: GameEdit) {
        val change = GameEditing.change(edit, game)
        gameDao.deleteChangesFrom(game.id, game.records.size + 1)
        change?.let { insertChange(game.id, it) }
    }

    private suspend fun insertChange(gameId: Long, change: SetupChange) = gameDao.insertChangeWithPlayers(
        GameMapper.toChangeEntity(gameId, change),
        GameMapper.toChangePlayerEntities(change),
    )

    /**
     * Enregistre l'activité et l'état de fin recalculé d'après les manches de [updated].
     * @return true si la partie vient de se terminer.
     */
    private suspend fun save(entity: GameEntity, updated: SavedGame): Boolean {
        val now = timeSource.now()
        val finish = GameLifecycle.finishAfterChange(updated.progress, updated.finish, now)
        gameDao.updateGame(
            entity.copy(finishedAt = finish?.at, finishedManually = finish?.manual ?: false, lastActivityAt = now),
        )
        return updated.finish == null && finish != null
    }

    /**
     * Exécute [block] dans une transaction ; s'il renvoie true (partie terminée), le signale sur [finishedGames]
     * une fois la transaction validée, pour que la sauvegarde de fin de partie lise les données à jour.
     */
    private suspend fun finishing(gameId: Long, block: suspend () -> Boolean) {
        if (database.withWriteTransaction { block() }) finished.tryEmit(gameId)
    }

    private fun requireValid(input: RoundInput, rules: RoundRules) {
        val errors = RoundScorer.validate(input, rules.players)
        require(errors.isEmpty()) { "Saisie de manche invalide : $errors" }
    }

    private companion object {
        const val FINISH_EVENTS_BUFFER = 8
    }
}
