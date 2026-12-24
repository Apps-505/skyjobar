package com.leclaude.skyjobar.domain.stats

import com.leclaude.skyjobar.domain.model.Adjustment
import com.leclaude.skyjobar.domain.model.Closing
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.domain.model.PlayerRound
import com.leclaude.skyjobar.domain.rules.GameProgress
import com.leclaude.skyjobar.domain.rules.ProgressRound
import com.leclaude.skyjobar.domain.rules.RoundScorer

/**
 * Une partie vue par les statistiques.
 *
 * @property finished terminée (règle de fin remplie ou arrêt manuel).
 * @property playedAt date de la partie (millisecondes) : ordre chronologique et date des manches remarquables.
 */
data class GameForStats(val progress: GameProgress, val finished: Boolean, val playedAt: Long = 0L)

/** Une manche remarquable (meilleure ou pire) : son score retenu et la date de sa partie. */
data class RoundHighlight(val score: Int, val playedAt: Long)

/**
 * Statistiques d'un joueur sur un ensemble de parties (docs/REGLES.md, § 9).
 *
 * Les scores de manche sont les scores retenus, avant Sauvetage et Palier, sur les seules manches qu'il a jouées ;
 * le score d'arrivée d'un joueur qui rejoint une partie n'est pas une manche.
 * Par défaut, les manches copiées depuis une autre partie (partie dupliquée) sont ignorées,
 * pour ne pas compter deux fois la même manche ; les statistiques d'une seule partie les incluent.
 *
 * @property roundScores résumé des scores de manche, null si aucune manche jouée.
 * @property distribution nombre de manches par tranche de [RoundBins.BINS].
 * @property closings manches qu'il a fermées, dont [successfulClosings] avec strictement le plus petit score.
 * @property eliminations sorties en Survie, même suivies d'un retour en jeu.
 * @property kitsReceived kits de secours reçus pour une manche qui restait à jouer.
 * @property gamesPlayed parties où il figure, terminées ou non, même s'il les a quittées en cours.
 * @property gamesFinished parties terminées où il est encore présent à la fin : base des victoires et des places.
 * @property wins parties terminées où il est premier, seul ou ex æquo.
 * @property recentPlaces places des [RECENT_PLACES] dernières parties terminées, de la plus ancienne à la plus récente.
 */
data class PlayerStats(
    val player: PlayerId,
    val roundScores: ValueSummary?,
    val bestRound: RoundHighlight?,
    val worstRound: RoundHighlight?,
    val distribution: List<Int>,
    val closings: Int,
    val successfulClosings: Int,
    val rescues: Int,
    val milestones: Int,
    val eliminations: Int,
    val kitsReceived: Int,
    val gamesPlayed: Int,
    val gamesFinished: Int,
    val wins: Int,
    val averagePlace: Double?,
    val averageFinalScore: Double?,
    val recentPlaces: List<Int>,
) {
    /** Une manche jouée par le joueur : son résultat, la date de sa partie et le kit reçu ou non. */
    private data class Played(val result: PlayerRound, val playedAt: Long, val kit: Boolean)

    companion object {
        const val RECENT_PLACES = 10

        fun of(player: PlayerId, games: List<GameForStats>, includeInherited: Boolean = false): PlayerStats {
            val mine = games.filter { player in it.progress.allPlayers }.sortedBy { it.playedAt }
            val rounds = mine.flatMap { played(player, it, includeInherited) }
            val scores = rounds.map { RoundHighlight(it.result.score, it.playedAt) }
            // Places et score final : seulement s'il est encore là à la fin (un joueur parti est hors classement).
            val finished = mine.filter { it.finished && player in it.progress.totals }
            val places = finished.map { game -> game.progress.ranking.first { it.player == player }.place }
            return PlayerStats(
                player = player,
                roundScores = ValueSummary.of(scores.map { it.score }),
                bestRound = scores.minByOrNull { it.score },
                worstRound = scores.maxByOrNull { it.score },
                distribution = RoundBins.count(scores.map { it.score }),
                closings = rounds.count { it.result.closing != Closing.NONE },
                successfulClosings = rounds.count { it.result.closing == Closing.SUCCESS },
                rescues = rounds.count { it.result.adjustment == Adjustment.RESCUE },
                milestones = rounds.count { it.result.adjustment == Adjustment.MILESTONE },
                eliminations = rounds.count { it.result.eliminated },
                kitsReceived = rounds.count { it.kit },
                gamesPlayed = mine.size,
                gamesFinished = finished.size,
                wins = places.count { it == 1 },
                averagePlace = places.averageOrNull(),
                averageFinalScore = finished.map { it.progress.totals.getValue(player) }.averageOrNull(),
                recentPlaces = places.takeLast(RECENT_PLACES),
            )
        }

        private fun played(player: PlayerId, game: GameForStats, includeInherited: Boolean): List<Played> =
            game.progress.rounds
                .filter { includeInherited || !it.record.inherited }
                .mapNotNull { round ->
                    round.results[player]?.let { Played(it, game.playedAt, kit = getsKit(player, round, game)) }
                }

        /** Pas de kit à la dernière manche d'une partie terminée : il ne reste rien à jouer. */
        private fun getsKit(player: PlayerId, round: ProgressRound, game: GameForStats): Boolean {
            val over = game.finished || game.progress.isOver
            return !(over && round.number == game.progress.rounds.size) &&
                player in RoundScorer(round.rules.settings).kitHolders(round.results)
        }

        private fun List<Int>.averageOrNull(): Double? = takeIf { it.isNotEmpty() }?.average()
    }
}
