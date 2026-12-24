package com.leclaude.skyjobar.domain.rules

import com.leclaude.skyjobar.domain.model.GameLimits
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.domain.model.PlayerRound
import com.leclaude.skyjobar.domain.model.RoundInput

/** Joueurs, dans l'ordre autour de la table (éliminés compris), et réglages d'une partie. */
data class GameSetup(val players: List<PlayerId>, val settings: GameSettings) {
    init {
        require(players.size in GameLimits.PLAYERS) { "Nombre de joueurs invalide : ${players.size}" }
        require(players.distinct().size == players.size) { "Un joueur figure deux fois" }
    }
}

/**
 * Changement des paramètres d'une partie commencée, valable à partir de la manche [beforeRound].
 * Les manches déjà jouées gardent leurs règles.
 *
 * @property arrivals score de départ de chaque joueur qui arrive ou revient dans la partie.
 */
data class SetupChange(val beforeRound: Int, val setup: GameSetup, val arrivals: Map<PlayerId, Int> = emptyMap()) {
    init {
        require(beforeRound >= 1) { "Les manches sont numérotées à partir de 1 : $beforeRound" }
    }
}

/**
 * Une manche enregistrée.
 *
 * @property inherited vrai pour une manche copiée depuis une autre partie (partie dupliquée) :
 * elle compte dans les scores mais pas dans les statistiques.
 */
data class RoundRecord(val input: RoundInput, val inherited: Boolean = false)

/** Règles d'une manche : joueurs en jeu (éliminés exclus) et réglages. */
data class RoundRules(val number: Int, val players: List<PlayerId>, val settings: GameSettings)

/**
 * Une manche calculée.
 *
 * @property results résultat de chaque joueur en jeu.
 * @property totalsAfter totaux des joueurs présents après la manche, éliminés compris.
 */
data class ProgressRound(
    val record: RoundRecord,
    val rules: RoundRules,
    val results: Map<PlayerId, PlayerRound>,
    val totalsAfter: Map<PlayerId, Int>,
) {
    val number: Int get() = rules.number
}

/**
 * État d'une partie après ses manches et ses changements de paramètres.
 *
 * @property setup paramètres en vigueur pour la prochaine manche.
 * @property totals totaux des joueurs présents, éliminés compris : base du classement.
 * @property eliminations manche de sortie de chaque joueur éliminé.
 * @property changes changements de paramètres, dans l'ordre des manches.
 * @property allPlayers tous les joueurs ayant pris part à la partie, dans l'ordre de leur arrivée.
 * @property departed total au moment de leur départ des joueurs qui ont quitté la partie (hors classement).
 * @property kitHolders joueurs qui ont un kit de secours pour la prochaine manche.
 */
data class GameProgress(
    val setup: GameSetup,
    val rounds: List<ProgressRound>,
    val totals: Map<PlayerId, Int>,
    val eliminations: Map<PlayerId, Int>,
    val changes: List<SetupChange>,
    val allPlayers: List<PlayerId>,
    val departed: Map<PlayerId, Int>,
    val kitHolders: Set<PlayerId>,
) {
    /** Règles de la prochaine manche. */
    val nextRound: RoundRules
        get() = RoundRules(rounds.size + 1, setup.players.filterNot { it in eliminations }, setup.settings)

    /** Vrai si une règle de fin est remplie (limite, dernier survivant ou nombre de manches). */
    val isOver: Boolean
        get() {
            val maxRounds = setup.settings.end.maxRounds
            val limit = setup.settings.pointLimit
            return when {
                maxRounds != null && rounds.size >= maxRounds -> true
                setup.settings.survivalActive -> nextRound.players.size <= 1
                limit != null -> totals.values.any { it >= limit }
                else -> false
            }
        }

    val ranking: List<RankedPlayer> get() = Ranking.of(totals, eliminations)

    val winners: Set<PlayerId> get() = ranking.filter { it.place == 1 }.map { it.player }.toSet()

    /** Changement décidé avant la manche [roundNumber], s'il y en a un. */
    fun changeBefore(roundNumber: Int): SetupChange? = changes.firstOrNull { it.beforeRound == roundNumber }
}

/** Rejoue les manches d'une partie : totaux, éliminations, kits et fin de partie. Sans état. */
object GameEngine {

    /**
     * [changes] : changements de paramètres ; chacun s'applique à partir de sa manche, et un changement
     * placé après la dernière manche enregistrée vaut pour la prochaine.
     */
    fun progress(
        setup: GameSetup,
        records: List<RoundRecord>,
        changes: List<SetupChange> = emptyList(),
    ): GameProgress {
        val byRound = changes.associateBy { it.beforeRound }
        require(byRound.size == changes.size) { "Deux changements avant la même manche" }
        require(byRound.keys.all { it <= records.size + 1 }) { "Changement placé après la prochaine manche" }
        val replay = Replay(setup)
        val rounds = records.mapIndexed { index, record ->
            byRound[index + 1]?.let(replay::apply)
            replay.play(index + 1, record)
        }
        byRound[records.size + 1]?.let(replay::apply)
        val progress = GameProgress(
            setup = replay.setup,
            rounds = rounds,
            totals = replay.totals.toMap(),
            eliminations = replay.eliminations.toMap(),
            changes = changes.sortedBy { it.beforeRound },
            allPlayers = replay.everyone.toList(),
            departed = replay.departed.toMap(),
            kitHolders = replay.kits,
        )
        // Pas de prochaine manche, donc pas de kit, quand la partie est terminée.
        return if (progress.isOver) progress.copy(kitHolders = emptySet()) else progress
    }

    /** État pendant le rejeu des manches. */
    private class Replay(var setup: GameSetup) {
        val totals = LinkedHashMap(setup.players.associateWith { 0 })
        val eliminations = LinkedHashMap<PlayerId, Int>()
        val everyone = LinkedHashSet(setup.players)
        val departed = LinkedHashMap<PlayerId, Int>()
        var kits = emptySet<PlayerId>()

        fun apply(change: SetupChange) {
            val before = setup.players
            val after = change.setup.players
            require(change.arrivals.keys == after.filterNot { it in before }.toSet()) {
                "Score d'arrivée manquant ou en trop : ${change.arrivals.keys}"
            }
            before.filterNot { it in after }.forEach { departed[it] = totals.getValue(it) }
            val previous = totals.toMap()
            totals.clear()
            after.forEach { player ->
                totals[player] = change.arrivals[player] ?: previous.getValue(player)
                departed.remove(player)
                everyone += player
            }
            setup = change.setup
            val limit = setup.settings.pointLimit.takeIf { setup.settings.survivalActive }
            // Un éliminé repassé sous la limite revient en jeu, comme tous les éliminés si Survie est désactivée.
            val stillOut = eliminations.filterKeys { it in after && limit != null && totals.getValue(it) > limit }
            eliminations.clear()
            eliminations += stillOut
            kits = if (setup.settings.variants.rescueKit) kits.filter { it in after }.toSet() else emptySet()
        }

        fun play(number: Int, record: RoundRecord): ProgressRound {
            val rules = RoundRules(number, setup.players.filterNot { it in eliminations }, setup.settings)
            val scorer = RoundScorer(rules.settings)
            val results = scorer.score(rules.players.associateWith(totals::getValue), record.input)
            results.forEach { (player, result) ->
                totals[player] = result.totalAfter
                if (result.eliminated) eliminations[player] = number
            }
            kits = scorer.kitHolders(results)
            return ProgressRound(record, rules, results, totals.toMap())
        }
    }
}
