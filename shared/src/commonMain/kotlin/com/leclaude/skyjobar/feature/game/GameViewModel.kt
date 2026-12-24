package com.leclaude.skyjobar.feature.game

import androidx.lifecycle.SavedStateHandle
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

class GameViewModel(
    savedStateHandle: SavedStateHandle,
    playerRepository: PlayerRepository,
    private val gameRepository: GameRepository,
) : ViewModel() {

    private val gameId: Long = requireNotNull(savedStateHandle.get<Long>(GAME_ID)) { "gameId manquant" }

    val uiState: StateFlow<GameUiState> =
        combine(gameRepository.observeGame(gameId), playerRepository.observePlayers()) { game, players ->
            GameUiState(loading = false, game = game?.let { GameUiMapper.map(it, players) })
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), GameUiState())

    fun finishGame() {
        viewModelScope.launch { gameRepository.finishGame(gameId) }
    }

    fun deleteLastRound() {
        viewModelScope.launch { gameRepository.deleteLastRound(gameId) }
    }

    fun setKitUsed(player: PlayerId, used: Boolean) {
        viewModelScope.launch { gameRepository.setKitUsed(gameId, player, used) }
    }

    companion object {
        /** Nom de l'argument de navigation (propriété de la destination). */
        const val GAME_ID = "gameId"
        private const val STOP_TIMEOUT_MS = 5_000L
    }
}
