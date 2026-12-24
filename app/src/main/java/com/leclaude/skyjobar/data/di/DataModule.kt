package com.leclaude.skyjobar.data.di

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.leclaude.skyjobar.data.db.SkyjobarDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/** Propre à Android : base Room (pilote SQLite d'Android). */
val dataModule = module {
    single {
        val context = androidContext()
        Room.databaseBuilder<SkyjobarDatabase>(context, context.getDatabasePath(SkyjobarDatabase.NAME).absolutePath)
            .setDriver(AndroidSQLiteDriver())
            .build()
    }
}
