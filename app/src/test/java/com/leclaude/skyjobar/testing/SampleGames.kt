package com.leclaude.skyjobar.testing

import com.leclaude.skyjobar.domain.model.GameMode
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.model.Player
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.domain.model.RoundInput
import com.leclaude.skyjobar.domain.rules.GameSetup
import com.leclaude.skyjobar.domain.rules.RoundRecord
import com.leclaude.skyjobar.domain.rules.SavedGame

/** Joueurs et parties d'exemple pour les tests de l'application. */
object SampleGames {
    val icons = mapOf(
        "Camille" to "fox",
        "Paul" to "octopus",
        "Julie" to "sunflower",
        "Sam" to "trumpet",
        "Léa" to "butterfly",
    )
    val players = icons.entries.mapIndexed { index, (name, icon) -> Player(PlayerId(index + 1L), name, icon) }
    val ids = players.map { it.id }

    /** Scores dans l'ordre des joueurs ; [closer] : place du joueur qui a fermé. */
    fun round(vararg scores: Int, closer: Int = 0) = RoundInput(ids.zip(scores.toList()).toMap(), ids[closer])

    fun game(settings: GameSettings, vararg rounds: RoundInput, playerCount: Int = 4) = SavedGame(
        id = 1,
        createdAt = 1_766_200_000_000,
        setup = GameSetup(ids.take(playerCount), settings),
        records = rounds.map { RoundRecord(it) },
        finish = null,
    )

    /** Partie Skyjobar : palier, fermeture ratée, sauvetage et kit y figurent. */
    fun skyjobar() = game(
        GameMode.SKYJOBAR.settings,
        round(4, 25, 31, 18),
        round(12, 38, 9, 27, closer = 3),
        round(20, 17, 14, 11, closer = 3),
        round(8, 25, -3, 22, closer = 2),
    )

    /** Partie Survie : Paul est sorti. */
    fun survival() = game(
        GameMode.SURVIVAL.settings,
        round(6, 52, 31, 18),
        round(12, 58, 9, 28),
        round(22, 0, 17, 9).let { it.copy(scores = it.scores - ids[1]) },
    )
}
