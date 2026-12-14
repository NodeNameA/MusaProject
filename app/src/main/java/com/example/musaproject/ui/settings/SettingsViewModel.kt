package com.example.musaproject.ui.settings

import android.app.Application
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.musaproject.R
import com.example.musaproject.data.FinanceRepository
import com.example.musaproject.data.SettingsRepository
import com.example.musaproject.data.ThemeMode
import com.example.musaproject.ui.SnackbarMessage
import com.example.musaproject.util.CsvExporter
import com.example.musaproject.util.runCatchingSuspend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(
    private val settings: SettingsRepository,
    private val repository: FinanceRepository,
    private val application: Application,
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = settings.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.SYSTEM)

    private val _messages = Channel<SnackbarMessage>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch {
            runCatchingSuspend { settings.setThemeMode(mode) }
                .onFailure { _messages.send(SnackbarMessage(R.string.error_generic)) }
        }
    }

    fun exportCsv(uri: Uri) {
        viewModelScope.launch {
            val result = runCatchingSuspend {
                val csv = CsvExporter.build(repository.getAllTransactions())
                withContext(Dispatchers.IO) {
                    val stream = application.contentResolver.openOutputStream(uri, "wt")
                        ?: error("Cannot open $uri")
                    stream.bufferedWriter(Charsets.UTF_8).use {
                        it.write('\uFEFF'.code)
                        it.write(csv)
                    }
                }
            }
            _messages.send(
                SnackbarMessage(if (result.isSuccess) R.string.export_success else R.string.export_failed),
            )
        }
    }
}
