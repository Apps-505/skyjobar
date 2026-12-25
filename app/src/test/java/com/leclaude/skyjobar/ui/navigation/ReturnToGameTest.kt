package com.leclaude.skyjobar.ui.navigation

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReturnToGameTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var navController: NavHostController

    private fun openEntryFrom(vararg destinations: Any) {
        composeRule.setContent {
            navController = rememberNavController()
            NavHost(navController, startDestination = HomeDestination) {
                composable<HomeDestination> {}
                composable<GameDestination> {}
                composable<RoundEntryDestination> {}
            }
        }
        composeRule.runOnIdle {
            destinations.forEach { navController.navigate(it) }
            navController.navigate(RoundEntryDestination(GAME_ID))
            navController.returnToGame(GAME_ID)
        }
    }

    private fun assertGameAboveHome() = composeRule.runOnIdle {
        val entry = assertNotNull(navController.currentBackStackEntry)
        assertTrue(entry.destination.hasRoute<GameDestination>())
        assertEquals(GAME_ID, entry.toRoute<GameDestination>().gameId)
        assertEquals(true, navController.previousBackStackEntry?.destination?.hasRoute<HomeDestination>())
    }

    @Test
    fun `returns to the game below the entry screen`() {
        openEntryFrom(GameDestination(GAME_ID))
        assertGameAboveHome()
    }

    @Test
    fun `opens the game when a page reload removed it from the back stack`() {
        openEntryFrom()
        assertGameAboveHome()
    }

    private companion object {
        const val GAME_ID = 7L
    }
}
