package com.leclaude.skyjobar.feature.round

import com.leclaude.skyjobar.domain.model.GameLimits
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.domain.model.PlayerRound
import com.leclaude.skyjobar.domain.model.RoundInput
import com.leclaude.skyjobar.domain.rules.RoundRules
import com.leclaude.skyjobar.domain.rules.RoundScorer
import com.leclaude.skyjobar.ui.format.score

/** Saisie en cours : texte de chaque champ et joueur qui a fermé. */
data class RoundEntryForm(val scores: Map<PlayerId, String> = emptyMap(), val closer: PlayerId? = null) {
    companion object {
        fun from(input: RoundInput) = RoundEntryForm(input.scores.mapValues { it.value.toString() }, input.closer)
    }
}

/** Résultat d'un joueur, avec le kit de secours qu'il gagne éventuellement. */
data class PlayerPreview(val result: PlayerRound, val getsKit: Boolean)

/**
 * Lecture d'une saisie.
 *
 * @property impossible joueurs dont le score est impossible avec 12 cartes.
 * @property input saisie valable, null tant qu'elle est incomplète ou fausse.
 * @property previews résultat de chaque joueur si la saisie est valable.
 */
data class RoundEvaluation(
    val impossible: Set<PlayerId> = emptySet(),
    val input: RoundInput? = null,
    val previews: Map<PlayerId, PlayerPreview> = emptyMap(),
)

object RoundEntryLogic {
    private const val MAX_DIGITS = 3

    /** Garde le signe moins de tête et les chiffres, [maxDigits] au plus. */
    fun clean(text: String, maxDigits: Int = MAX_DIGITS): String {
        val trimmed = text.trim()
        val sign = if (trimmed.startsWith('-') || trimmed.startsWith('−')) "-" else ""
        return sign + trimmed.filter { it in '0'..'9' }.take(maxDigits)
    }

    /** Change le signe : le clavier numérique de certains téléphones n'a pas de touche moins. */
    fun toggleSign(text: String): String = if (text.startsWith('-')) text.drop(1) else "-$text"

    /** [totals] : totaux avant la manche des joueurs en jeu. */
    fun evaluate(form: RoundEntryForm, rules: RoundRules, totals: Map<PlayerId, Int>): RoundEvaluation {
        val scores = rules.players.mapNotNull { player ->
            form.scores[player]?.toIntOrNull()?.let { player to it }
        }.toMap()
        val impossible = scores.filterValues { !GameLimits.isPossibleScore(it) }.keys
        val input = form.closer?.let { RoundInput(scores, it) }
            ?.takeIf { RoundScorer.validate(it, rules.players).isEmpty() }
            ?: return RoundEvaluation(impossible)
        val scorer = RoundScorer(rules.settings)
        val results = scorer.score(totals, input)
        val kits = scorer.kitHolders(results)
        return RoundEvaluation(
            input = input,
            previews = results.mapValues { (player, result) -> PlayerPreview(result, getsKit = player in kits) },
        )
    }
}
