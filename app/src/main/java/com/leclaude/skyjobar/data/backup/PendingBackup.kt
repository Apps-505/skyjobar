package com.leclaude.skyjobar.data.backup

import android.util.AtomicFile
import java.io.File
import java.io.FileNotFoundException

/** Sauvegarde [text] à écrire dans le document [uri]. */
data class PendingWrite(val uri: String, val text: String)

/** Copie privée de la sauvegarde en cours d'écriture : [file] n'existe que si cette écriture n'est pas finie. */
class PendingBackup(file: File) {
    private val file = AtomicFile(file)

    fun save(write: PendingWrite) {
        val stream = file.startWrite()
        try {
            stream.write("${write.uri}\n${write.text}".toByteArray())
            file.finishWrite(stream)
        } finally {
            // Sans effet si l'écriture est finie.
            file.failWrite(stream)
        }
    }

    fun load(): PendingWrite? {
        val content = try {
            file.readFully().decodeToString()
        } catch (_: FileNotFoundException) {
            return null
        }
        return PendingWrite(uri = content.substringBefore('\n'), text = content.substringAfter('\n'))
    }

    fun clear() = file.delete()
}
