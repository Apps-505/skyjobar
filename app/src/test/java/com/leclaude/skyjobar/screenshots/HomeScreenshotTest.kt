package com.leclaude.skyjobar.screenshots

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.skyjobar.feature.home.HomeScreen
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xxhdpi")
class HomeScreenshotTest : ScreenshotTest() {

    @Test
    fun home() = capture("home") { HomeScreen() }

    @Test
    fun homeDark() = capture("home_dark", darkTheme = true) { HomeScreen() }
}
