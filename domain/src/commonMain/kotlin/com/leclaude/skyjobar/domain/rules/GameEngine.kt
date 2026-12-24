package com.leclaude.skyjobar.domain.rules

import com.leclaude.skyjobar.domain.model.GameLimits
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.domain.model.RoundInput
import com.leclaude.skyjobar.domain.model.RoundResult

/** Pourquoi une manche saisie ne peut pas être calculée. */
enum class RoundProblem {
    /** Il manque le score d'un joueur en jeu. */
    MISSING_SCORE,

    /** Un score est donné pour un joueur éliminé ou absent de la partie. */
    UNEXPECTED_SCORE,

    /** Le joueur qui a fermé n'est pas en jeu. */
    INVALID_CLOSER,

    /** La partie était déjà terminée. */
    GAME_OVER,
}

/** Manche [number] impossible à calculer ; elle et les suivantes sont ignorées. */
data class InvalidRound(val number: Int, val problem: RoundProblem)

/** État d'une partie après les manches calculées. */
data class GameState(
    val totals: Map<PlayerId, Int>,
    /** Numéro de la manche où chaque joueur éliminé est sorti. */
    val eliminations: Map<PlayerId, Int> = emptyMap(),
    val rounds: List<RoundResult> = emptyList(),
    val finished: Boolean = false,
    val invalidRound: InvalidRound? = null,
) {
    /** Total des joueurs encore en jeu. */
    val activeTotals: Map<PlayerId, Int> get() = totals - eliminations.keys

    /** Joueurs qui ont un kit de secours pour la prochaine manche. */
    val kitHolders: Set<PlayerId> get() = rounds.lastOrNull()?.kitHolders.orEmpty()
}

/**
 * Déroulement d'une partie. Sans état : la partie entière est rejouée depuis les saisies, donc corriger une manche
 * corrige tout ce qui en dépend.
 */
class GameEngine(private val settings: GameSettings) {

    private val scorer = RoundScorer(settings)

    fun play(players: List<PlayerId>, inputs: List<RoundInput>): GameState {
        require(players.size in GameLimits.PLAYERS) { "Nombre de joueurs invalide : ${players.size}" }
        require(players.distinct().size == players.size) { "Joueur en double" }
        return inputs.fold(GameState(totals = players.associateWith { 0 }), ::next)
    }

    /** Problème de [input] s'il est joué après [state], ou null s'il est valable. */
    fun check(state: GameState, input: RoundInput): RoundProblem? {
        val active = state.activeTotals.keys
        return when {
            state.finished -> RoundProblem.GAME_OVER
            !input.scores.keys.containsAll(active) -> RoundProblem.MISSING_SCORE
            !active.containsAll(input.scores.keys) -> RoundProblem.UNEXPECTED_SCORE
            input.closer !in active -> RoundProblem.INVALID_CLOSER
            else -> null
        }
    }

    private fun next(state: GameState, input: RoundInput): GameState {
        val number = state.rounds.size + 1
        val problem = check(state, input)
        return when {
            state.invalidRound != null -> state
            problem != null -> state.copy(invalidRound = InvalidRound(number, problem))
            else -> playRound(state, input, number)
        }
    }

    private fun playRound(state: GameState, input: RoundInput, number: Int): GameState {
        val round = scorer.score(state.activeTotals, input)
        val played = state.copy(
            totals = state.totals + round.mapValues { it.value.totalAfter },
            eliminations = state.eliminations + round.filterValues { it.eliminated }.mapValues { number },
        )
        val finished = isFinished(played, number)
        // Pas de manche suivante, donc pas de kit, quand la partie est terminée.
        val kits = if (finished) emptySet() else scorer.kitHolders(round)
        return played.copy(rounds = state.rounds + RoundResult(number, round, kits), finished = finished)
    }

    private fun isFinished(state: GameState, roundsPlayed: Int): Boolean {
        val maxRounds = settings.end.maxRounds
        val limit = settings.pointLimit
        return when {
            maxRounds != null && roundsPlayed >= maxRounds -> true
            settings.survivalActive -> state.activeTotals.size <= 1
            limit != null -> state.totals.values.any { it >= limit }
            else -> false
        }
    }
}
