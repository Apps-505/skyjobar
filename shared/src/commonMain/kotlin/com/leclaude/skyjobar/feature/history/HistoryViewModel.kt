package com.leclaude.skyjobar.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.skyjobar.data.repository.GameRepository
import com.leclaude.skyjobar.data.repository.PlayerRepository
import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.ui.format.DateNamesProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HistoryViewModel(
    playerRepository: PlayerRepository,
    private val gameRepository: GameRepository,
    dateNames: DateNamesProvider,
) : ViewModel() {

    private val controls = MutableStateFlow(Controls())

    /** Partie à ouvrir après une reprise ou une duplication ; remis à null par [onNavigated]. */
    private val _openGame = MutableStateFlow<Long?>(null)
    val openGame: StateFlow<Long?> = _openGame.asStateFlow()

    val uiState: StateFlow<HistoryUiState> =
        combine(
            gameRepository.observeGames(),
            playerRepository.observePlayers(),
            controls,
            flow { emit(dateNames.load()) },
        ) { games, players, c, names ->
            HistoryUiState(
                loading = false,
                query = c.query,
                filter = c.filter,
                games = HistoryUiMapper.map(games, players, c.filter, c.query) { HistoryDates.format(it, names) },
                endRequest = c.endRequest,
                deleteRequest = c.deleteRequest,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), HistoryUiState())

    fun setQuery(query: String) = controls.update { it.copy(query = query) }

    fun setFilter(filter: HistoryFilter) = controls.update { it.copy(filter = filter) }

    /** Une partie en cours s'ouvre ; une partie terminée est rouverte, après avoir repoussé sa fin si besoin. */
    fun resume(game: HistoryGameUi) {
        if (game.finished) {
            reopen(game.gameId, EndAction.RESUME)
        } else {
            viewModelScope.launch {
                gameRepository.touchGame(game.gameId)
                _openGame.value = game.gameId
            }
        }
    }

    fun duplicate(game: HistoryGameUi) = reopen(game.gameId, EndAction.DUPLICATE)

    fun confirmEnd(end: GameEnd) {
        val request = controls.value.endRequest ?: return
        controls.update { it.copy(endRequest = null) }
        viewModelScope.launch { run(request.gameId, request.action, end) }
    }

    fun dismissEnd() = controls.update { it.copy(endRequest = null) }

    fun askDelete(gameId: Long) = controls.update { it.copy(deleteRequest = gameId) }

    fun dismissDelete() = controls.update { it.copy(deleteRequest = null) }

    fun confirmDelete() {
        val gameId = controls.value.deleteRequest ?: return
        controls.update { it.copy(deleteRequest = null) }
        viewModelScope.launch { gameRepository.deleteGame(gameId) }
    }

    fun onNavigated() {
        _openGame.value = null
    }

    private fun reopen(gameId: Long, action: EndAction) {
        viewModelScope.launch {
            val game = gameRepository.observeGame(gameId).first() ?: return@launch
            val request = EndRequest.of(game, action)
            if (request ==
                null
            ) {
                run(gameId, action, newEnd = null)
            } else {
                controls.update { it.copy(endRequest = request) }
            }
        }
    }

    private suspend fun run(gameId: Long, action: EndAction, newEnd: GameEnd?) {
        _openGame.value = when (action) {
            EndAction.RESUME -> gameId.also { gameRepository.resumeGame(it, newEnd) }
            EndAction.DUPLICATE -> gameRepository.duplicateGame(gameId, newEnd)
        }
    }

    private data class Controls(
        val query: String = "",
        val filter: HistoryFilter = HistoryFilter.ALL,
        val endRequest: EndRequest? = null,
        val deleteRequest: Long? = null,
    )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
