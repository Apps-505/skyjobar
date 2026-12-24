package com.leclaude.skyjobar.feature.players

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.skyjobar.data.repository.GameRepository
import com.leclaude.skyjobar.data.repository.PlayerRepository
import com.leclaude.skyjobar.domain.model.PlayerId
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlayersViewModel(gameRepository: GameRepository, private val playerRepository: PlayerRepository) : ViewModel() {

    val uiState: StateFlow<PlayersUiState> =
        combine(gameRepository.observeGames(), playerRepository.observePlayers(), PlayersUiMapper::map)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), PlayersUiState())

    fun setIcon(playerId: PlayerId, icon: String) {
        viewModelScope.launch { playerRepository.setIcon(playerId, icon) }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
