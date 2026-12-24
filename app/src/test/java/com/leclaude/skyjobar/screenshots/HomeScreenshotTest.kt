package com.leclaude.skyjobar.screenshots

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.skyjobar.domain.rules.FinishState
import com.leclaude.skyjobar.feature.home.HomeScreen
import com.leclaude.skyjobar.feature.home.HomeUiMapper
import com.leclaude.skyjobar.feature.home.HomeUiState
import com.leclaude.skyjobar.testing.SampleGames
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xxhdpi")
class HomeScreenshotTest : ScreenshotTest() {

    private val state = HomeUiMapper.map(
        listOf(
            SampleGames.skyjobar(),
            SampleGames.survival().copy(id = 2, finish = FinishState(at = 1_766_000_000_000, manual = true)),
            SampleGames.skyjobar().copy(id = 3, finish = FinishState(at = 1_765_000_000_000, manual = false)),
        ),
        SampleGames.players,
    )

    @Test
    fun home() = capture("home") { HomeScreen(state) }

    @Test
    fun homeDark() = capture("home_dark", darkTheme = true) { HomeScreen(state) }

    @Test
    @Config(qualifiers = "en-w411dp-h891dp-xxhdpi")
    fun homeEmpty() = capture("home_empty_en") { HomeScreen(HomeUiState(loading = false)) }
}
