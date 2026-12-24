package com.leclaude.skyjobar

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.skyjobar.data.repository.PlayerRepository
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config
import kotlin.test.assertTrue

/** Parcours dans la vraie application (navigation, injection, base Room) : de l'accueil à une manche corrigée. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h2400dp-xxhdpi")
class AppFlowTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun waitFor(text: String) =
        composeRule.waitUntil(TIMEOUT_MS) { composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    private fun tap(text: String) {
        waitFor(text)
        composeRule.onNodeWithText(text).performClick()
    }

    private fun score(name: String, value: String) =
        composeRule.onNode(hasSetTextAction() and hasContentDescription(name)).performTextReplacement(value)

    @Test
    fun aGameIsCreatedPlayedAndCorrected() {
        // Ajoutés sans passer par la fenêtre « Nouveau joueur », qui bloque Robolectric (testée sur l'émulateur).
        val players = GlobalContext.get().get<PlayerRepository>()
        runBlocking { listOf("Camille", "Paul").forEach { assertTrue(players.addPlayer(it).isSuccess) } }

        tap("Nouvelle partie")
        tap("Camille")
        tap("Paul")
        tap("Commencer la partie")

        tap("Saisir la manche 1")
        waitFor("Qui a fermé ?")
        score("Camille", "20")
        score("Paul", "12")
        composeRule.onNode(hasText("Camille") and hasClickAction()).performClick()
        waitFor("Fermeture ratée : doublé · Kit de secours")
        tap("Valider la manche")

        waitFor("Saisir la manche 2")
        composeRule.onNodeWithText("60 points avant la limite").assertExists()

        tap("M1")
        waitFor("Corriger la manche 1")
        score("Camille", "5")
        tap("Valider la manche")
        // Coup double : 5 − 5.
        waitFor("100 points avant la limite")
    }

    private companion object {
        const val TIMEOUT_MS = 10_000L
    }
}
