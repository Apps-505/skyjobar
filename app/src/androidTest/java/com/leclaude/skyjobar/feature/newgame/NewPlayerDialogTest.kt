package com.leclaude.skyjobar.feature.newgame

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.skyjobar.ui.theme.SkyjobarTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals

/** Fenêtre « Nouveau joueur », testée sur l'émulateur (en anglais) : Robolectric se bloque sur sa saisie. */
@RunWith(AndroidJUnit4::class)
class NewPlayerDialogTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun theTypedNameAndTheIconAreConfirmed() {
        val confirmed = mutableListOf<Pair<String, String>>()
        composeRule.setContent {
            SkyjobarTheme {
                NewPlayerDialog(
                    error = null,
                    onConfirm = { name, icon -> confirmed += name to icon },
                    onDismiss = {},
                    initialIcon = "fox",
                )
            }
        }
        composeRule.onNode(hasSetTextAction()).performTextInput("Camille")
        composeRule.onNodeWithText("Add").performClick()
        composeRule.runOnIdle { assertEquals(listOf("Camille" to "fox"), confirmed) }
    }
}
