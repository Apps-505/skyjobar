package com.leclaude.skyjobar.feature.round

import androidx.compose.runtime.getValue
import com.leclaude.skyjobar.domain.model.GameMode
import com.leclaude.skyjobar.domain.rules.RoundRules
import com.leclaude.skyjobar.testing.SampleGames.ids
import com.leclaude.skyjobar.testing.SampleGames.round
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RoundEntryLogicTest {

    private val rules = RoundRules(1, ids.take(3), GameMode.SKYJOBAR.settings)
    private val totals = ids.take(3).associateWith { 60 }

    private fun evaluate(vararg scores: String, closer: Int? = 0) = RoundEntryLogic.evaluate(
        RoundEntryForm(ids.zip(scores.toList()).toMap(), closer?.let { ids[it] }),
        rules,
        totals,
    )

    @Test
    fun `only a leading minus and three digits are kept`() {
        assertEquals("-12", RoundEntryLogic.clean(" -12"))
        assertEquals("-12", RoundEntryLogic.clean("−1a2"))
        assertEquals("123", RoundEntryLogic.clean("12-34"))
        assertEquals("", RoundEntryLogic.clean("abc"))
        assertEquals("-", RoundEntryLogic.clean("-"))
    }

    @Test
    fun `the sign can be toggled without a minus key`() {
        assertEquals("-5", RoundEntryLogic.toggleSign("5"))
        assertEquals("5", RoundEntryLogic.toggleSign("-5"))
        assertEquals("-", RoundEntryLogic.toggleSign(""))
    }

    @Test
    fun `an incomplete entry has no result`() {
        assertNull(evaluate("5", "", "12").input)
        assertNull(evaluate("5", "-", "12").input)
        assertNull(evaluate("5", "8", "12", closer = null).input)
    }

    @Test
    fun `impossible scores are pointed out and block the round`() {
        val evaluation = evaluate("-18", "143", "142")
        assertEquals(setOf(ids[0], ids[1]), evaluation.impossible)
        assertNull(evaluation.input)
    }

    @Test
    fun `a complete entry shows what happens to each player`() {
        val evaluation = evaluate("20", "15", "40")
        assertEquals(mapOf(ids[0] to 20, ids[1] to 15, ids[2] to 40), evaluation.input?.scores)
        // Fermeture ratée : 40, soit 100 pile, puis Sauvetage.
        val closer = evaluation.previews.getValue(ids[0])
        assertEquals(40, closer.result.score)
        assertEquals(50, closer.result.totalAfter)
        assertEquals(listOf(true, false, true), ids.take(3).map { evaluation.previews.getValue(it).getsKit })
    }
}
