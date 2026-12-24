package com.leclaude.skyjobar.data.db

import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.domain.model.GameMode
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.domain.rules.FinishState
import com.leclaude.skyjobar.domain.rules.GameSetup
import com.leclaude.skyjobar.domain.rules.SetupChange
import org.junit.Test
import kotlin.test.assertEquals

class GameMapperTest {

    private val game = GameEntity(
        id = 9,
        createdAt = 100,
        lastActivityAt = 150,
        finishedAt = 200,
        finishedManually = true,
        sourceGameId = 3,
        settings = SettingsMapper.toColumns(GameMode.SKYJOBAR.settings),
    )

    private fun round(number: Int, closer: Long, vararg cards: Int) = RoundWithScores(
        round = RoundEntity(
            id = number.toLong(),
            gameId = 9,
            number = number,
            inherited = number == 1,
            closerId = closer,
        ),
        scores = cards.mapIndexed { index, value -> RoundScoreEntity(number.toLong(), 10L + index, value) },
    )

    @Test
    fun `players follow their seats and rounds their numbers`() {
        val saved = GameMapper.toDomain(
            GameWithDetails(
                game = game,
                players = listOf(GamePlayerEntity(9, 2, 12), GamePlayerEntity(9, 0, 10), GamePlayerEntity(9, 1, 11)),
                rounds = listOf(round(2, closer = 11, 5, 6, 7), round(1, closer = 12, 1, -2, 3)),
                usedKits = listOf(UsedKitEntity(9, 12)),
            ),
        )
        assertEquals(listOf(PlayerId(10), PlayerId(11), PlayerId(12)), saved.setup.players)
        assertEquals(GameMode.SKYJOBAR.settings, saved.setup.settings)
        assertEquals(listOf(true, false), saved.records.map { it.inherited })
        assertEquals(PlayerId(12), saved.records.first().input.closer)
        assertEquals(
            mapOf(PlayerId(10) to 1, PlayerId(11) to -2, PlayerId(12) to 3),
            saved.records.first().input.scores,
        )
        assertEquals(FinishState(at = 200, manual = true), saved.finish)
        assertEquals(3L, saved.sourceGameId)
        assertEquals(setOf(PlayerId(12)), saved.usedKits)
        assertEquals(150, saved.lastActivityAt)
    }

    @Test
    fun `a round converts back to entities`() {
        val stored = round(1, closer = 11, 1, -2, 3)
        val record = GameMapper.toRecord(stored)
        assertEquals(stored.round.copy(id = 0), GameMapper.toRoundEntity(gameId = 9, number = 1, record = record))
        assertEquals(stored.scores.map { it.copy(roundId = 0) }, GameMapper.toScoreEntities(record.input))
    }

    @Test
    fun `a change survives a round trip`() {
        val settings = GameSettings(GameEnd.RoundCount(8))
        val change = SetupChange(3, GameSetup(listOf(PlayerId(12), PlayerId(10)), settings), mapOf(PlayerId(12) to 40))
        val stored = SetupChangeWithPlayers(
            GameMapper.toChangeEntity(gameId = 9, change),
            GameMapper.toChangePlayerEntities(change).reversed(),
        )
        assertEquals(change, GameMapper.toChange(stored))
    }
}
