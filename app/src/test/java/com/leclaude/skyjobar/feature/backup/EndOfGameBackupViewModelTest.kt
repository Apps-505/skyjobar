package com.leclaude.skyjobar.feature.backup

import androidx.compose.foundation.layout.size
import com.leclaude.skyjobar.data.backup.BackupContent
import com.leclaude.skyjobar.data.backup.BackupFileException
import com.leclaude.skyjobar.data.backup.BackupFileStore
import com.leclaude.skyjobar.data.backup.BackupRepository
import com.leclaude.skyjobar.data.backup.ImportMode
import com.leclaude.skyjobar.data.backup.ImportResult
import com.leclaude.skyjobar.data.settings.BackupSettings
import com.leclaude.skyjobar.platform.BackupMode
import com.leclaude.skyjobar.testing.FakeGameRepository
import com.leclaude.skyjobar.testing.FakePlatformFeatures
import com.leclaude.skyjobar.testing.FakeSettingsRepository
import com.leclaude.skyjobar.testing.MainDispatcherRule
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EndOfGameBackupViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private object Backups : BackupRepository {
        override suspend fun export(): String = "{export}"

        override suspend fun hasData(): Boolean = true

        override suspend fun import(content: BackupContent, mode: ImportMode) = ImportResult(0, 0, 0)
    }

    /** [failure] : erreur renvoyée à la prochaine écriture. */
    private class Files : BackupFileStore {
        val written = mutableListOf<Pair<String, String>>()
        var failure: BackupFileException? = null

        override fun fileName(now: Long) = "skyjobar-$now.json"

        override suspend fun write(uri: String, text: String) {
            failure?.let {
                failure = null
                throw it
            }
            written += uri to text
        }

        override suspend fun read(uri: String): String = throw BackupFileException("non utilisé")

        override suspend fun shareable(text: String, name: String) = name
    }

    private val games = FakeGameRepository()
    private val files = Files()

    private fun viewModel(mode: BackupMode, settings: FakeSettingsRepository) =
        EndOfGameBackupViewModel(games, Backups, settings, files, FakePlatformFeatures(mode)) { 42L }

    @Test
    fun `automatic mode asks for the file at the first end of game, then rewrites it`() {
        val settings = FakeSettingsRepository()
        val vm = viewModel(BackupMode.AUTO, settings)
        games.finished.tryEmit(1)
        assertEquals(EndOfGamePrompt.CHOOSE_FILE, vm.uiState.value.prompt)

        vm.onAutoTarget("auto")
        assertNull(vm.uiState.value.prompt)
        assertEquals("auto", settings.backup.value.autoBackupUri)
        assertEquals(listOf("auto" to "{export}"), files.written)
        assertEquals(42L, settings.backup.value.lastExportAt)
        assertTrue(vm.uiState.value.saved)
        vm.savedShown()

        games.finished.tryEmit(2)
        assertNull(vm.uiState.value.prompt)
        assertEquals(2, files.written.size)
        assertEquals("auto", files.written.last().first)
    }

    @Test
    fun `later on the file choice asks again at the next end of game`() {
        val vm = viewModel(BackupMode.AUTO, FakeSettingsRepository())
        games.finished.tryEmit(1)
        vm.dismiss()
        assertNull(vm.uiState.value.prompt)
        games.finished.tryEmit(2)
        assertEquals(EndOfGamePrompt.CHOOSE_FILE, vm.uiState.value.prompt)
    }

    @Test
    fun `a revoked permission is asked again, then the backup is written`() {
        val settings = FakeSettingsRepository(BackupSettings(autoBackupUri = "auto"))
        val vm = viewModel(BackupMode.AUTO, settings)
        files.failure = BackupFileException("autorisation", permissionNeeded = true)
        games.finished.tryEmit(1)
        assertEquals(EndOfGamePrompt.PERMISSION, vm.uiState.value.prompt)
        vm.onPermission(granted = true)
        assertEquals(listOf("auto" to "{export}"), files.written)
    }

    @Test
    fun `a failed write offers to choose another file`() {
        val settings = FakeSettingsRepository(BackupSettings(autoBackupUri = "auto"))
        val vm = viewModel(BackupMode.AUTO, settings)
        files.failure = BackupFileException("disque plein")
        games.finished.tryEmit(1)
        assertEquals(EndOfGamePrompt.FAILED, vm.uiState.value.prompt)
        vm.onAutoTarget("other")
        assertEquals("other", settings.backup.value.autoBackupUri)
        assertEquals(listOf("other" to "{export}"), files.written)

        files.failure = BackupFileException("autorisation", permissionNeeded = true)
        games.finished.tryEmit(2)
        vm.onPermission(granted = false)
        assertEquals(EndOfGamePrompt.FAILED, vm.uiState.value.prompt)
    }

    @Test
    fun `propose mode downloads a new file each time`() {
        val settings = FakeSettingsRepository()
        val vm = viewModel(BackupMode.PROPOSE, settings)
        games.finished.tryEmit(1)
        assertEquals(EndOfGamePrompt.PROPOSE, vm.uiState.value.prompt)
        vm.saveProposed(stopProposing = false)
        assertEquals(listOf("download:skyjobar-42.json" to "{export}"), files.written)
        assertEquals(42L, settings.backup.value.lastExportAt)
        assertTrue(settings.backup.value.proposeBackup)
    }

    @Test
    fun `do not offer again stops the proposal`() {
        val settings = FakeSettingsRepository()
        val vm = viewModel(BackupMode.PROPOSE, settings)
        games.finished.tryEmit(1)
        vm.dismiss(stopProposing = true)
        assertFalse(settings.backup.value.proposeBackup)
        games.finished.tryEmit(2)
        assertNull(vm.uiState.value.prompt)
        assertTrue(files.written.isEmpty())
    }
}
