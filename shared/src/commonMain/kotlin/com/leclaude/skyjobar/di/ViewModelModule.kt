package com.leclaude.skyjobar.di

import com.leclaude.skyjobar.MainViewModel
import com.leclaude.skyjobar.feature.backup.EndOfGameBackupViewModel
import com.leclaude.skyjobar.feature.editgame.EditGameViewModel
import com.leclaude.skyjobar.feature.game.GameViewModel
import com.leclaude.skyjobar.feature.history.HistoryViewModel
import com.leclaude.skyjobar.feature.home.BackupViewModel
import com.leclaude.skyjobar.feature.home.HomeViewModel
import com.leclaude.skyjobar.feature.newgame.NewGameViewModel
import com.leclaude.skyjobar.feature.players.PlayersViewModel
import com.leclaude.skyjobar.feature.round.RoundEntryViewModel
import com.leclaude.skyjobar.feature.stats.PlayerStatsViewModel
import com.leclaude.skyjobar.ui.format.DateNamesProvider
import com.leclaude.skyjobar.ui.format.ResourceDateNames
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** ViewModels des écrans ; le `SavedStateHandle` (arguments de navigation) est fourni par Koin. */
val viewModelModule = module {
    viewModelOf(::MainViewModel)
    viewModelOf(::HomeViewModel)
    viewModelOf(::BackupViewModel)
    viewModelOf(::EndOfGameBackupViewModel)
    viewModelOf(::NewGameViewModel)
    viewModelOf(::GameViewModel)
    viewModelOf(::RoundEntryViewModel)
    viewModelOf(::EditGameViewModel)
    viewModelOf(::HistoryViewModel)
    viewModelOf(::PlayersViewModel)
    viewModelOf(::PlayerStatsViewModel)
    single<DateNamesProvider> { ResourceDateNames() }
}
