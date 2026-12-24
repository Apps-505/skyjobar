package com.leclaude.skyjobar.feature.stats

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.skyjobar.data.repository.GameRepository
import com.leclaude.skyjobar.data.repository.PlayerRepository
import com.leclaude.skyjobar.domain.model.PlayerId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlayerStatsViewModel(
    savedStateHandle: SavedStateHandle,
    gameRepository: GameRepository,
    private val playerRepository: PlayerRepository,
) : ViewModel() {

    private val player = MutableStateFlow(
        PlayerId(requireNotNull(savedStateHandle.get<Long>(PLAYER_ID)) { "playerId manquant" }),
    )
    private val scope = MutableStateFlow(
        if (savedStateHandle.get<Boolean>(CURRENT_GAME) == true) StatsScope.CURRENT_GAME else StatsScope.ALL_GAMES,
    )

    val uiState: StateFlow<PlayerStatsUiState> =
        combine(
            player,
            scope,
            gameRepository.observeGames(),
            playerRepository.observePlayers(),
            PlayerStatsUiMapper::map,
        )
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), PlayerStatsUiState())

    fun setScope(value: StatsScope) {
        scope.value = value
    }

    fun selectPlayer(id: PlayerId) {
        player.value = id
    }

    fun setIcon(playerId: PlayerId, icon: String) {
        viewModelScope.launch { playerRepository.setIcon(playerId, icon) }
    }

    companion object {
        /** Noms des arguments de navigation (propriétés de la destination). */
        const val PLAYER_ID = "playerId"
        const val CURRENT_GAME = "currentGame"
        private const val STOP_TIMEOUT_MS = 5_000L
    }
}
