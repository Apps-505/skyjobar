package com.leclaude.skyjobar.feature.game

import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.domain.model.GameMode
import com.leclaude.skyjobar.domain.model.Variants
import com.leclaude.skyjobar.domain.rules.GameEdit
import com.leclaude.skyjobar.domain.rules.GameEditing
import com.leclaude.skyjobar.testing.SampleGames
import com.leclaude.skyjobar.testing.SampleGames.ids
import com.leclaude.skyjobar.testing.SampleGames.round
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class GameChangesMapperTest {

    private val house = GameMode.SKYJOBAR.settings
    private val game = SampleGames.game(house, round(10, 20, 30), playerCount = 3)
    private val names = SampleGames.players.associate { it.id to it.name }

    private fun items(edit: GameEdit) =
        GameChangesMapper.map(game.copy(changes = listOf(assertNotNull(GameEditing.change(edit, game)))), names)
            .single().items

    @Test
    fun `every kind of change is described`() {
        val settings = house.copy(end = GameEnd.PointLimit(200), variants = Variants())
        val items = items(GameEdit(listOf(ids[1], ids[0], ids[3]), settings, mapOf(ids[3] to 20)))
        assertEquals(
            listOf(
                ChangeItem.End(GameEnd.PointLimit(100), GameEnd.PointLimit(200)),
                ChangeItem.Arrival("Sam", 20),
                ChangeItem.Departure("Julie"),
                ChangeItem.Seating,
                ChangeItem.NewVariants(settings),
            ),
            items,
        )
    }

    @Test
    fun `an arrival alone does not count as a new seating`() {
        val edit = GameEdit(listOf(ids[0], ids[3], ids[1], ids[2]), house, mapOf(ids[3] to 20))
        assertEquals(listOf<ChangeItem>(ChangeItem.Arrival("Sam", 20)), items(edit))
    }
}
