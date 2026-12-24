package com.leclaude.skyjobar.feature.history

import androidx.compose.foundation.layout.size
import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.domain.rules.GameEditing
import com.leclaude.skyjobar.domain.rules.SavedGame

enum class EndAction { RESUME, DUPLICATE }

/**
 * Fin de partie à repousser avant de reprendre ou de dupliquer une partie dont une règle de fin est remplie.
 *
 * @property end fin de partie actuelle.
 * @property limits limites proposées, null si la limite actuelle convient.
 * @property rounds nombres de manches proposés, null si le nombre actuel convient.
 */
data class EndRequest(
    val gameId: Long,
    val action: EndAction,
    val end: GameEnd,
    val limits: StepChoices?,
    val rounds: StepChoices?,
) {
    /** Fin de partie choisie ; null tant qu'une valeur nécessaire manque. */
    fun newEnd(limit: Int?, maxRounds: Int?): GameEnd? {
        val missing = (limits != null && limit == null) || (rounds != null && maxRounds == null)
        return when {
            missing -> null
            end is GameEnd.PointLimit -> GameEnd.PointLimit(limit ?: end.limit, maxRounds ?: end.maxRounds)
            else -> maxRounds?.let { GameEnd.RoundCount(it) }
        }
    }

    companion object {
        private val LIMIT_STEPS = listOf(50, 100, 150)
        private val ROUND_STEPS = listOf(1, 3, 5)

        /** Choix à demander pour rouvrir [game], ou null si elle peut continuer telle quelle. */
        fun of(game: SavedGame, action: EndAction): EndRequest? {
            val end = game.progress.setup.settings.end
            val played = game.records.size
            val pointLimit = end as? GameEnd.PointLimit
            val minimumLimit = pointLimit?.let {
                GameEditing.minimumLimit(GameEditing.withEnd(game, end), game).takeIf { minimum -> minimum > it.limit }
            }
            val roundsReached = end.maxRounds?.let { it <= played } == true
            return EndRequest(
                gameId = game.id,
                action = action,
                end = end,
                limits = minimumLimit?.let { StepChoices(pointLimit.limit, LIMIT_STEPS, it) },
                rounds = if (roundsReached) StepChoices(played, ROUND_STEPS, played + 1) else null,
            ).takeIf { it.limits != null || it.rounds != null }
        }
    }
}

/** Valeurs proposées : [current] augmentée de chaque pas ; les valeurs sous [minimum] ne sont pas acceptées. */
data class StepChoices(val current: Int, val steps: List<Int>, val minimum: Int) {
    data class Choice(val value: Int, val step: Int, val valid: Boolean)

    val choices: List<Choice> get() = steps.map { Choice(current + it, it, current + it >= minimum) }

    /** Première valeur acceptée, choisie d'avance ; null s'il faut en taper une. */
    val default: Int? get() = choices.firstOrNull { it.valid }?.value
}
