package com.leclaude.skyjobar.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.leclaude.skyjobar.feature.game.GameRoute
import com.leclaude.skyjobar.feature.home.HomeRoute
import com.leclaude.skyjobar.feature.newgame.NewGameRoute
import com.leclaude.skyjobar.feature.round.RoundEntryRoute
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Destinations de l'application. Les noms des propriétés sont ceux lus par les ViewModels.
 * Les noms de série (@SerialName) formeront l'adresse affichée par le navigateur dans la version web (#partie/12).
 */
@Serializable
@SerialName("accueil")
data object HomeDestination

@Serializable
@SerialName("nouvelle-partie")
data object NewGameDestination

@Serializable
@SerialName("partie")
data class GameDestination(val gameId: Long)

/** [correction] : corriger la dernière manche au lieu d'en saisir une nouvelle. */
@Serializable
@SerialName("saisie")
data class RoundEntryDestination(val gameId: Long, val correction: Boolean = false)

/** Largeur maximale du contenu : sur grand écran (navigateur, tablette), les écrans restent lisibles et centrés. */
private val MaxContentWidth = 640.dp

@Composable
fun SkyjobarNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(contentAlignment = Alignment.TopCenter) {
            NavHost(
                navController = navController,
                startDestination = HomeDestination,
                modifier = Modifier
                    .widthIn(max = MaxContentWidth)
                    .fillMaxSize(),
            ) {
                composable<HomeDestination> {
                    HomeRoute(
                        onNewGame = { navController.navigate(NewGameDestination) },
                        onOpenGame = { navController.navigate(GameDestination(it)) },
                    )
                }
                gameScreens(navController)
            }
        }
    }
}

private fun NavGraphBuilder.gameScreens(navController: NavHostController) {
    composable<NewGameDestination> {
        NewGameRoute(
            onBack = { navController.popBackStack() },
            onGameCreated = { gameId ->
                navController.navigate(GameDestination(gameId)) {
                    popUpTo(HomeDestination)
                }
            },
        )
    }
    composable<GameDestination> { entry ->
        val gameId = entry.toRoute<GameDestination>().gameId
        GameRoute(
            onBack = { navController.popBackStack() },
            onNextRound = { navController.navigate(RoundEntryDestination(gameId)) },
            onCorrectLastRound = { navController.navigate(RoundEntryDestination(gameId, correction = true)) },
        )
    }
    composable<RoundEntryDestination> {
        RoundEntryRoute(
            onBack = { navController.popBackStack() },
            onSaved = { navController.popBackStack() },
        )
    }
}
