package com.leclaude.skyjobar.domain.rules

import com.leclaude.skyjobar.domain.model.Adjustment
import com.leclaude.skyjobar.domain.model.Closing
import com.leclaude.skyjobar.domain.model.GameLimits
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.domain.model.PlayerRound
import com.leclaude.skyjobar.domain.model.RoundInput

/** Pourquoi une saisie de manche est refusée. */
enum class RoundError {
    /** Il manque le score d'un joueur en jeu. */
    MISSING_SCORE,

    /** Un score est donné pour un joueur éliminé ou absent. */
    UNEXPECTED_SCORE,

    /** Score impossible avec 12 cartes. */
    IMPOSSIBLE_SCORE,

    /** Le joueur qui a fermé n'est pas en jeu. */
    INVALID_CLOSER,
}

/** Calcule une manche, dans l'ordre de docs/REGLES.md, § 3. */
class RoundScorer(private val settings: GameSettings) {

    /** [totals] : total avant la manche de chaque joueur en jeu ; [input] contient un score pour chacun. */
    fun score(totals: Map<PlayerId, Int>, input: RoundInput): Map<PlayerId, PlayerRound> =
        totals.mapValues { (player, before) ->
            val cards = input.scores.getValue(player)
            val closing = closing(player, input)
            val score = closedScore(cards, closing)
            val (adjustment, after) = adjust(before, before + score)
            PlayerRound(
                cards = cards,
                score = score,
                closing = closing,
                adjustment = adjustment,
                totalBefore = before,
                totalAfter = after,
                eliminated = settings.survivalActive && after > checkNotNull(settings.pointLimit),
            )
        }

    /** Kit de secours : plus haut score retenu parmi les joueurs encore en jeu, ex æquo compris. */
    fun kitHolders(round: Map<PlayerId, PlayerRound>): Set<PlayerId> {
        if (!settings.variants.rescueKit) return emptySet()
        val remaining = round.filterValues { !it.eliminated }
        val worst = remaining.values.maxOfOrNull { it.score }
        return remaining.filterValues { it.score == worst }.keys
    }

    private fun closing(player: PlayerId, input: RoundInput): Closing {
        if (player != input.closer) return Closing.NONE
        val own = input.scores.getValue(player)
        val strictlyLowest = input.scores.all { (other, cards) -> other == player || own < cards }
        return if (strictlyLowest) Closing.SUCCESS else Closing.FAILURE
    }

    private fun closedScore(cards: Int, closing: Closing): Int = when {
        closing == Closing.FAILURE && cards > 0 -> cards * 2
        closing == Closing.SUCCESS && settings.variants.closingBonus -> cards + CLOSING_BONUS
        else -> cards
    }

    /** Une seule correction, sans enchaînement : Sauvetage à la limite exacte, sinon palier. */
    private fun adjust(before: Int, total: Int): Pair<Adjustment, Int> {
        val limit = settings.pointLimit
        val bonus = settings.variants.milestoneBonus
        return when {
            settings.rescueActive && total == limit -> Adjustment.RESCUE to total / 2

            bonus != null && total != before && isMilestone(total, limit) ->
                Adjustment.MILESTONE to total + bonus

            else -> Adjustment.NONE to total
        }
    }

    private fun isMilestone(total: Int, limit: Int?): Boolean =
        total > 0 && total % MILESTONE_STEP == 0 && (limit == null || total < limit)

    companion object {
        /** Erreurs de [input] pour une manche jouée par [players] ; vide si elle est valable. */
        fun validate(input: RoundInput, players: Collection<PlayerId>): Set<RoundError> = buildSet {
            if (!input.scores.keys.containsAll(players)) add(RoundError.MISSING_SCORE)
            if (!players.containsAll(input.scores.keys)) add(RoundError.UNEXPECTED_SCORE)
            if (!input.scores.values.all(GameLimits::isPossibleScore)) add(RoundError.IMPOSSIBLE_SCORE)
            if (input.closer !in players) add(RoundError.INVALID_CLOSER)
        }

        const val CLOSING_BONUS = -5
        const val MILESTONE_STEP = 25
    }
}
