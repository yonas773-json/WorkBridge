package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.workBridgeDataStore by preferencesDataStore(name = "workbridge_prefs")

class UserPreferencesRepository(private val context: Context) {

    private val themeKey = stringPreferencesKey("theme_mode")
    private val languageKey = stringPreferencesKey("language_code")
    private val currencyKey = stringPreferencesKey("preferred_currency")

    val themeMode: Flow<ThemeMode> = context.workBridgeDataStore.data.map { prefs ->
        val raw = prefs[themeKey] ?: ThemeMode.SYSTEM.name
        ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.SYSTEM
    }

    val languageCode: Flow<String> = context.workBridgeDataStore.data.map { prefs ->
        prefs[languageKey] ?: "en"
    }

    val preferredCurrency: Flow<String> = context.workBridgeDataStore.data.map { prefs ->
        prefs[currencyKey] ?: "USD"
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.workBridgeDataStore.edit { it[themeKey] = mode.name }
    }

    suspend fun setLanguageCode(code: String) {
        context.workBridgeDataStore.edit { it[languageKey] = code }
    }

    suspend fun setPreferredCurrency(currency: String) {
        context.workBridgeDataStore.edit { it[currencyKey] = currency }
    }
}
