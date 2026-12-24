package com.leclaude.skyjobar.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.skyjobar.data.db.SkyjobarDatabase
import com.leclaude.skyjobar.data.repository.DefaultGameRepository
import com.leclaude.skyjobar.data.repository.DefaultPlayerRepository
import com.leclaude.skyjobar.data.repository.LastSetup
import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.domain.model.GameMode
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.domain.model.RoundInput
import com.leclaude.skyjobar.domain.model.Variants
import com.leclaude.skyjobar.domain.rules.GameEdit
import com.leclaude.skyjobar.domain.rules.GameLifecycle
import com.leclaude.skyjobar.domain.rules.SavedGame
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class GameRepositoryTest {

    private lateinit var database: SkyjobarDatabase
    private lateinit var games: DefaultGameRepository
    private lateinit var players: DefaultPlayerRepository
    private lateinit var seating: List<PlayerId>

    private val classic = GameMode.CLASSIC.settings
    private val withKit = GameSettings(variants = Variants(rescueKit = true))

    @Before
    fun setUp() = runTest {
        database = inMemoryDatabase()
        val time = FakeTimeSource()
        players = DefaultPlayerRepository(database.playerDao(), time)
        seating = listOf("Camille", "Paul", "Julie").map { players.addPlayer(it).getOrThrow().id }
        games = DefaultGameRepository(database, database.gameDao(), database.lastSetupDao(), time)
    }

    @After
    fun tearDown() {
        database.close()
    }

    /** Manche fermée par le premier joueur. */
    private fun round(vararg cards: Int) = RoundInput(seating.zip(cards.toList()).toMap(), closer = seating[0])

    private suspend fun game(id: Long): SavedGame = assertNotNull(games.observeGame(id).first())

    private suspend fun totals(id: Long) = seating.map { game(id).progress.totals[it] }

    @Test
    fun lastPlayersAndSettingsAreProposedForTheNextGame() = runTest {
        assertEquals(LastSetup(emptyList(), GameMode.SKYJOBAR.settings), games.lastSetup())
        games.createGame(seating, classic)
        val order = listOf(seating[2], seating[0])
        val id = games.createGame(order, GameMode.SURVIVAL.settings)
        assertEquals(LastSetup(order, GameMode.SURVIVAL.settings), games.lastSetup())
        assertEquals(order, game(id).setup.players)
        assertEquals(GameMode.SURVIVAL.settings, game(id).setup.settings)
    }

    @Test
    fun theGameEndsAtTheLimit() = runTest {
        val id = games.createGame(seating, classic)
        games.addRound(id, round(5, 60, 20))
        assertFalse(game(id).isFinished)
        games.addRound(id, round(5, 40, 20))
        val saved = game(id)
        assertFalse(assertNotNull(saved.finish).manual)
        assertEquals(setOf(seating[0]), saved.progress.winners)
        assertFailsWith<IllegalArgumentException> { games.addRound(id, round(1, 2, 3)) }
    }

    @Test
    fun invalidRoundsAreRefused() = runTest {
        val id = games.createGame(seating, classic)
        assertFailsWith<IllegalArgumentException> { games.addRound(id, round(5, 143, 20)) }
        assertFailsWith<IllegalArgumentException> { games.addRound(id, round(5, 20)) }
        assertTrue(game(id).records.isEmpty())
    }

    @Test
    fun correctingOrDeletingTheLastRoundRecomputesTheEnd() = runTest {
        val id = games.createGame(seating, classic)
        assertFailsWith<IllegalArgumentException> { games.deleteLastRound(id) }
        games.addRound(id, round(5, 60, 20))
        games.addRound(id, round(5, 40, 20))
        assertTrue(game(id).isFinished)

        games.replaceLastRound(id, round(5, 30, 20))
        assertFalse(game(id).isFinished)
        assertEquals(listOf<Int?>(10, 90, 40), totals(id))

        games.deleteLastRound(id)
        assertEquals(listOf<Int?>(5, 60, 20), totals(id))
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun everyEndOfGameIsSignalledOnceSaved() = runTest {
        val signalled = mutableListOf<Long>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { games.finishedGames.toList(signalled) }
        val id = games.createGame(seating, classic)
        games.addRound(id, round(5, 60, 20))
        assertEquals(emptyList(), signalled)
        games.addRound(id, round(5, 40, 20))
        assertEquals(listOf(id), signalled)
        // Corriger une partie qui reste terminée n'est pas une nouvelle fin de partie ; un arrêt manuel en est une.
        games.replaceLastRound(id, round(5, 45, 20))
        assertEquals(listOf(id), signalled)
        val stopped = games.createGame(seating, classic)
        games.finishGame(stopped)
        assertEquals(listOf(id, stopped), signalled)
    }

    @Test
    fun usedKitsAreKeptUntilTheRoundIsAdded() = runTest {
        val id = games.createGame(seating, withKit)
        games.addRound(id, round(5, 30, 20))
        assertEquals(setOf(seating[1]), game(id).progress.kitHolders)
        assertFailsWith<IllegalArgumentException> { games.setKitUsed(id, seating[0], used = true) }

        games.setKitUsed(id, seating[1], used = true)
        games.setKitUsed(id, seating[1], used = true)
        assertEquals(setOf(seating[1]), game(id).usedKits)
        games.setKitUsed(id, seating[1], used = false)
        assertEquals(emptySet(), game(id).usedKits)

        games.setKitUsed(id, seating[1], used = true)
        games.addRound(id, round(5, 3, 20))
        assertEquals(emptySet(), game(id).usedKits)
    }

    @Test
    fun aGameCanBeFinishedEarlyAndResumed() = runTest {
        val id = games.createGame(seating, classic)
        games.addRound(id, round(5, 60, 20))
        games.finishGame(id)
        assertTrue(assertNotNull(game(id).finish).manual)
        games.resumeGame(id)
        assertNull(game(id).finish)
        assertEquals(emptyList(), game(id).changes)
    }

    @Test
    fun resumingAFinishedGameNeedsAFartherEnd() = runTest {
        val id = games.createGame(seating, GameSettings(GameEnd.RoundCount(1)))
        games.addRound(id, round(5, 60, 20))
        assertFailsWith<IllegalArgumentException> { games.resumeGame(id) }
        assertFailsWith<IllegalArgumentException> { games.resumeGame(id, GameEnd.RoundCount(1)) }
        assertTrue(game(id).isFinished)
        games.resumeGame(id, GameEnd.RoundCount(4))
        val resumed = game(id)
        assertFalse(resumed.isFinished)
        assertEquals(GameEnd.RoundCount(4), resumed.progress.setup.settings.end)
        assertEquals(GameEnd.RoundCount(1), resumed.progress.rounds.single().rules.settings.end)
    }

    @Test
    fun editingAGameStoresTheChangeForTheNextRound() = runTest {
        val id = games.createGame(seating, classic)
        games.addRound(id, round(5, 60, 25))
        val sam = players.addPlayer("Sam").getOrThrow().id
        val table = listOf(sam, seating[0], seating[1])
        games.editGame(id, GameEdit(table, GameSettings(GameEnd.PointLimit(150)), mapOf(sam to 30)))

        val edited = game(id)
        assertEquals(2, edited.changes.single().beforeRound)
        assertEquals(table, edited.progress.nextRound.players)
        assertEquals(mapOf(seating[2] to 25), edited.progress.departed)
        // Julie est partie : une manche avec elle est refusée.
        assertFailsWith<IllegalArgumentException> { games.addRound(id, round(5, 6, 7)) }
        games.addRound(id, RoundInput(mapOf(sam to 1, seating[0] to 10, seating[1] to 45), closer = sam))
        assertEquals(mapOf(sam to 31, seating[0] to 15, seating[1] to 105), game(id).progress.totals)
        assertFalse(game(id).isFinished)
    }

    @Test
    fun undoingAnEditOrDeletingItsRoundRemovesTheChange() = runTest {
        val id = games.createGame(seating, classic)
        games.addRound(id, round(5, 60, 25))
        val edit = GameEdit(seating, GameSettings(GameEnd.PointLimit(150)))
        games.editGame(id, edit)
        games.editGame(id, edit.copy(settings = classic))
        assertEquals(emptyList(), game(id).changes)
        games.editGame(id, edit)
        games.deleteLastRound(id)
        assertEquals(emptyList(), game(id).changes)
    }

    @Test
    fun duplicateCopiesRoundsAndChanges() = runTest {
        val id = games.createGame(seating, classic)
        games.addRound(id, round(5, 60, 25))
        games.editGame(id, GameEdit(seating, GameSettings(GameEnd.PointLimit(110))))
        games.addRound(id, round(5, 50, 25))
        assertTrue(game(id).isFinished)
        assertFailsWith<IllegalArgumentException> { games.duplicateGame(id) }
        // La copie refusée n'a rien laissé.
        assertEquals(1, games.observeGames().first().size)

        val copyId = games.duplicateGame(id, GameEnd.PointLimit(200))
        val copy = game(copyId)
        assertEquals(id, copy.sourceGameId)
        assertEquals(listOf(2, 3), copy.changes.map { it.beforeRound })
        assertEquals(200, copy.progress.setup.settings.pointLimit)
        assertEquals(listOf(true, true), copy.records.map { it.inherited })
        assertEquals(game(id).progress.totals, copy.progress.totals)
        assertTrue(game(id).isFinished)
        assertEquals(listOf(copyId, id), games.observeGames().first().map { it.id })
    }

    @Test
    fun deletingAGameGivesBackItsOwnRoundsToItsCopies() = runTest {
        val id = games.createGame(seating, classic)
        games.addRound(id, round(5, 20, 25))
        val copyId = games.duplicateGame(id)
        games.addRound(copyId, round(5, 10, 20))
        val secondCopyId = games.duplicateGame(copyId)

        games.deleteGame(id)

        assertNull(games.observeGame(id).first())
        val copy = game(copyId)
        assertEquals(listOf(false, false), copy.records.map { it.inherited })
        assertNull(copy.sourceGameId)
        // La seconde copie garde ses manches héritées : la première copie les compte déjà.
        assertEquals(listOf(true, true), game(secondCopyId).records.map { it.inherited })
    }

    @Test
    fun playingAGameMakesItTheCurrentOne() = runTest {
        val first = games.createGame(seating, classic)
        val second = games.createGame(seating, classic)

        suspend fun current() = GameLifecycle.current(games.observeGames().first())?.id
        assertEquals(second, current())
        games.addRound(first, round(5, 20, 25))
        assertEquals(first, current())
        games.touchGame(second)
        assertEquals(second, current())
    }
}
