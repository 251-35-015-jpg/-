package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "bondhumela_prefs")

class PreferencesManager(private val context: Context) {

    private val keyOnboardingDone = booleanPreferencesKey("onboarding_done")
    private val keyDarkMode = booleanPreferencesKey("dark_mode")

    val onboardingDone: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[keyOnboardingDone] ?: false
    }

    val darkModeEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[keyDarkMode] ?: false
    }

    suspend fun setOnboardingDone(done: Boolean) {
        context.dataStore.edit { it[keyOnboardingDone] = done }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { it[keyDarkMode] = enabled }
    }
}
