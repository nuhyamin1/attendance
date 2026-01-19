package com.example.attendance.ui.session

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.attendance.data.SettingsDataStore
import com.example.attendance.data.model.AttendanceRecord
import com.example.attendance.data.model.Class
import com.example.attendance.data.model.Session
import com.example.attendance.data.repository.AttendanceRepository
import com.example.attendance.data.repository.SessionRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class SessionUiState(
    val activeSessions: List<Session> = emptyList(),
    val allSessions: List<Session> = emptyList(),
    val currentSession: Session? = null,
    val attendanceRecords: List<AttendanceRecord> = emptyList(),
    val linkDuration: Int = 15,
    val gracePeriod: Int = 5,
    val isLoading: Boolean = false,
    val shareLink: String? = null,
    val error: String? = null
)

class SessionViewModel(
    private val sessionRepository: SessionRepository,
    private val attendanceRepository: AttendanceRepository,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(SessionUiState())
    val uiState: StateFlow<SessionUiState> = _uiState.asStateFlow()
    
    init {
        loadSettings()
        loadActiveSessions()
        loadAllSessions()
    }
    
    private fun loadSettings() {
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
    
    private fun loadActiveSessions() {
        viewModelScope.launch {
            sessionRepository.getActiveSessions().collect { sessions ->
                _uiState.update { it.copy(activeSessions = sessions) }
            }
        }
    }
    
    private fun loadAllSessions() {
        viewModelScope.launch {
            sessionRepository.getAllSessions().collect { sessions ->
                _uiState.update { it.copy(allSessions = sessions) }
            }
        }
    }
    
    fun createSession(classItem: Class, webAppUrl: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            
            val result = sessionRepository.createSession(
                classId = classItem.id,
                className = classItem.name,
                durationMinutes = _uiState.value.linkDuration,
                gracePeriodMinutes = _uiState.value.gracePeriod
            )
            
            result.fold(
                onSuccess = { session ->
                    val link = "$webAppUrl?s=${session.id}"
                    _uiState.update { 
                        it.copy(
                            isLoading = false, 
                            currentSession = session,
                            shareLink = link
                        ) 
                    }
                    watchAttendance(session.id)
                },
                onFailure = { exception ->
                    _uiState.update { 
                        it.copy(isLoading = false, error = exception.message) 
                    }
                }
            )
        }
    }
    
    fun watchAttendance(sessionId: String) {
        viewModelScope.launch {
            attendanceRepository.getAttendanceForSession(sessionId).collect { records ->
                _uiState.update { it.copy(attendanceRecords = records) }
            }
        }
    }
    
    fun endSession(sessionId: String) {
        viewModelScope.launch {
            sessionRepository.endSession(sessionId)
            _uiState.update { it.copy(currentSession = null, shareLink = null) }
        }
    }
    
    fun selectSession(session: Session) {
        _uiState.update { it.copy(currentSession = session) }
        watchAttendance(session.id)
    }
    
    fun clearCurrentSession() {
        _uiState.update { it.copy(currentSession = null, shareLink = null, attendanceRecords = emptyList()) }
    }
    
    fun loadExistingSession(sessionId: String, webAppUrl: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            
            val session = sessionRepository.getSessionById(sessionId)
            if (session != null) {
                val link = "$webAppUrl?s=${session.id}"
                _uiState.update { 
                    it.copy(
                        isLoading = false,
                        currentSession = session,
                        shareLink = if (session.isActive) link else null
                    ) 
                }
                watchAttendance(session.id)
            } else {
                _uiState.update { it.copy(isLoading = false, error = "Session not found") }
            }
        }
    }
    
    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            sessionRepository.deleteSession(sessionId)
        }
    }
    
    fun deleteAllSessions() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            sessionRepository.deleteAllSessions()
            _uiState.update { it.copy(isLoading = false) }
        }
    }
    
    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}

class SessionViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: java.lang.Class<T>): T {
        return SessionViewModel(
            SessionRepository(),
            AttendanceRepository(),
            SettingsDataStore(context)
        ) as T
    }
}
