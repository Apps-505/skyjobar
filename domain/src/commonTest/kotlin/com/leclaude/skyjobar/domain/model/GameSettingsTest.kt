package com.leclaude.skyjobar.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GameSettingsTest {

    @Test
    fun modesMatchTheRules() {
        assertEquals(Variants(), GameMode.CLASSIC.settings.variants)
        GameMode.entries.forEach { mode ->
            assertEquals(100, mode.settings.pointLimit)
            assertFalse(mode.settings.variants.doubleDiscard)
            assertFalse(mode.settings.variants.gamblerOnLastTurn)
        }
        val house = GameMode.SKYJOBAR.settings.variants
        assertFalse(house.survival)
        assertEquals(-10, house.milestoneBonus)
        assertTrue(house.closingBonus && house.rescue && house.rescueKit)
        assertTrue(house.identicalRow && house.straight && house.gambler)
        assertEquals(house.copy(survival = true), GameMode.SURVIVAL.settings.variants)
        assertEquals(15, GameMode.SURVIVAL.settings.end.maxRounds)
    }

    @Test
    fun invalidSettingsAreRefused() {
        assertFailsWith<IllegalArgumentException> { GameEnd.PointLimit(125) }
        assertFailsWith<IllegalArgumentException> { GameEnd.PointLimit(maxRounds = 0) }
        assertFailsWith<IllegalArgumentException> { GameEnd.RoundCount(0) }
        assertFailsWith<IllegalArgumentException> { Variants(milestoneBonus = -7) }
        assertFailsWith<IllegalArgumentException> { Variants(milestoneBonus = -30) }
    }

    @Test
    fun impossibleScoresAreDetected() {
        assertTrue(GameLimits.isPossibleScore(-17))
        assertTrue(GameLimits.isPossibleScore(142))
        assertFalse(GameLimits.isPossibleScore(-18))
        assertFalse(GameLimits.isPossibleScore(143))
    }
}
