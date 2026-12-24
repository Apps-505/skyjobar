package com.leclaude.skyjobar.di

import com.leclaude.skyjobar.MainViewModel
import com.leclaude.skyjobar.feature.game.GameViewModel
import com.leclaude.skyjobar.feature.home.HomeViewModel
import com.leclaude.skyjobar.feature.newgame.NewGameViewModel
import com.leclaude.skyjobar.feature.round.RoundEntryViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** ViewModels des écrans ; le `SavedStateHandle` (arguments de navigation) est fourni par Koin. */
val viewModelModule = module {
    viewModelOf(::MainViewModel)
    viewModelOf(::HomeViewModel)
    viewModelOf(::NewGameViewModel)
    viewModelOf(::GameViewModel)
    viewModelOf(::RoundEntryViewModel)
}
