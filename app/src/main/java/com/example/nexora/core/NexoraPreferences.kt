package com.example.nexora.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.nexoraDataStore: DataStore<Preferences> by preferencesDataStore(name = "nexora_prefs")

enum class NexoraLanguage(val code: String, val label: String, val bcp47: String) {
    AUTO("auto", "Auto (BN/EN)", "bn-BD"),
    BENGALI("bn", "বাংলা (Bengali)", "bn-BD"),
    ENGLISH("en", "English", "en-US")
}

enum class AiModelChoice(val id: String, val displayName: String, val description: String) {
    HYDROGEN("gemini-4-hydrogen", "Gemini 4 Hydrogen", "Flagship bilingual reasoning + planning"),
    FLASH_LITE("gemini-3.5-flash-lite", "Gemini 3.5 Flash-Lite", "Ultra-fast lightweight responses")
}

data class UserSettings(
    val onboardingDone: Boolean = false,
    val darkTheme: Boolean = true,
    val language: NexoraLanguage = NexoraLanguage.AUTO,
    val modelChoice: AiModelChoice = AiModelChoice.HYDROGEN,
    val speechRate: Float = 1.0f,
    val speechPitch: Float = 1.0f,
    val autoSpeakReplies: Boolean = false,
    val emergencyStopActive: Boolean = false,
    val allowAppLaunch: Boolean = true,
    val allowSettingsOpen: Boolean = true,
    val allowBrowserActions: Boolean = true,
    val allowTermuxLaunch: Boolean = true,
    val allowAccessibilityContext: Boolean = false,
    val userName: String = ""
)

class NexoraPreferences(private val context: Context) {

    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val LANGUAGE = stringPreferencesKey("language")
        val MODEL_CHOICE = stringPreferencesKey("model_choice")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val SPEECH_PITCH = floatPreferencesKey("speech_pitch")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val EMERGENCY_STOP = booleanPreferencesKey("emergency_stop")
        val ALLOW_APP_LAUNCH = booleanPreferencesKey("allow_app_launch")
        val ALLOW_SETTINGS = booleanPreferencesKey("allow_settings")
        val ALLOW_BROWSER = booleanPreferencesKey("allow_browser")
        val ALLOW_TERMUX = booleanPreferencesKey("allow_termux")
        val ALLOW_ACCESSIBILITY = booleanPreferencesKey("allow_accessibility")
        val USER_NAME = stringPreferencesKey("user_name")
    }

    val settingsFlow: Flow<UserSettings> = context.nexoraDataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences())
            else throw e
        }
        .map { prefs ->
        val langCode = prefs[Keys.LANGUAGE] ?: NexoraLanguage.AUTO.code
        val modelId = prefs[Keys.MODEL_CHOICE] ?: AiModelChoice.HYDROGEN.id
        UserSettings(
            onboardingDone = prefs[Keys.ONBOARDING_DONE] ?: false,
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            language = NexoraLanguage.entries.firstOrNull { it.code == langCode } ?: NexoraLanguage.AUTO,
            modelChoice = AiModelChoice.entries.firstOrNull { it.id == modelId } ?: AiModelChoice.HYDROGEN,
            speechRate = prefs[Keys.SPEECH_RATE] ?: 1.0f,
            speechPitch = prefs[Keys.SPEECH_PITCH] ?: 1.0f,
            autoSpeakReplies = prefs[Keys.AUTO_SPEAK] ?: false,
            emergencyStopActive = prefs[Keys.EMERGENCY_STOP] ?: false,
            allowAppLaunch = prefs[Keys.ALLOW_APP_LAUNCH] ?: true,
            allowSettingsOpen = prefs[Keys.ALLOW_SETTINGS] ?: true,
            allowBrowserActions = prefs[Keys.ALLOW_BROWSER] ?: true,
            allowTermuxLaunch = prefs[Keys.ALLOW_TERMUX] ?: true,
            allowAccessibilityContext = prefs[Keys.ALLOW_ACCESSIBILITY] ?: false,
            userName = prefs[Keys.USER_NAME] ?: ""
        )
    }

    suspend fun completeOnboarding(language: NexoraLanguage, userName: String) {
        context.nexoraDataStore.edit {
            it[Keys.ONBOARDING_DONE] = true
            it[Keys.LANGUAGE] = language.code
            it[Keys.USER_NAME] = userName.trim()
        }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.nexoraDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setLanguage(language: NexoraLanguage) {
        context.nexoraDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setModelChoice(choice: AiModelChoice) {
        context.nexoraDataStore.edit { it[Keys.MODEL_CHOICE] = choice.id }
    }

    suspend fun setSpeechRate(rate: Float) {
        context.nexoraDataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.6f, 1.8f) }
    }

    suspend fun setSpeechPitch(pitch: Float) {
        context.nexoraDataStore.edit { it[Keys.SPEECH_PITCH] = pitch.coerceIn(0.6f, 1.6f) }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        context.nexoraDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setEmergencyStop(active: Boolean) {
        context.nexoraDataStore.edit { it[Keys.EMERGENCY_STOP] = active }
    }

    suspend fun setAllowAppLaunch(enabled: Boolean) {
        context.nexoraDataStore.edit { it[Keys.ALLOW_APP_LAUNCH] = enabled }
    }

    suspend fun setAllowSettings(enabled: Boolean) {
        context.nexoraDataStore.edit { it[Keys.ALLOW_SETTINGS] = enabled }
    }

    suspend fun setAllowBrowser(enabled: Boolean) {
        context.nexoraDataStore.edit { it[Keys.ALLOW_BROWSER] = enabled }
    }

    suspend fun setAllowTermux(enabled: Boolean) {
        context.nexoraDataStore.edit { it[Keys.ALLOW_TERMUX] = enabled }
    }

    suspend fun setAllowAccessibility(enabled: Boolean) {
        context.nexoraDataStore.edit { it[Keys.ALLOW_ACCESSIBILITY] = enabled }
    }

    suspend fun setUserName(name: String) {
        context.nexoraDataStore.edit { it[Keys.USER_NAME] = name.trim() }
    }
}
