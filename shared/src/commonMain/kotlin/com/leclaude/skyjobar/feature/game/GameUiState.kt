package com.leclaude.skyjobar.feature.game

import androidx.compose.foundation.layout.size
import com.leclaude.skyjobar.domain.model.Adjustment
import com.leclaude.skyjobar.domain.model.Closing
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.model.Player
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.domain.rules.GameProgress
import com.leclaude.skyjobar.domain.rules.ProgressRound
import com.leclaude.skyjobar.domain.rules.RankedPlayer
import com.leclaude.skyjobar.domain.rules.SavedGame

/** État de l'écran d'une partie. */
data class GameUiState(val loading: Boolean = true, val game: GameUi? = null)

/**
 * Une partie affichée.
 *
 * @property settings réglages en vigueur pour la prochaine manche.
 * @property players noms de tous les joueurs ayant pris part à la partie, dans l'ordre de leur arrivée ;
 *   l'index sert de couleur et d'ordre des colonnes.
 * @property series totaux de chaque joueur, dans l'ordre de [players].
 * @property kits kits de secours de la manche en cours.
 * @property changes changements de paramètres, affichés dans le tableau avant leur manche.
 * @property departed joueurs partis en cours de partie, hors classement.
 */
data class GameUi(
    val gameId: Long,
    val createdAt: Long,
    val settings: GameSettings,
    val finished: Boolean,
    val players: List<String>,
    val ranking: List<GameRankingRow>,
    val series: List<ScoreSeries>,
    val rounds: List<RoundRow>,
    val winners: List<String>,
    val nextRound: Int,
    val kits: List<KitRow>,
    val changes: List<ChangeRow>,
    val departed: List<DepartedRow>,
)

/**
 * [lastRound] : score retenu à la dernière manche. [eliminatedAt] : manche de sortie (Survie).
 * [remaining] : points avant la limite, null sans limite de points.
 */
data class GameRankingRow(
    val playerId: PlayerId,
    val name: String,
    val colorIndex: Int,
    val total: Int,
    val place: Int,
    val lastRound: Int?,
    val remaining: Int?,
    val eliminatedAt: Int?,
)

/** Kit de secours d'un joueur pour la manche en cours. */
data class KitRow(val playerId: PlayerId, val name: String, val colorIndex: Int, val used: Boolean)

/**
 * Courbe d'un joueur.
 *
 * @property points total avant la première manche (index 0) puis après chaque manche ; null quand le joueur
 *   n'est pas en jeu. Un joueur qui arrive démarre à son score d'arrivée, juste avant sa première manche.
 * @property rounds score retenu à chaque manche, null pour une manche qu'il n'a pas jouée.
 */
data class ScoreSeries(val name: String, val colorIndex: Int, val points: List<Int?>, val rounds: List<Int?>)

/** [cells] : résultat de chaque joueur, null s'il n'a pas joué cette manche. */
data class RoundRow(val number: Int, val cells: List<RoundCell?>)

/** Résultat d'un joueur ; [milestoneBonus] : bonus de palier obtenu. */
data class RoundCell(
    val score: Int,
    val closing: Closing = Closing.NONE,
    val rescued: Boolean = false,
    val milestoneBonus: Int? = null,
    val eliminated: Boolean = false,
)

/** Construit l'état de l'écran d'une partie à partir de la partie enregistrée. */
object GameUiMapper {

    fun map(game: SavedGame, players: List<Player>): GameUi {
        val names: Map<PlayerId, String> = players.associate { it.id to it.name }
        val progress = game.progress
        val everyone = progress.allPlayers
        return GameUi(
            gameId = game.id,
            createdAt = game.createdAt,
            settings = progress.setup.settings,
            finished = game.isFinished,
            players = everyone.map { names[it].orEmpty() },
            ranking = progress.ranking.map { rankingRow(progress, it, names) },
            series = everyone.mapIndexed { index, player -> series(game, player, index, names) },
            rounds = progress.rounds.map { round -> RoundRow(round.number, everyone.map { cell(round, it) }) },
            winners = if (game.isFinished) {
                everyone.filter { it in progress.winners }.map { names[it].orEmpty() }
            } else {
                emptyList()
            },
            nextRound = progress.nextRound.number,
            kits = if (game.isFinished) {
                emptyList()
            } else {
                everyone.filter { it in progress.kitHolders }.map { player ->
                    KitRow(player, names[player].orEmpty(), everyone.indexOf(player), used = player in game.usedKits)
                }
            },
            changes = GameChangesMapper.map(game, names),
            departed = progress.departed.map { (player, total) ->
                DepartedRow(player, names[player].orEmpty(), everyone.indexOf(player), total)
            },
        )
    }

    private fun rankingRow(progress: GameProgress, ranked: RankedPlayer, names: Map<PlayerId, String>) = GameRankingRow(
        playerId = ranked.player,
        name = names[ranked.player].orEmpty(),
        colorIndex = progress.allPlayers.indexOf(ranked.player),
        total = ranked.total,
        place = ranked.place,
        lastRound = progress.rounds.lastOrNull()?.results?.get(ranked.player)?.score,
        remaining = progress.setup.settings.pointLimit?.minus(ranked.total),
        eliminatedAt = progress.eliminations[ranked.player],
    )

    private fun cell(round: ProgressRound, player: PlayerId): RoundCell? = round.results[player]?.let { result ->
        RoundCell(
            score = result.score,
            closing = result.closing,
            rescued = result.adjustment == Adjustment.RESCUE,
            milestoneBonus = round.rules.settings.variants.milestoneBonus
                .takeIf { result.adjustment == Adjustment.MILESTONE },
            eliminated = result.eliminated,
        )
    }

    private fun series(game: SavedGame, player: PlayerId, colorIndex: Int, names: Map<PlayerId, String>): ScoreSeries {
        val progress = game.progress
        val points = MutableList<Int?>(progress.rounds.size + 1) { null }
        if (player in game.setup.players) points[0] = 0
        progress.changes.forEach { change -> change.arrivals[player]?.let { points[change.beforeRound - 1] = it } }
        // La courbe s'arrête à l'élimination ; un joueur qui revient en jeu repart de son total.
        progress.rounds.forEach { round ->
            round.results[player]?.let { result ->
                points[round.number - 1] = result.totalBefore
                points[round.number] = result.totalAfter
            }
        }
        return ScoreSeries(
            name = names[player].orEmpty(),
            colorIndex = colorIndex,
            points = points,
            rounds = progress.rounds.map { it.results[player]?.score },
        )
    }
}
