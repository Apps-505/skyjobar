package com.leclaude.skyjobar.data

import androidx.room3.Room
import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.leclaude.skyjobar.data.db.SkyjobarDatabase
import com.leclaude.skyjobar.data.settings.BackupSettings
import com.leclaude.skyjobar.data.settings.DefaultSettingsRepository
import com.leclaude.skyjobar.data.settings.ThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals

/** Migrations du schéma, vérifiées à partir des schémas exportés dans `shared/schemas/`. */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val file = instrumentation.targetContext.getDatabasePath(TEST_DB)

    /** Chaque test part d'un fichier absent : le helper refuse de créer une base qui existe déjà. */
    @Before
    fun deleteDatabase() {
        instrumentation.targetContext.deleteDatabase(TEST_DB)
    }

    @get:Rule
    val helper = MigrationTestHelper(
        instrumentation = instrumentation,
        file = file,
        driver = AndroidSQLiteDriver(),
        databaseClass = SkyjobarDatabase::class,
    )

    @Test
    fun migrate1To2KeepsDataAndNeverBackedUp() = runTest {
        helper.createDatabase(1).apply {
            execSQL("INSERT INTO players (id, name, created_at, icon) VALUES (1, 'Camille', 0, 'fox')")
            execSQL("INSERT INTO app_settings (id, theme_mode) VALUES (0, 'DARK')")
            close()
        }
        helper.runMigrationsAndValidate(2).close()

        val database = Room.databaseBuilder<SkyjobarDatabase>(instrumentation.targetContext, file.absolutePath)
            .setDriver(AndroidSQLiteDriver())
            .build()
        val settings = DefaultSettingsRepository(database, database.settingsDao())
        assertEquals(listOf("Camille"), database.playerDao().getAll().map { it.name })
        assertEquals(ThemeMode.DARK, settings.observeThemeMode().first())
        assertEquals(BackupSettings(), settings.observeBackup().first())
        database.close()
    }

    private companion object {
        const val TEST_DB = "migration-test.db"
    }
}
