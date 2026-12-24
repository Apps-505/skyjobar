package com.leclaude.skyjobar

import android.app.Application
import com.leclaude.skyjobar.data.di.dataModule
import com.leclaude.skyjobar.di.repositoryModule
import com.leclaude.skyjobar.di.viewModelModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

/** Démarre l'injection de dépendances (Koin). */
class SkyjobarApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Robolectric recrée l'Application à chaque test dans le même processus : Koin n'est démarré qu'une fois.
        if (GlobalContext.getOrNull() == null) {
            startKoin {
                androidContext(this@SkyjobarApplication)
                modules(dataModule, repositoryModule, viewModelModule)
            }
        }
    }
}
