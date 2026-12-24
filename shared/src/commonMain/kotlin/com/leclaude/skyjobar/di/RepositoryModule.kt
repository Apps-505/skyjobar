package com.leclaude.skyjobar.di

import com.leclaude.skyjobar.core.SystemTimeSource
import com.leclaude.skyjobar.core.TimeSource
import com.leclaude.skyjobar.data.backup.BackupRepository
import com.leclaude.skyjobar.data.backup.DefaultBackupRepository
import com.leclaude.skyjobar.data.db.SkyjobarDatabase
import com.leclaude.skyjobar.data.repository.DefaultGameRepository
import com.leclaude.skyjobar.data.repository.DefaultPlayerRepository
import com.leclaude.skyjobar.data.repository.GameRepository
import com.leclaude.skyjobar.data.repository.PlayerRepository
import com.leclaude.skyjobar.data.settings.DefaultSettingsRepository
import com.leclaude.skyjobar.data.settings.SettingsRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/**
 * DAO, dépôts et horloge, communs aux plateformes. Chacune fournit en plus la base
 * [SkyjobarDatabase], les fichiers de sauvegarde (`BackupFileStore`) et ses particularités (`PlatformFeatures`).
 */
val repositoryModule = module {
    single { get<SkyjobarDatabase>().playerDao() }
    single { get<SkyjobarDatabase>().gameDao() }
    single { get<SkyjobarDatabase>().lastSetupDao() }
    single { get<SkyjobarDatabase>().settingsDao() }

    singleOf(::SystemTimeSource) { bind<TimeSource>() }
    singleOf(::DefaultPlayerRepository) { bind<PlayerRepository>() }
    singleOf(::DefaultGameRepository) { bind<GameRepository>() }
    singleOf(::DefaultSettingsRepository) { bind<SettingsRepository>() }
    singleOf(::DefaultBackupRepository) { bind<BackupRepository>() }
}
