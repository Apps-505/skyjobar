package com.leclaude.skyjobar.data.settings

import androidx.room3.withWriteTransaction
import com.leclaude.skyjobar.data.db.AppSettingsEntity
import com.leclaude.skyjobar.data.db.SettingsDao
import com.leclaude.skyjobar.data.db.SkyjobarDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Réglages de l'application. */
interface SettingsRepository {
    fun observeThemeMode(): Flow<ThemeMode>

    suspend fun setThemeMode(mode: ThemeMode)
}

class DefaultSettingsRepository(private val database: SkyjobarDatabase, private val settingsDao: SettingsDao) :
    SettingsRepository {

    override fun observeThemeMode(): Flow<ThemeMode> = settingsDao.observe().map { settings ->
        settings?.themeMode?.let { stored -> ThemeMode.entries.firstOrNull { it.name == stored } } ?: ThemeMode.SYSTEM
    }

    override suspend fun setThemeMode(mode: ThemeMode) = update { it.copy(themeMode = mode.name) }

    /** Lit, modifie et enregistre la ligne de réglages, sans toucher aux autres colonnes. */
    private suspend fun update(change: (AppSettingsEntity) -> AppSettingsEntity) {
        database.withWriteTransaction {
            settingsDao.save(change(settingsDao.get() ?: AppSettingsEntity(themeMode = null)))
        }
    }
}
