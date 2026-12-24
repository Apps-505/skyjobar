package com.leclaude.skyjobar.feature.rules

import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.domain.model.GameMode
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class VariantInfoTest {

    @Test
    fun `only the variants that matter are recalled`() {
        assertEquals(emptyList(), VariantInfo.active(GameMode.CLASSIC.settings))
        val survival = GameMode.SURVIVAL.settings
        assertEquals(VariantInfo.entries - VariantInfo.DOUBLE_DISCARD, VariantInfo.active(survival))
        // Sans limite de points, Sauvetage et Survie sont sans effet.
        val withoutLimit = VariantInfo.active(survival.copy(end = GameEnd.RoundCount(5)))
        assertFalse(VariantInfo.RESCUE in withoutLimit || VariantInfo.SURVIVAL in withoutLimit)
    }
}
