package com.example.attendance.ui.classes

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.attendance.data.model.Class
import com.example.attendance.data.repository.ClassRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ClassUiState(
    val classes: List<Class> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null
)

class ClassViewModel(private val classRepository: ClassRepository) : ViewModel() {
    
    private val _uiState = MutableStateFlow(ClassUiState())
    val uiState: StateFlow<ClassUiState> = _uiState.asStateFlow()
    
    init {
        loadClasses()
    }
    
    private fun loadClasses() {
        viewModelScope.launch {
            try {
                classRepository.getClasses().collect { classes ->
                    _uiState.update { it.copy(classes = classes, isLoading = false) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }
    
    fun addClass(name: String, description: String) {
        viewModelScope.launch {
            val result = classRepository.addClass(name, description)
            result.onFailure { exception ->
                _uiState.update { it.copy(error = exception.message) }
            }
        }
    }
    
    fun updateClass(classId: String, name: String, description: String) {
        viewModelScope.launch {
            val result = classRepository.updateClass(classId, name, description)
            result.onFailure { exception ->
                _uiState.update { it.copy(error = exception.message) }
            }
        }
    }
    
    fun deleteClass(classId: String) {
        viewModelScope.launch {
            val result = classRepository.deleteClass(classId)
            result.onFailure { exception ->
                _uiState.update { it.copy(error = exception.message) }
            }
        }
    }
    
    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}

class ClassViewModelFactory : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: java.lang.Class<T>): T {
        return ClassViewModel(ClassRepository()) as T
    }
}
