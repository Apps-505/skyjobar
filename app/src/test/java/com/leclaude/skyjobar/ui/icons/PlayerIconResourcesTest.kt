package com.leclaude.skyjobar.ui.icons

import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.test.runTest
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.decodeToImageVector
import org.jetbrains.compose.resources.getDrawableResourceBytes
import org.jetbrains.compose.resources.getSystemResourceEnvironment
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.test.assertTrue

/** Chaque icône du catalogue existe et se lit comme image vectorielle (évite une icône vide à l'écran). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class PlayerIconResourcesTest {

    @OptIn(ExperimentalResourceApi::class)
    @Test
    fun everyIconDecodes() = runTest {
        val environment = getSystemResourceEnvironment()
        val failures = PlayerIcons.all.mapNotNull { icon ->
            runCatching {
                getDrawableResourceBytes(environment, icon.drawable).decodeToImageVector(Density(1f))
            }.exceptionOrNull()?.let { "${icon.id} : ${it.message}" }
        }
        assertTrue(failures.isEmpty(), failures.joinToString("\n"))
    }
}
