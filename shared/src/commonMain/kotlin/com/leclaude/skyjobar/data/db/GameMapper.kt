package com.leclaude.skyjobar.data.db

import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.domain.model.RoundInput
import com.leclaude.skyjobar.domain.rules.FinishState
import com.leclaude.skyjobar.domain.rules.GameSetup
import com.leclaude.skyjobar.domain.rules.RoundRecord
import com.leclaude.skyjobar.domain.rules.SavedGame
import com.leclaude.skyjobar.domain.rules.SetupChange

/** Conversion entre les lignes de la base et les parties du domaine. */
object GameMapper {

    fun toDomain(details: GameWithDetails): SavedGame {
        val game = details.game
        return SavedGame(
            id = game.id,
            createdAt = game.createdAt,
            setup = GameSetup(
                players = details.players.sortedBy { it.seat }.map { PlayerId(it.playerId) },
                settings = SettingsMapper.toDomain(game.settings),
            ),
            records = details.rounds.sortedBy { it.round.number }.map(::toRecord),
            finish = game.finishedAt?.let { FinishState(at = it, manual = game.finishedManually) },
            sourceGameId = game.sourceGameId,
            usedKits = details.usedKits.map { PlayerId(it.playerId) }.toSet(),
            lastActivityAt = game.lastActivityAt,
            changes = details.changes.map(::toChange).sortedBy { it.beforeRound },
        )
    }

    fun toChange(details: SetupChangeWithPlayers): SetupChange {
        val players = details.players.sortedBy { it.seat }
        return SetupChange(
            beforeRound = details.change.beforeRound,
            setup = GameSetup(
                players = players.map { PlayerId(it.playerId) },
                settings = SettingsMapper.toDomain(details.change.settings),
            ),
            arrivals = players.mapNotNull { player -> player.arrivalScore?.let { PlayerId(player.playerId) to it } }
                .toMap(),
        )
    }

    /** Ligne d'un changement ; l'identifiant est attribué à l'insertion. */
    fun toChangeEntity(gameId: Long, change: SetupChange): SetupChangeEntity = SetupChangeEntity(
        gameId = gameId,
        beforeRound = change.beforeRound,
        settings = SettingsMapper.toColumns(change.setup.settings),
    )

    /** Joueurs d'un changement ; `changeId` est complété à l'insertion. */
    fun toChangePlayerEntities(change: SetupChange): List<SetupChangePlayerEntity> =
        change.setup.players.mapIndexed { seat, player ->
            SetupChangePlayerEntity(
                changeId = 0,
                seat = seat,
                playerId = player.value,
                arrivalScore = change.arrivals[player],
            )
        }

    fun toRecord(round: RoundWithScores): RoundRecord = RoundRecord(
        input = RoundInput(
            scores = round.scores.associate { PlayerId(it.playerId) to it.cards },
            closer = PlayerId(round.round.closerId),
        ),
        inherited = round.round.inherited,
    )

    /** Ligne de manche ; l'identifiant est attribué à l'insertion. */
    fun toRoundEntity(gameId: Long, number: Int, record: RoundRecord): RoundEntity = RoundEntity(
        gameId = gameId,
        number = number,
        inherited = record.inherited,
        closerId = record.input.closer.value,
    )

    /** Scores d'une manche ; `roundId` est complété à l'insertion. */
    fun toScoreEntities(input: RoundInput): List<RoundScoreEntity> =
        input.scores.map { (player, cards) -> RoundScoreEntity(roundId = 0, playerId = player.value, cards = cards) }
}
