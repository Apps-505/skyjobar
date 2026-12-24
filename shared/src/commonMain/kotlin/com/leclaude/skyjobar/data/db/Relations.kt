package com.leclaude.skyjobar.data.db

import androidx.room3.Embedded
import androidx.room3.Relation

data class RoundWithScores(
    @Embedded val round: RoundEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["round_id"])
    val scores: List<RoundScoreEntity>,
)

data class SetupChangeWithPlayers(
    @Embedded val change: SetupChangeEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["change_id"])
    val players: List<SetupChangePlayerEntity>,
)

/** Une partie avec ses joueurs, ses manches et ses changements de paramètres, lue en une seule transaction. */
data class GameWithDetails(
    @Embedded val game: GameEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["game_id"])
    val players: List<GamePlayerEntity>,
    @Relation(entity = RoundEntity::class, parentColumns = ["id"], entityColumns = ["game_id"])
    val rounds: List<RoundWithScores>,
    @Relation(parentColumns = ["id"], entityColumns = ["game_id"])
    val usedKits: List<UsedKitEntity> = emptyList(),
    @Relation(entity = SetupChangeEntity::class, parentColumns = ["id"], entityColumns = ["game_id"])
    val changes: List<SetupChangeWithPlayers> = emptyList(),
)
