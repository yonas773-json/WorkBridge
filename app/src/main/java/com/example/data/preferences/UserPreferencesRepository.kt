package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.workBridgeDataStore by preferencesDataStore(name = "workbridge_prefs")

data class UserSettingsState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val languageCode: String = "en",
    val preferredCurrency: String = "USD",
    val jobAlertsEnabled: Boolean = true,
    val interviewAlertsEnabled: Boolean = true,
    val messageAlertsEnabled: Boolean = true,
    val publicTalentProfile: Boolean = true,
    val allowRecruiterMessages: Boolean = true,
    val aiSkillMatchingEnabled: Boolean = true,
    val lowBandwidthMode: Boolean = false,
    val acceptedLegalPolicy: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {

    private val themeKey = stringPreferencesKey("theme_mode")
    private val languageKey = stringPreferencesKey("language_code")
    private val currencyKey = stringPreferencesKey("preferred_currency")
    private val jobAlertsKey = booleanPreferencesKey("job_alerts_enabled")
    private val interviewAlertsKey = booleanPreferencesKey("interview_alerts_enabled")
    private val messageAlertsKey = booleanPreferencesKey("message_alerts_enabled")
    private val publicTalentKey = booleanPreferencesKey("public_talent_profile")
    private val allowRecruitersKey = booleanPreferencesKey("allow_recruiter_messages")
    private val aiMatchingKey = booleanPreferencesKey("ai_skill_matching_enabled")
    private val lowBandwidthKey = booleanPreferencesKey("low_bandwidth_mode")
    private val acceptedLegalKey = booleanPreferencesKey("accepted_legal_policy")

    val settings: Flow<UserSettingsState> = context.workBridgeDataStore.data.map { prefs ->
        val rawTheme = prefs[themeKey] ?: ThemeMode.SYSTEM.name
        val theme = ThemeMode.entries.firstOrNull { it.name == rawTheme } ?: ThemeMode.SYSTEM
        UserSettingsState(
            themeMode = theme,
            languageCode = prefs[languageKey] ?: "en",
            preferredCurrency = prefs[currencyKey] ?: "USD",
            jobAlertsEnabled = prefs[jobAlertsKey] ?: true,
            interviewAlertsEnabled = prefs[interviewAlertsKey] ?: true,
            messageAlertsEnabled = prefs[messageAlertsKey] ?: true,
            publicTalentProfile = prefs[publicTalentKey] ?: true,
            allowRecruiterMessages = prefs[allowRecruitersKey] ?: true,
            aiSkillMatchingEnabled = prefs[aiMatchingKey] ?: true,
            lowBandwidthMode = prefs[lowBandwidthKey] ?: false,
            acceptedLegalPolicy = prefs[acceptedLegalKey] ?: false
        )
    }

    val themeMode: Flow<ThemeMode> = settings.map { it.themeMode }
    val languageCode: Flow<String> = settings.map { it.languageCode }
    val preferredCurrency: Flow<String> = settings.map { it.preferredCurrency }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.workBridgeDataStore.edit { it[themeKey] = mode.name }
    }

    suspend fun setLanguageCode(code: String) {
        context.workBridgeDataStore.edit { it[languageKey] = code }
    }

    suspend fun setPreferredCurrency(currency: String) {
        context.workBridgeDataStore.edit { it[currencyKey] = currency }
    }

    suspend fun setJobAlertsEnabled(enabled: Boolean) {
        context.workBridgeDataStore.edit { it[jobAlertsKey] = enabled }
    }

    suspend fun setInterviewAlertsEnabled(enabled: Boolean) {
        context.workBridgeDataStore.edit { it[interviewAlertsKey] = enabled }
    }

    suspend fun setMessageAlertsEnabled(enabled: Boolean) {
        context.workBridgeDataStore.edit { it[messageAlertsKey] = enabled }
    }

    suspend fun setPublicTalentProfile(enabled: Boolean) {
        context.workBridgeDataStore.edit { it[publicTalentKey] = enabled }
    }

    suspend fun setAllowRecruiterMessages(enabled: Boolean) {
        context.workBridgeDataStore.edit { it[allowRecruitersKey] = enabled }
    }

    suspend fun setAiSkillMatchingEnabled(enabled: Boolean) {
        context.workBridgeDataStore.edit { it[aiMatchingKey] = enabled }
    }

    suspend fun setLowBandwidthMode(enabled: Boolean) {
        context.workBridgeDataStore.edit { it[lowBandwidthKey] = enabled }
    }

    suspend fun setAcceptedLegalPolicy(accepted: Boolean) {
        context.workBridgeDataStore.edit { it[acceptedLegalKey] = accepted }
    }
}
