package com.leclaude.skyjobar

import androidx.compose.runtime.Composable
import com.leclaude.skyjobar.feature.home.HomeScreen
import com.leclaude.skyjobar.ui.theme.SkyjobarTheme

/** Racine de l'interface, commune à l'appli Android et à la future version web. */
@Composable
fun App() {
    SkyjobarTheme { HomeScreen() }
}
