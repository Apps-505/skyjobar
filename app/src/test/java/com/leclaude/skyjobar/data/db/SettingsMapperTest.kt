package com.leclaude.skyjobar.data.db

import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.domain.model.GameMode
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.model.Variants
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SettingsMapperTest {

    private fun roundTrip(settings: GameSettings) = SettingsMapper.toDomain(SettingsMapper.toColumns(settings))

    @Test
    fun `every setting survives a round trip`() {
        // Chaque variante seule : deux colonnes interverties se verraient.
        val variants = listOf(
            Variants(closingBonus = true),
            Variants(rescue = true),
            Variants(milestoneBonus = -15),
            Variants(survival = true),
            Variants(rescueKit = true),
            Variants(identicalRow = true),
            Variants(straight = true),
            Variants(gambler = true),
            Variants(gamblerOnLastTurn = true),
            Variants(doubleDiscard = true),
        ).map { GameSettings(variants = it) }
        val ends = listOf(
            GameEnd.PointLimit(150),
            GameEnd.PointLimit(100, maxRounds = 15),
            GameEnd.RoundCount(5),
        ).map { GameSettings(end = it) }
        (variants + ends + GameMode.entries.map { it.settings }).forEach { assertEquals(it, roundTrip(it)) }
    }

    @Test
    fun `settings without any end are rejected`() {
        val columns = SettingsMapper.toColumns(GameSettings()).copy(pointLimit = null, maxRounds = null)
        assertFailsWith<IllegalStateException> { SettingsMapper.toDomain(columns) }
    }
}
