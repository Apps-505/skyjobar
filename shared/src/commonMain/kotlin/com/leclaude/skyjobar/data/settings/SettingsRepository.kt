package com.leclaude.skyjobar.data.settings

import androidx.room3.withWriteTransaction
import com.leclaude.skyjobar.data.db.AppSettingsEntity
import com.leclaude.skyjobar.data.db.SettingsDao
import com.leclaude.skyjobar.data.db.SkyjobarDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Suivi des sauvegardes (voir docs/REGLES.md, partie 10).
 *
 * @property lastExportAt date de la dernière sauvegarde réussie (export, partage, fin de partie).
 * @property snoozedUntil rappel reporté jusqu'à cette date.
 * @property autoBackupUri fichier de la sauvegarde automatique de fin de partie ; null s'il n'est pas choisi.
 * @property proposeBackup sauvegarde proposée en fin de partie (navigateurs sans sauvegarde automatique).
 * @property restoreOfferDone la proposition de restauration au démarrage a reçu une réponse.
 * @property storageWarningShown le message « Pensez à sauvegarder régulièrement » a été montré.
 */
data class BackupSettings(
    val lastExportAt: Long? = null,
    val snoozedUntil: Long? = null,
    val autoBackupUri: String? = null,
    val proposeBackup: Boolean = true,
    val restoreOfferDone: Boolean = false,
    val storageWarningShown: Boolean = false,
)

/** Réglages de l'application. */
interface SettingsRepository {
    fun observeThemeMode(): Flow<ThemeMode>

    suspend fun setThemeMode(mode: ThemeMode)

    fun observeBackup(): Flow<BackupSettings>

    /** Note un export réussi : le rappel de sauvegarde repart de cette date. */
    suspend fun setLastExport(at: Long)

    /** Reporte le rappel de sauvegarde jusqu'à [until]. */
    suspend fun snoozeBackupReminder(until: Long)

    /** Fichier de la sauvegarde automatique de fin de partie (null : aucun). */
    suspend fun setAutoBackupUri(uri: String?)

    suspend fun setProposeBackup(propose: Boolean)

    suspend fun setRestoreOfferDone()

    suspend fun setStorageWarningShown()
}

class DefaultSettingsRepository(private val database: SkyjobarDatabase, private val settingsDao: SettingsDao) :
    SettingsRepository {

    override fun observeThemeMode(): Flow<ThemeMode> = settingsDao.observe().map { settings ->
        settings?.themeMode?.let { stored -> ThemeMode.entries.firstOrNull { it.name == stored } } ?: ThemeMode.SYSTEM
    }

    override suspend fun setThemeMode(mode: ThemeMode) = update { it.copy(themeMode = mode.name) }

    override fun observeBackup(): Flow<BackupSettings> = settingsDao.observe().map { settings ->
        BackupSettings(
            lastExportAt = settings?.lastExportAt,
            snoozedUntil = settings?.backupSnoozedUntil,
            autoBackupUri = settings?.autoBackupUri,
            proposeBackup = settings?.proposeBackup ?: true,
            restoreOfferDone = settings?.restoreOfferDone ?: false,
            storageWarningShown = settings?.storageWarningShown ?: false,
        )
    }

    override suspend fun setLastExport(at: Long) = update { it.copy(lastExportAt = at, backupSnoozedUntil = null) }

    override suspend fun snoozeBackupReminder(until: Long) = update { it.copy(backupSnoozedUntil = until) }

    override suspend fun setAutoBackupUri(uri: String?) = update { it.copy(autoBackupUri = uri) }

    override suspend fun setProposeBackup(propose: Boolean) = update { it.copy(proposeBackup = propose) }

    override suspend fun setRestoreOfferDone() = update { it.copy(restoreOfferDone = true) }

    override suspend fun setStorageWarningShown() = update { it.copy(storageWarningShown = true) }

    /** Lit, modifie et enregistre la ligne de réglages, sans toucher aux autres colonnes. */
    private suspend fun update(change: (AppSettingsEntity) -> AppSettingsEntity) {
        database.withWriteTransaction {
            settingsDao.save(change(settingsDao.get() ?: AppSettingsEntity(themeMode = null)))
        }
    }
}
