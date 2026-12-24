package com.leclaude.skyjobar.data.backup

import android.content.Context
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/** Fichiers de sauvegarde sur Android : documents choisis par l'utilisateur, copie partagée par le FileProvider. */
class BackupFiles(private val context: Context, private val ioDispatcher: CoroutineDispatcher) : BackupFileStore {

    override fun fileName(now: Long): String = backupFileName(now)

    override suspend fun write(uri: String, text: String) = io {
        val stream = context.contentResolver.openOutputStream(uri.toUri(), "wt") ?: throw IOException(INACCESSIBLE)
        stream.bufferedWriter().use { it.write(text) }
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
        private const val INACCESSIBLE = "Fichier inaccessible"
    }
}
