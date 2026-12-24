package com.leclaude.skyjobar.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.skyjobar.data.db.SkyjobarDatabase
import com.leclaude.skyjobar.data.settings.DefaultSettingsRepository
import com.leclaude.skyjobar.data.settings.ThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
class SettingsRepositoryTest {

    private lateinit var database: SkyjobarDatabase
    private lateinit var settings: DefaultSettingsRepository

    @Before
    fun setUp() {
        database = inMemoryDatabase()
        settings = DefaultSettingsRepository(database, database.settingsDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun themeFollowsThePhoneUntilChosen() = runTest {
        assertEquals(ThemeMode.SYSTEM, settings.observeThemeMode().first())
        settings.setThemeMode(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, settings.observeThemeMode().first())
        settings.setThemeMode(ThemeMode.LIGHT)
        assertEquals(ThemeMode.LIGHT, settings.observeThemeMode().first())
    }
}
