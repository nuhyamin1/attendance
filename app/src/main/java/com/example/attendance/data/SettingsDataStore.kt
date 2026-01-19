package com.example.attendance.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsDataStore(private val context: Context) {
    
    companion object {
        val LINK_DURATION_MINUTES = intPreferencesKey("link_duration_minutes")
        val GRACE_PERIOD_MINUTES = intPreferencesKey("grace_period_minutes")
        
        const val DEFAULT_LINK_DURATION = 15 // 15 minutes
        const val DEFAULT_GRACE_PERIOD = 5   // 5 minutes
    }
    
    val linkDurationMinutes: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[LINK_DURATION_MINUTES] ?: DEFAULT_LINK_DURATION
    }
    
    val gracePeriodMinutes: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[GRACE_PERIOD_MINUTES] ?: DEFAULT_GRACE_PERIOD
    }
    
    suspend fun setLinkDuration(minutes: Int) {
        context.dataStore.edit { preferences ->
            preferences[LINK_DURATION_MINUTES] = minutes
        }
    }
    
    suspend fun setGracePeriod(minutes: Int) {
        context.dataStore.edit { preferences ->
            preferences[GRACE_PERIOD_MINUTES] = minutes
        }
    }
}
