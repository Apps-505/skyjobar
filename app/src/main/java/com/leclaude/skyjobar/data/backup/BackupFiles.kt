package com.leclaude.skyjobar.data.backup

import android.content.Context
import android.util.Log
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/** Fichiers de sauvegarde sur Android : documents choisis par l'utilisateur, copie partagée par le FileProvider. */
class BackupFiles(private val context: Context, private val ioDispatcher: CoroutineDispatcher) : BackupFileStore {

    override fun fileName(now: Long): String = backupFileName(now)

    /** Dossier que la sauvegarde d'Android ne copie pas : les parties sont déjà dans la base. */
    private val pending = PendingBackup(File(context.noBackupFilesDir, PENDING_FILE))
    private val writing = Mutex()

    /**
     * Android vide le document avant de l'écrire : arrêtée au milieu, l'écriture perdrait la sauvegarde précédente.
     * La nouvelle est donc d'abord gardée dans l'appli, puis [finishInterruptedWrite] la termine au démarrage suivant.
     * Écriture refusée (stockage plein…) : la précédente est remise.
     */
    override suspend fun write(uri: String, text: String) = writing.withLock {
        io {
            val previous = readOrNull(uri)
            pending.save(PendingWrite(uri, text))
            try {
                overwrite(uri, text)
            } catch (e: IOException) {
                if (!previous.isNullOrEmpty()) overwrite(uri, previous)
                pending.clear()
                throw e
            }
            pending.clear()
        }
    }

    /** Termine l'écriture coupée par un arrêt de l'appli, ou plus tard si le fichier est inaccessible. */
    suspend fun finishInterruptedWrite() = writing.withLock {
        withContext(ioDispatcher) {
            val write = pending.load() ?: return@withContext
            try {
                overwrite(write.uri, write.text)
                pending.clear()
            } catch (e: IOException) {
                Log.w(TAG, "Sauvegarde interrompue : fichier inaccessible", e)
            } catch (e: SecurityException) {
                Log.w(TAG, "Sauvegarde interrompue : autorisation retirée", e)
                pending.clear()
            }
        }
    }

    private fun overwrite(uri: String, text: String) {
        // « t » vide d'abord le fichier : une sauvegarde plus courte ne laisse rien de l'ancienne.
        val stream = context.contentResolver.openOutputStream(uri.toUri(), "wt") ?: throw IOException(INACCESSIBLE)
        stream.bufferedWriter().use { it.write(text) }
    }

    /** Contenu actuel du document ; null s'il est nouveau ou illisible. */
    private fun readOrNull(uri: String): String? = try {
        context.contentResolver.openInputStream(uri.toUri())?.bufferedReader()?.use { it.readText() }
    } catch (e: IOException) {
        Log.i(TAG, "Pas de sauvegarde précédente à garder", e)
        null
    } catch (e: SecurityException) {
        Log.i(TAG, "Pas de sauvegarde précédente à garder", e)
        null
    }

    override suspend fun read(uri: String): String = io {
        val stream = context.contentResolver.openInputStream(uri.toUri()) ?: throw IOException(INACCESSIBLE)
        stream.bufferedReader().use { it.readText() }
    }

    /** Copie dans le cache de l'application, partagée par le FileProvider. */
    override suspend fun shareable(text: String, name: String): String = io {
        val folder = File(context.cacheDir, SHARE_FOLDER).apply { mkdirs() }
        folder.listFiles()?.forEach { it.delete() }
        val file = File(folder, name).apply { writeText(text) }
        FileProvider.getUriForFile(context, context.packageName + AUTHORITY_SUFFIX, file).toString()
    }

    /** Exécute un accès fichier hors du fil principal ; ses erreurs deviennent des [BackupFileException]. */
    private suspend fun <T> io(block: () -> T): T = withContext(ioDispatcher) {
        try {
            block()
        } catch (e: IOException) {
            throw BackupFileException(e.message.orEmpty(), e)
        } catch (e: SecurityException) {
            throw BackupFileException(e.message.orEmpty(), e)
        }
    }

    companion object {
        const val SHARE_FOLDER = "backups"
        const val AUTHORITY_SUFFIX = ".files"
        private const val TAG = "BackupFiles"
        private const val PENDING_FILE = "backup-pending"
        private const val INACCESSIBLE = "Fichier inaccessible"
    }
}
