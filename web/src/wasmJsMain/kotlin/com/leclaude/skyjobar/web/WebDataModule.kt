package com.leclaude.skyjobar.web

import androidx.room3.Room
import androidx.sqlite.driver.web.WebWorkerSQLiteDriver
import com.leclaude.skyjobar.data.backup.BackupFileStore
import com.leclaude.skyjobar.data.db.SkyjobarDatabase
import com.leclaude.skyjobar.platform.PlatformFeatures
import com.leclaude.skyjobar.platform.WebBackupFiles
import com.leclaude.skyjobar.platform.WebPlatformFeatures
import org.koin.dsl.module
import org.w3c.dom.Worker

/**
 * Données propres au navigateur : base Room servie par un Web Worker SQLite (WASM), enregistrée dans
 * l'espace de fichiers privé du site (OPFS) ; fichiers de sauvegarde et fonctions du navigateur (skyjobar-web.js).
 */
val webDataModule = module {
    single {
        Room.databaseBuilder<SkyjobarDatabase>(name = SkyjobarDatabase.NAME)
            .setDriver(WebWorkerSQLiteDriver(sqliteWorker()))
            .build()
    }
    single<BackupFileStore> { WebBackupFiles() }
    single<PlatformFeatures> { WebPlatformFeatures() }
}

/** Worker du module npm local web/worker ; webpack le reconnaît et l'empaquette à part. */
@OptIn(ExperimentalWasmJsInterop::class)
private fun sqliteWorker(): Worker = js("""new Worker(new URL("sqlite-wasm-worker/worker.js", import.meta.url))""")
