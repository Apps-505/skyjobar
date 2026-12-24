package com.leclaude.skyjobar.data

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.leclaude.skyjobar.core.TimeSource
import com.leclaude.skyjobar.data.db.SkyjobarDatabase
import java.util.UUID

/** Base temporaire et vide, propre à chaque test (fichier unique dans le cache de l'appli de test). */
fun inMemoryDatabase(): SkyjobarDatabase {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val file = context.cacheDir.resolve("test-${UUID.randomUUID()}.db")
    return Room.databaseBuilder<SkyjobarDatabase>(context, file.absolutePath)
        .setDriver(AndroidSQLiteDriver())
        .build()
}

/** Horloge manuelle : chaque lecture avance d'une milliseconde. */
class FakeTimeSource(private var current: Long = 1_000) : TimeSource {
    override fun now(): Long = current++
}
