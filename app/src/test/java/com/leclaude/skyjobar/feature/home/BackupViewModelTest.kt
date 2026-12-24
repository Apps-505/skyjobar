package com.leclaude.skyjobar.feature.home

import androidx.compose.foundation.layout.size
import com.leclaude.skyjobar.data.backup.BackupContent
import com.leclaude.skyjobar.data.backup.BackupError
import com.leclaude.skyjobar.data.backup.BackupFileException
import com.leclaude.skyjobar.data.backup.BackupFileStore
import com.leclaude.skyjobar.data.backup.BackupMapper
import com.leclaude.skyjobar.data.backup.BackupRepository
import com.leclaude.skyjobar.data.backup.ImportMode
import com.leclaude.skyjobar.data.backup.ImportResult
import com.leclaude.skyjobar.domain.rules.SavedGame
import com.leclaude.skyjobar.testing.FakeGameRepository
import com.leclaude.skyjobar.testing.FakePlatformFeatures
import com.leclaude.skyjobar.testing.FakePlayerRepository
import com.leclaude.skyjobar.testing.FakeSettingsRepository
import com.leclaude.skyjobar.testing.MainDispatcherRule
import com.leclaude.skyjobar.testing.SampleGames
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class BackupViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val game = SampleGames.skyjobar()
    private val fileText = BackupMapper.encode(SampleGames.players, listOf(game), exportedAt = 1)

    private class Backups(var data: Boolean) : BackupRepository {
        val imports = mutableListOf<Pair<BackupContent, ImportMode>>()

        override suspend fun export(): String = "{export}"

        override suspend fun hasData(): Boolean = data

        override suspend fun import(content: BackupContent, mode: ImportMode): ImportResult {
            imports += content to mode
            return ImportResult(gamesAdded = content.games.size, gamesSkipped = 0, playersAdded = 0)
        }
    }

    private class Files(private val content: Map<String, String>) : BackupFileStore {
        val written = mutableMapOf<String, String>()

        override fun fileName(now: Long) = "skyjobar.json"

        override suspend fun write(uri: String, text: String) {
            if (uri == "refused") throw BackupFileException("refusé")
            written[uri] = text
        }

        override suspend fun read(uri: String): String = content[uri] ?: throw BackupFileException("absent")

        override suspend fun shareable(text: String, name: String) = "content://share/$name"
    }

    private val settings = FakeSettingsRepository()

    private val platform = FakePlatformFeatures()

    private fun viewModel(
        backups: Backups,
        files: Files = Files(mapOf("file" to fileText, "bad" to "?")),
        games: List<SavedGame> = listOf(game),
        players: FakePlayerRepository = FakePlayerRepository(SampleGames.players),
    ) = BackupViewModel(FakeGameRepository(initialGames = games), players, backups, settings, files, platform) { 42L }

    @Test
    fun `exporting writes the file and records the date`() = runTest {
        val files = Files(emptyMap())
        val vm = viewModel(Backups(data = true), files)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        vm.exportTo("folder/file")
        assertEquals("{export}", files.written["folder/file"])
        assertEquals(42L, settings.backup.value.lastExportAt)
        assertEquals(BackupMessage.Exported, vm.uiState.value.message)

        vm.messageShown()
        vm.exportTo("refused")
        assertEquals(BackupMessage.ExportFailed, vm.uiState.value.message)
    }

    @Test
    fun `sharing prepares a copy and records the date`() = runTest {
        val vm = viewModel(Backups(data = true))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        vm.share()
        assertEquals("content://share/skyjobar.json", vm.uiState.value.shareUri)
        assertEquals(42L, settings.backup.value.lastExportAt)
        vm.onShared()
        assertNull(vm.uiState.value.shareUri)
    }

    @Test
    fun `importing into an empty app merges directly`() = runTest {
        val backups = Backups(data = false)
        val vm = viewModel(backups)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        vm.importFrom("file")
        assertEquals(ImportMode.MERGE, backups.imports.single().second)
        assertEquals(BackupMessage.Imported(ImportResult(1, 0, 0)), vm.uiState.value.message)
    }

    @Test
    fun `importing over existing data asks to merge or replace`() = runTest {
        val backups = Backups(data = true)
        val vm = viewModel(backups)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        vm.importFrom("file")
        assertEquals(1, vm.uiState.value.importRequest?.games)
        assertTrue(backups.imports.isEmpty())
        vm.confirmImport(ImportMode.REPLACE)
        assertEquals(ImportMode.REPLACE, backups.imports.single().second)
        assertNull(vm.uiState.value.importRequest)
    }

    @Test
    fun `unreadable or invalid files are reported`() = runTest {
        val vm = viewModel(Backups(data = true))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        vm.importFrom("bad")
        assertEquals(BackupMessage.ImportFailed(BackupError.NOT_A_BACKUP), vm.uiState.value.message)
        vm.messageShown()
        vm.importFrom("missing")
        assertEquals(BackupMessage.ImportFailed(null), vm.uiState.value.message)
    }

    @Test
    fun `later postpones the reminder`() = runTest {
        val vm = viewModel(Backups(data = true))
        vm.snoozeReminder()
        assertEquals(42L + 7 * 86_400_000L, settings.backup.value.snoozedUntil)
    }

    @Test
    fun `an empty app offers to restore until answered`() = runTest {
        val vm = viewModel(Backups(data = false), games = emptyList(), players = FakePlayerRepository())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        assertTrue(vm.uiState.value.restoreOffer)
        vm.startWithoutRestore()
        assertFalse(vm.uiState.value.restoreOffer)
        assertTrue(settings.backup.value.restoreOfferDone)
    }

    @Test
    fun `no restore offer once there are players or games`() = runTest {
        val withPlayers = viewModel(Backups(data = true), games = emptyList())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { withPlayers.uiState.collect {} }
        assertFalse(withPlayers.uiState.value.restoreOffer)
        val withGames = viewModel(Backups(data = true), players = FakePlayerRepository())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { withGames.uiState.collect {} }
        assertFalse(withGames.uiState.value.restoreOffer)
    }

    @Test
    fun `a successful import closes the restore offer`() = runTest {
        val vm = viewModel(Backups(data = false), games = emptyList(), players = FakePlayerRepository())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        vm.importFrom("file")
        assertTrue(settings.backup.value.restoreOfferDone)
    }

    @Test
    fun `unprotected storage shows the warning once`() = runTest {
        val vm = viewModel(Backups(data = true))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        assertFalse(vm.uiState.value.storageWarning)
        platform.storageProtected.value = false
        assertTrue(vm.uiState.value.storageWarning)
        vm.storageWarningSeen()
        assertFalse(vm.uiState.value.storageWarning)
    }

    @Test
    fun `choosing the automatic file saves it and writes a backup at once`() = runTest {
        val files = Files(emptyMap())
        val vm = viewModel(Backups(data = true), files)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        vm.setAutoTarget("auto")
        assertEquals("auto", settings.backup.value.autoBackupUri)
        assertEquals("{export}", files.written["auto"])
        assertTrue(vm.uiState.value.autoBackupSet)
        assertEquals(BackupMessage.Exported, vm.uiState.value.message)
    }
}
