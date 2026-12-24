@file:OptIn(ExperimentalWasmJsInterop::class)

package com.leclaude.skyjobar.platform

import com.leclaude.skyjobar.data.backup.BackupFileException
import com.leclaude.skyjobar.data.backup.BackupFileStore
import com.leclaude.skyjobar.data.backup.backupFileName
import kotlinx.coroutines.await

/**
 * Fichiers de sauvegarde dans le navigateur (adresses : voir skyjobar-web.js) : fichier choisi et réécrit sur Chrome
 * et Edge, téléchargement ailleurs, fichier choisi à l'import, partage par le menu du téléphone.
 */
class WebBackupFiles : BackupFileStore {
    override fun fileName(now: Long): String = backupFileName(now)

    override suspend fun write(uri: String, text: String) {
        val result = js { skyjobarWeb.write(uri, text).await<JsString>().toString() }
        when (result) {
            "ok" -> Unit
            "permission" -> throw BackupFileException("Autorisation d'écrire à redemander", permissionNeeded = true)
            else -> throw BackupFileException("Fichier inaccessible : $result")
        }
    }

    override suspend fun read(uri: String): String =
        js { skyjobarWeb.read(uri).await<JsString?>()?.toString() } ?: throw BackupFileException("Fichier inconnu")

    override suspend fun shareable(text: String, name: String): String = skyjobarWeb.shareable(text, name)

    /** Une erreur du navigateur (fichier supprimé, disque plein…) devient une [BackupFileException]. */
    private suspend fun <T> js(block: suspend () -> T): T = try {
        block()
    } catch (e: BackupFileException) {
        throw e
    } catch (
        @Suppress("TooGenericExceptionCaught") e: Throwable,
    ) {
        throw BackupFileException(e.message ?: "Erreur du navigateur", e)
    }
}
