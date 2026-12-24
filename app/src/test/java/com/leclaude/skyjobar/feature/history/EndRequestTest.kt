package com.leclaude.skyjobar.feature.history

import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.domain.model.GameMode
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.model.RoundInput
import com.leclaude.skyjobar.testing.SampleGames
import com.leclaude.skyjobar.testing.SampleGames.round
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class EndRequestTest {

    private val classic = GameMode.CLASSIC.settings

    private fun request(settings: GameSettings, vararg rounds: RoundInput) =
        EndRequest.of(SampleGames.game(settings, *rounds, playerCount = 3), EndAction.RESUME)

    @Test
    fun `a game that can go on needs no new end`() {
        assertNull(request(classic, round(10, 20, 30)))
        assertNull(request(classic.copy(end = GameEnd.RoundCount(2)), round(10, 20, 30)))
    }

    @Test
    fun `a reached limit asks for a higher one, above every total`() {
        val request = assertNotNull(request(classic, round(10, 80, 90), round(10, 20, 70)))
        val limits = assertNotNull(request.limits)
        assertNull(request.rounds)
        assertEquals(170, limits.minimum)
        assertEquals(listOf(150 to false, 200 to true, 250 to true), limits.choices.map { it.value to it.valid })
        assertEquals(200, limits.default)
        assertEquals(GameEnd.PointLimit(170), request.newEnd(170, null))
        assertNull(request.newEnd(null, null))
    }

    @Test
    fun `a survival game may restart with a total equal to the limit`() {
        val request = assertNotNull(request(GameMode.SURVIVAL.settings, round(10, 120, 143 - 13)))
        assertEquals(120, request.limits?.minimum)
    }

    @Test
    fun `reached rounds ask for one, three, five or more rounds`() {
        val rounds = arrayOf(round(10, 20, 30), round(10, 20, 30))
        val byRounds = assertNotNull(request(classic.copy(end = GameEnd.RoundCount(2)), *rounds))
        assertEquals(listOf(3, 5, 7), byRounds.rounds?.choices?.map { it.value })
        assertEquals(GameEnd.RoundCount(5), byRounds.newEnd(null, 5))

        val capped = assertNotNull(request(classic.copy(end = GameEnd.PointLimit(100, maxRounds = 2)), *rounds))
        assertNull(capped.limits)
        assertEquals(GameEnd.PointLimit(100, maxRounds = 3), capped.newEnd(null, 3))
    }

    @Test
    fun `both ends can be asked at once`() {
        val both = classic.copy(end = GameEnd.PointLimit(100, maxRounds = 1))
        val request = assertNotNull(request(both, round(10, 20, 110)))
        assertNull(request.newEnd(150, null))
        assertEquals(GameEnd.PointLimit(150, maxRounds = 2), request.newEnd(150, 2))
    }
}
