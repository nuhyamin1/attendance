package com.example.attendance.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.attendance.data.SettingsDataStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val linkDuration: Int = 15,
    val gracePeriod: Int = 5
)

class SettingsViewModel(private val settingsDataStore: SettingsDataStore) : ViewModel() {
    
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()
    
    init {
        viewModelScope.launch {
            settingsDataStore.linkDurationMinutes.collect { duration ->
                _uiState.update { it.copy(linkDuration = duration) }
            }
        }
        viewModelScope.launch {
            settingsDataStore.gracePeriodMinutes.collect { grace ->
                _uiState.update { it.copy(gracePeriod = grace) }
            }
        }
    }
    
    fun setLinkDuration(minutes: Int) {
        viewModelScope.launch {
            settingsDataStore.setLinkDuration(minutes)
        }
    }
    
    fun setGracePeriod(minutes: Int) {
        viewModelScope.launch {
            settingsDataStore.setGracePeriod(minutes)
        }
    }
}

class SettingsViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return SettingsViewModel(SettingsDataStore(context)) as T
    }
}
