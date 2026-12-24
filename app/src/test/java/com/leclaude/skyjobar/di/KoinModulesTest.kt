package com.leclaude.skyjobar.di

import android.content.Context
import com.leclaude.skyjobar.data.di.dataModule
import org.junit.Test
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.module
import org.koin.test.verify.verify

/**
 * Vérifie le câblage de l'injection de dépendances sans lancer l'application : chaque paramètre de constructeur
 * a une définition. Context, fourni par Android, est exclu.
 */
@OptIn(KoinExperimentalAPI::class)
class KoinModulesTest {
    @Test
    fun androidModulesAreComplete() {
        module { includes(dataModule, repositoryModule) }
            .verify(extraTypes = listOf(Context::class))
    }
}
