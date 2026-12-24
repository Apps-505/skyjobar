package com.leclaude.skyjobar.data.backup

import com.leclaude.skyjobar.domain.model.Player
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.domain.model.RoundInput
import com.leclaude.skyjobar.domain.rules.FinishState
import com.leclaude.skyjobar.domain.rules.GameSetup
import com.leclaude.skyjobar.domain.rules.RoundRecord
import com.leclaude.skyjobar.domain.rules.RoundScorer
import com.leclaude.skyjobar.domain.rules.SavedGame
import com.leclaude.skyjobar.domain.rules.SetupChange
import kotlinx.serialization.json.Json

/** Raison du refus d'un fichier à importer. */
enum class BackupError { NOT_A_BACKUP, NEWER_VERSION, INVALID_CONTENT }

class BackupException(val error: BackupError, message: String, cause: Throwable? = null) : Exception(message, cause)

/** Joueur lu dans un fichier ; [icon] peut manquer. */
data class ImportedPlayer(val id: PlayerId, val name: String, val icon: String?)

/**
 * Contenu d'un fichier, vérifié et converti dans le domaine.
 * Les identifiants des joueurs et des parties sont ceux du fichier.
 */
data class BackupContent(val players: List<ImportedPlayer>, val games: List<SavedGame>)

/** Conversion entre les données de l'application et le fichier de sauvegarde. */
object BackupMapper {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(players: List<Player>, games: List<SavedGame>, exportedAt: Long): String =
        json.encodeToString(BackupFile.serializer(), BackupWriter.toFile(players, games, exportedAt))

    /** Lit et vérifie un fichier ; lève une [BackupException] s'il ne peut pas être importé. */
    fun decode(text: String): BackupContent {
        val header = guard(BackupError.NOT_A_BACKUP) { json.decodeFromString(BackupHeader.serializer(), text) }
        check(header.format == BackupFile.FORMAT, BackupError.NOT_A_BACKUP) { "Format ${header.format}" }
        check(header.version <= BackupFile.CURRENT_VERSION, BackupError.NEWER_VERSION) { "Version ${header.version}" }
        return guard(BackupError.INVALID_CONTENT) {
            toContent(json.decodeFromString(BackupFile.serializer(), text))
        }
    }

    private fun check(condition: Boolean, error: BackupError, message: () -> String) {
        if (!condition) throw BackupException(error, message())
    }

    /** Convertit les erreurs de lecture ou de contrôle en [BackupException]. */
    private fun <T> guard(error: BackupError, block: () -> T): T = try {
        block()
    } catch (e: IllegalArgumentException) {
        // Comprend les erreurs de lecture JSON (SerializationException).
        throw BackupException(error, e.message.orEmpty(), e)
    } catch (e: IllegalStateException) {
        throw BackupException(error, e.message.orEmpty(), e)
    }

    private fun toContent(file: BackupFile): BackupContent {
        val names = file.players.map { it.name.trim() }
        require(names.none { it.isEmpty() }) { "Nom de joueur vide" }
        requireDistinct(names.map { it.lowercase() }) { "Noms de joueurs en double" }
        requireDistinct(file.players.map { it.id }) { "Identifiants de joueurs en double" }
        requireDistinct(file.games.map { it.id }) { "Identifiants de parties en double" }
        val known = file.players.map { it.id }.toSet()
        return BackupContent(
            players = file.players.map { ImportedPlayer(PlayerId(it.id), it.name.trim(), it.icon) },
            games = file.games.map { toGame(it, known) },
        )
    }

    private fun requireDistinct(values: List<Any>, message: () -> String) =
        require(values.toSet().size == values.size, message)

    private fun toGame(game: BackupGame, knownPlayers: Set<Long>): SavedGame {
        val seated = game.seats + game.usedKits + game.changes.flatMap { it.seats }
        require(knownPlayers.containsAll(seated)) { "Partie ${game.id} : joueur inconnu" }
        val saved = SavedGame(
            id = game.id,
            createdAt = game.createdAt,
            setup = GameSetup(game.seats.map(::PlayerId), BackupSettingsMapper.toDomain(game.settings)),
            records = game.rounds.map(::toRecord),
            finish = game.finishedAt?.let { FinishState(it, game.finishedManually) },
            sourceGameId = game.sourceGameId,
            usedKits = game.usedKits.map(::PlayerId).toSet(),
            lastActivityAt = maxOf(game.lastActivityAt, game.createdAt),
            changes = game.changes.map(::toChange),
        )
        requirePlayable(saved)
        return saved
    }

    private fun toRecord(round: BackupRound): RoundRecord {
        requireDistinct(round.scores.map { it.player }) { "Deux scores pour un joueur" }
        val scores = round.scores.associate { PlayerId(it.player) to it.cards }
        return RoundRecord(RoundInput(scores, PlayerId(round.closer)), round.inherited)
    }

    private fun toChange(change: BackupChange): SetupChange = SetupChange(
        beforeRound = change.beforeRound,
        setup = GameSetup(change.seats.map(::PlayerId), BackupSettingsMapper.toDomain(change.settings)),
        arrivals = change.arrivals.associate { PlayerId(it.player) to it.score },
    )

    /**
     * Rejoue la partie : chaque manche est vérifiée avec ses propres règles, chaque changement avec les joueurs
     * présents à ce moment.
     */
    private fun requirePlayable(game: SavedGame) {
        val rounds = runCatching { game.progress.rounds }
            .getOrElse { throw IllegalArgumentException("Partie ${game.id} : ${it.message}", it) }
        rounds.forEach { round ->
            val errors = RoundScorer.validate(round.record.input, round.rules.players)
            require(errors.isEmpty()) { "Partie ${game.id}, manche ${round.number} : $errors" }
        }
    }
}
