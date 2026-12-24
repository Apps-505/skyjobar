package com.leclaude.skyjobar.feature.round

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.skyjobar.data.repository.GameRepository
import com.leclaude.skyjobar.data.repository.PlayerRepository
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.domain.rules.RoundRules
import com.leclaude.skyjobar.feature.game.GameViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Un joueur en jeu. */
data class SeatUi(val id: PlayerId, val name: String, val colorIndex: Int)

/**
 * Saisie d'une manche.
 *
 * @property correcting vrai pour corriger la dernière manche enregistrée.
 * @property saved vrai une fois la manche enregistrée : l'écran se ferme.
 */
data class RoundEntryUi(
    val roundNumber: Int,
    val correcting: Boolean,
    val seats: List<SeatUi>,
    val form: RoundEntryForm,
    val evaluation: RoundEvaluation,
    val saving: Boolean = false,
    val saved: Boolean = false,
)

data class RoundEntryUiState(val loading: Boolean = true, val entry: RoundEntryUi? = null)

class RoundEntryViewModel(
    savedStateHandle: SavedStateHandle,
    playerRepository: PlayerRepository,
    private val gameRepository: GameRepository,
) : ViewModel() {

    private val gameId: Long = requireNotNull(savedStateHandle.get<Long>(GameViewModel.GAME_ID)) { "gameId manquant" }
    private val correcting: Boolean = savedStateHandle.get<Boolean>(CORRECTION) ?: false

    /** Manche saisie : ses règles et les totaux qui la précèdent. */
    private data class Target(val rules: RoundRules, val totals: Map<PlayerId, Int>, val colors: List<PlayerId>)

    private data class SaveState(val saving: Boolean = false, val saved: Boolean = false)

    /** Lue une seule fois : la manche saisie ne change pas pendant que l'écran est ouvert. */
    private val target = MutableStateFlow<Target?>(null)
    private val form = MutableStateFlow(RoundEntryForm())
    private val saveState = MutableStateFlow(SaveState())

    val uiState: StateFlow<RoundEntryUiState> =
        combine(target.filterNotNull(), playerRepository.observePlayers(), form, saveState) {
                target,
                players,
                form,
                save,
            ->
            val names = players.associate { it.id to it.name }
            RoundEntryUiState(
                loading = false,
                entry = RoundEntryUi(
                    roundNumber = target.rules.number,
                    correcting = correcting,
                    seats = target.rules.players.map { id ->
                        SeatUi(id, names[id].orEmpty(), target.colors.indexOf(id))
                    },
                    form = form,
                    evaluation = RoundEntryLogic.evaluate(form, target.rules, target.totals),
                    saving = save.saving,
                    saved = save.saved,
                ),
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, RoundEntryUiState())

    init {
        viewModelScope.launch {
            val progress = gameRepository.observeGame(gameId).first()?.progress ?: return@launch
            val last = progress.rounds.lastOrNull()
            if (correcting && last != null) {
                form.value = RoundEntryForm.from(last.record.input)
                target.value = Target(last.rules, last.results.mapValues { it.value.totalBefore }, progress.allPlayers)
            } else {
                val rules = progress.nextRound
                target.value = Target(rules, progress.totals.filterKeys { it in rules.players }, progress.allPlayers)
            }
        }
    }

    fun setScore(player: PlayerId, text: String) =
        form.update { it.copy(scores = it.scores + (player to RoundEntryLogic.clean(text))) }

    fun toggleSign(player: PlayerId) = form.update {
        it.copy(scores = it.scores + (player to RoundEntryLogic.toggleSign(it.scores[player].orEmpty())))
    }

    fun setCloser(player: PlayerId) = form.update { it.copy(closer = player) }

    fun save() {
        val input = uiState.value.entry?.evaluation?.input
        if (input == null || saveState.value != SaveState()) return
        saveState.value = SaveState(saving = true)
        viewModelScope.launch {
            val result = runCatching {
                if (correcting) {
                    gameRepository.replaceLastRound(gameId, input)
                } else {
                    gameRepository.addRound(
                        gameId,
                        input,
                    )
                }
            }
            saveState.value = SaveState(saved = result.isSuccess)
        }
    }

    companion object {
        /** Nom de l'argument de navigation (propriété de la destination). */
        const val CORRECTION = "correction"
    }
}
