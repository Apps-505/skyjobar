package com.leclaude.skyjobar.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.leclaude.skyjobar.feature.editgame.EditGameRoute
import com.leclaude.skyjobar.feature.game.GameRoute
import com.leclaude.skyjobar.feature.history.HistoryRoute
import com.leclaude.skyjobar.feature.home.HomeRoute
import com.leclaude.skyjobar.feature.newgame.NewGameRoute
import com.leclaude.skyjobar.feature.players.PlayersRoute
import com.leclaude.skyjobar.feature.round.RoundEntryRoute
import com.leclaude.skyjobar.feature.stats.PlayerStatsRoute
import com.leclaude.skyjobar.resources.Res
import com.leclaude.skyjobar.resources.ic_history
import com.leclaude.skyjobar.resources.ic_home
import com.leclaude.skyjobar.resources.ic_players
import com.leclaude.skyjobar.resources.nav_history
import com.leclaude.skyjobar.resources.nav_home
import com.leclaude.skyjobar.resources.nav_players
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.reflect.KClass

/**
 * Destinations de l'application. Les noms des propriétés sont ceux lus par les ViewModels.
 * Les noms de série (@SerialName) forment l'adresse affichée par le navigateur dans la version web (#partie/12).
 */
@Serializable
@SerialName("accueil")
data object HomeDestination

@Serializable
@SerialName("historique")
data object HistoryDestination

@Serializable
@SerialName("joueurs")
data object PlayersDestination

@Serializable
@SerialName("nouvelle-partie")
data object NewGameDestination

@Serializable
@SerialName("partie")
data class GameDestination(val gameId: Long)

@Serializable
@SerialName("modifier")
data class EditGameDestination(val gameId: Long)

/** [correction] : corriger la dernière manche au lieu d'en saisir une nouvelle. */
@Serializable
@SerialName("saisie")
data class RoundEntryDestination(val gameId: Long, val correction: Boolean = false)

/** [currentGame] : ouvrir sur l'onglet « Partie en cours ». */
@Serializable
@SerialName("statistiques")
data class PlayerStatsDestination(val playerId: Long, val currentGame: Boolean = false)

/** Onglets de la barre de navigation, affichée sur ces seuls écrans. */
private enum class TopLevel(
    val route: Any,
    val routeClass: KClass<*>,
    val label: StringResource,
    val icon: DrawableResource,
) {
    HOME(HomeDestination, HomeDestination::class, Res.string.nav_home, Res.drawable.ic_home),
    HISTORY(HistoryDestination, HistoryDestination::class, Res.string.nav_history, Res.drawable.ic_history),
    PLAYERS(PlayersDestination, PlayersDestination::class, Res.string.nav_players, Res.drawable.ic_players),
}

/** Largeur maximale du contenu : sur grand écran (navigateur, tablette), les écrans restent lisibles et centrés. */
private val MaxContentWidth = 640.dp

/** [onNavHostReady] : appelé une fois le graphe créé (la version web y relie l'historique du navigateur). */
@Composable
fun SkyjobarNavHost(modifier: Modifier = Modifier, onNavHostReady: suspend (NavController) -> Unit = {}) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    Scaffold(
        modifier = modifier,
        bottomBar = {
            if (TopLevel.entries.any { destination?.hasRoute(it.routeClass) == true }) {
                BottomBar(destination, navController)
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            NavHost(
                navController = navController,
                startDestination = HomeDestination,
                modifier = Modifier
                    .widthIn(max = MaxContentWidth)
                    .fillMaxSize(),
            ) {
                topLevelScreens(navController)
                gameScreens(navController)
            }
            // Après NavHost, qui crée le graphe : la version web retrouve ainsi l'écran indiqué par l'adresse.
            LaunchedEffect(navController) { onNavHostReady(navController) }
        }
    }
}

@Composable
private fun BottomBar(destination: NavDestination?, navController: NavHostController) {
    NavigationBar {
        TopLevel.entries.forEach { tab ->
            NavigationBarItem(
                selected = destination?.hierarchy?.any { it.hasRoute(tab.routeClass) } == true,
                onClick = {
                    navController.navigate(tab.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                label = { Text(stringResource(tab.label)) },
            )
        }
    }
}

private fun NavGraphBuilder.topLevelScreens(navController: NavHostController) {
    composable<HomeDestination> {
        HomeRoute(
            onNewGame = { navController.navigate(NewGameDestination) },
            onOpenGame = { navController.navigate(GameDestination(it)) },
        )
    }
    composable<HistoryDestination> {
        HistoryRoute(onOpenGame = { navController.navigate(GameDestination(it)) })
    }
    composable<PlayersDestination> {
        PlayersRoute(onOpenPlayer = { navController.navigate(PlayerStatsDestination(it.value)) })
    }
    composable<PlayerStatsDestination> {
        PlayerStatsRoute(onBack = { navController.popBackStack() })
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
            onEdit = { navController.navigate(EditGameDestination(gameId)) },
            onPlayer = { player, inProgress ->
                navController.navigate(PlayerStatsDestination(player.value, currentGame = inProgress))
            },
        )
    }
    composable<EditGameDestination> {
        EditGameRoute(onBack = { navController.popBackStack() })
    }
    composable<RoundEntryDestination> { entry ->
        val gameId = entry.toRoute<RoundEntryDestination>().gameId
        RoundEntryRoute(
            onBack = { navController.popBackStack() },
            onSaved = { navController.returnToGame(gameId) },
        )
    }
}

/** Revient à la partie [gameId]. Page rechargée depuis : la partie n'est plus dans la pile, il faut l'ouvrir. */
fun NavController.returnToGame(gameId: Long) {
    if (!popBackStack(GameDestination(gameId), inclusive = false)) {
        navigate(GameDestination(gameId)) { popUpTo(HomeDestination) }
    }
}
