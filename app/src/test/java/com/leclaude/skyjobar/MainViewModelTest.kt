package com.leclaude.skyjobar

import androidx.compose.runtime.getValue
import com.leclaude.skyjobar.testing.FakePlatformFeatures
import com.leclaude.skyjobar.testing.FakePlayerRepository
import com.leclaude.skyjobar.testing.FakeSettingsRepository
import com.leclaude.skyjobar.testing.MainDispatcherRule
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MainViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val platform = FakePlatformFeatures()
    private val viewModel by lazy { MainViewModel(FakeSettingsRepository(), FakePlayerRepository(), platform) }

    @Test
    fun `the update banner shows once a version is ready, until closed`() {
        assertFalse(viewModel.updateBanner.value)
        platform.updateAvailable.value = true
        assertTrue(viewModel.updateBanner.value)
        viewModel.applyUpdate()
        assertEquals(1, platform.updates)
        viewModel.closeUpdateBanner()
        assertFalse(viewModel.updateBanner.value)
    }
}
