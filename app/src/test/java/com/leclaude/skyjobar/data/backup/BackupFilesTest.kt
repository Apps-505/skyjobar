package com.leclaude.skyjobar.data.backup

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileNotFoundException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** Réécriture du fichier de sauvegarde : une coupure ou un stockage plein ne fait perdre aucune sauvegarde. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class BackupFilesTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val document = File(context.cacheDir, "document.json")
    private lateinit var documents: FakeDocuments

    /** Comme après un redémarrage de l'appli : rien n'est gardé en mémoire. */
    private fun files() = BackupFiles(context, Dispatchers.IO)

    @Before
    fun setUp() {
        documents = Robolectric.setupContentProvider(FakeDocuments::class.java, AUTHORITY)
        documents.file = document
        document.writeText("ancienne sauvegarde, plus longue")
    }

    @Test
    fun `a shorter backup leaves nothing of the previous one`() = runBlocking {
        files().write(URI, "nouvelle")
        assertEquals("nouvelle", document.readText())
        assertEquals("nouvelle", files().read(URI))
    }

    @Test
    fun `when the storage is full, the previous backup is put back`() = runBlocking {
        documents.failures += Failure.STORAGE_FULL
        assertFailsWith<BackupFileException> { files().write(URI, "nouvelle") }
        assertEquals("ancienne sauvegarde, plus longue", document.readText())
        // Refusée, la nouvelle ne revient pas au démarrage suivant.
        files().finishInterruptedWrite()
        assertEquals("ancienne sauvegarde, plus longue", document.readText())
    }

    @Test
    fun `a write cut short is finished at the next start`() = runBlocking {
        documents.failures += Failure.PROCESS_KILLED
        assertFailsWith<ProcessKilled> { files().write(URI, "nouvelle") }
        assertEquals("", document.readText())
        files().finishInterruptedWrite()
        assertEquals("nouvelle", document.readText())
    }

    @Test
    fun `a write that could not be undone is finished at the next start`() = runBlocking {
        documents.failures += listOf(Failure.STORAGE_FULL, Failure.STORAGE_FULL)
        assertFailsWith<BackupFileException> { files().write(URI, "nouvelle") }
        files().finishInterruptedWrite()
        assertEquals("nouvelle", document.readText())
    }

    @Test
    fun `nothing is written again after a complete write`() = runBlocking {
        files().write(URI, "nouvelle")
        document.writeText("modifiée depuis")
        files().finishInterruptedWrite()
        assertEquals("modifiée depuis", document.readText())
    }

    @Test
    fun `an unreachable file is tried again, unless its permission is gone`() = runBlocking {
        documents.failures += listOf(Failure.PROCESS_KILLED, Failure.UNREACHABLE)
        assertFailsWith<ProcessKilled> { files().write(URI, "nouvelle") }
        files().finishInterruptedWrite()
        assertEquals("", document.readText())
        files().finishInterruptedWrite()
        assertEquals("nouvelle", document.readText())

        documents.failures += listOf(Failure.PROCESS_KILLED, Failure.PERMISSION_GONE)
        assertFailsWith<ProcessKilled> { files().write(URI, "suivante") }
        files().finishInterruptedWrite()
        files().finishInterruptedWrite()
        assertEquals("", document.readText())
    }

    enum class Failure { STORAGE_FULL, PROCESS_KILLED, UNREACHABLE, PERMISSION_GONE }

    /** Arrêt brutal de l'appli : aucun `catch` de l'appli ne doit le traiter. */
    class ProcessKilled : Error()

    /** Fichiers d'une autre appli (Drive, Téléchargements…). [failures] : pannes des prochaines écritures. */
    class FakeDocuments : ContentProvider() {
        lateinit var file: File
        val failures = ArrayDeque<Failure>()

        override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
            if (!mode.startsWith("w")) return open(file, mode)
            return when (failures.removeFirstOrNull()) {
                null -> open(file, mode)

                Failure.STORAGE_FULL -> {
                    file.writeText("")
                    open(File("/dev/full"), "w")
                }

                Failure.PROCESS_KILLED -> {
                    file.writeText("")
                    throw ProcessKilled()
                }

                Failure.UNREACHABLE -> throw FileNotFoundException("hors ligne")

                Failure.PERMISSION_GONE -> throw SecurityException("autorisation retirée")
            }
        }

        private fun open(file: File, mode: String) =
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.parseMode(mode))

        override fun onCreate() = true

        override fun query(uri: Uri, p: Array<String>?, s: String?, a: Array<String>?, o: String?): Cursor? = null

        override fun getType(uri: Uri): String? = null

        override fun insert(uri: Uri, values: ContentValues?): Uri? = null

        override fun delete(uri: Uri, s: String?, a: Array<String>?) = 0

        override fun update(uri: Uri, values: ContentValues?, s: String?, a: Array<String>?) = 0
    }

    private companion object {
        const val AUTHORITY = "documents.test"
        const val URI = "content://$AUTHORITY/document"
    }
}
