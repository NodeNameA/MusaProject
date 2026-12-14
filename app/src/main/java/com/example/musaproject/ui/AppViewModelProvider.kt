package com.example.musaproject.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.musaproject.MusaApp
import com.example.musaproject.ui.categories.CategoriesViewModel
import com.example.musaproject.ui.settings.SettingsViewModel
import com.example.musaproject.ui.stats.StatsViewModel
import com.example.musaproject.ui.transactions.EditTransactionViewModel
import com.example.musaproject.ui.transactions.TransactionsViewModel

private fun CreationExtras.app() = this[APPLICATION_KEY] as MusaApp
private fun CreationExtras.repository() = app().repository

object AppViewModelProvider {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer { SettingsViewModel(app().settings, repository(), app()) }
        initializer { TransactionsViewModel(repository()) }
        initializer { StatsViewModel(repository()) }
        initializer { CategoriesViewModel(repository()) }
        initializer { EditTransactionViewModel(repository(), createSavedStateHandle()) }
    }
}
