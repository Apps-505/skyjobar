package com.leclaude.skyjobar.feature.history

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.ui.theme.SkyjobarTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals

/** Saisie libre d'une nouvelle fin de partie, sur l'émulateur (en anglais) : Robolectric se bloque dessus. */
@RunWith(AndroidJUnit4::class)
class EndDialogTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun aTypedLimitIsRefusedUnderTheMinimumThenConfirmed() {
        val confirmed = mutableListOf<GameEnd>()
        val limits = StepChoices(current = 100, steps = listOf(50, 100, 150), minimum = 120)
        val request = EndRequest(1, EndAction.RESUME, GameEnd.PointLimit(100), limits, rounds = null)
        composeRule.setContent {
            SkyjobarTheme { EndDialog(request, onConfirm = { confirmed += it }, onDismiss = {}) }
        }
        composeRule.onNodeWithText("Other…").performClick()
        composeRule.onNode(hasSetTextAction()).performTextReplacement("110")
        composeRule.onNodeWithText("Resume").assertIsNotEnabled()
        composeRule.onNode(hasSetTextAction()).performTextReplacement("130")
        composeRule.onNodeWithText("Resume").assertIsEnabled().performClick()
        composeRule.runOnIdle { assertEquals(listOf<GameEnd>(GameEnd.PointLimit(130)), confirmed) }
    }
}
