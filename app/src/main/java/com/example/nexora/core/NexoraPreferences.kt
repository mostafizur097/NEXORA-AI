package com.example.nexora.core

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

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

enum class VoicePersona(
    val id: String,
    val label: String,
    val bnLabel: String,
    val pitch: Float,
    val rate: Float
) {
    SWEET_FEMALE("sweet_female", "Sweet Girl", "মিষ্টি কণ্ঠ", 1.14f, 0.94f),
    SOFT_CALM("soft_calm", "Soft & Calm", "নরম ও শান্ত", 1.07f, 0.88f),
    CHEERFUL("cheerful", "Cheerful", "প্রাণবন্ত", 1.20f, 1.02f),
    NATURAL("natural", "Natural", "স্বাভাবিক", 1.00f, 1.00f),
    CALM_MALE("calm_male", "Calm Male", "শান্ত পুরুষ", 0.84f, 0.95f)
}

data class UserSettings(
    val onboardingDone: Boolean = false,
    val darkTheme: Boolean = true,
    val language: NexoraLanguage = NexoraLanguage.AUTO,
    val modelChoice: AiModelChoice = AiModelChoice.HYDROGEN,
    val voicePersona: VoicePersona = VoicePersona.SWEET_FEMALE,
    val preferredVoiceName: String = "",
    val speechRate: Float = VoicePersona.SWEET_FEMALE.rate,
    val speechPitch: Float = VoicePersona.SWEET_FEMALE.pitch,
    val autoSpeakReplies: Boolean = true,
    val emergencyStopActive: Boolean = false,
    val allowAppLaunch: Boolean = true,
    val allowSettingsOpen: Boolean = true,
    val allowBrowserActions: Boolean = true,
    val allowTermuxLaunch: Boolean = true,
    val allowAccessibilityContext: Boolean = false,
    val memoryEnabled: Boolean = true,
    val userName: String = ""
)

class NexoraPreferences(private val context: Context) {
    private val tag = "NexoraPrefs"
    private val prefsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val LANGUAGE = stringPreferencesKey("language")
        val MODEL_CHOICE = stringPreferencesKey("model_choice")
        val VOICE_PERSONA = stringPreferencesKey("voice_persona")
        val PREFERRED_VOICE = stringPreferencesKey("preferred_voice")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val SPEECH_PITCH = floatPreferencesKey("speech_pitch")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val EMERGENCY_STOP = booleanPreferencesKey("emergency_stop")
        val ALLOW_APP_LAUNCH = booleanPreferencesKey("allow_app_launch")
        val ALLOW_SETTINGS = booleanPreferencesKey("allow_settings")
        val ALLOW_BROWSER = booleanPreferencesKey("allow_browser")
        val ALLOW_TERMUX = booleanPreferencesKey("allow_termux")
        val ALLOW_ACCESSIBILITY = booleanPreferencesKey("allow_accessibility")
        val MEMORY_ENABLED = booleanPreferencesKey("memory_enabled")
        val USER_NAME = stringPreferencesKey("user_name")
    }

    private val sp: SharedPreferences? = try {
        context.applicationContext.getSharedPreferences("nexora_prefs_mirror", Context.MODE_PRIVATE)
    } catch (_: Throwable) {
        null
    }

    private val _state = MutableStateFlow(readFromSharedPrefs())
    val settingsFlow: Flow<UserSettings> = _state.asStateFlow()

    init {
        // Hydrate from DataStore asynchronously off the main thread; fall back safely if DataStore fails.
        prefsScope.launch {
            try {
                val prefs = context.applicationContext.nexoraDataStore.data.first()
                val loaded = prefs.toUserSettings(_state.value)
                _state.value = loaded
                writeToSharedPrefs(loaded)
            } catch (t: Throwable) {
                Log.w(tag, "DataStore unavailable, continuing with SharedPreferences mirror", t)
            }
        }
    }

    private fun Preferences.toUserSettings(fallback: UserSettings): UserSettings {
        val langCode = this[Keys.LANGUAGE] ?: fallback.language.code
        val modelId = this[Keys.MODEL_CHOICE] ?: fallback.modelChoice.id
        val personaId = this[Keys.VOICE_PERSONA] ?: fallback.voicePersona.id
        return UserSettings(
            onboardingDone = this[Keys.ONBOARDING_DONE] ?: fallback.onboardingDone,
            darkTheme = this[Keys.DARK_THEME] ?: fallback.darkTheme,
            language = NexoraLanguage.entries.firstOrNull { it.code == langCode } ?: fallback.language,
            modelChoice = AiModelChoice.entries.firstOrNull { it.id == modelId } ?: fallback.modelChoice,
            voicePersona = VoicePersona.entries.firstOrNull { it.id == personaId } ?: fallback.voicePersona,
            preferredVoiceName = this[Keys.PREFERRED_VOICE] ?: fallback.preferredVoiceName,
            speechRate = this[Keys.SPEECH_RATE] ?: fallback.speechRate,
            speechPitch = this[Keys.SPEECH_PITCH] ?: fallback.speechPitch,
            autoSpeakReplies = this[Keys.AUTO_SPEAK] ?: fallback.autoSpeakReplies,
            emergencyStopActive = this[Keys.EMERGENCY_STOP] ?: fallback.emergencyStopActive,
            allowAppLaunch = this[Keys.ALLOW_APP_LAUNCH] ?: fallback.allowAppLaunch,
            allowSettingsOpen = this[Keys.ALLOW_SETTINGS] ?: fallback.allowSettingsOpen,
            allowBrowserActions = this[Keys.ALLOW_BROWSER] ?: fallback.allowBrowserActions,
            allowTermuxLaunch = this[Keys.ALLOW_TERMUX] ?: fallback.allowTermuxLaunch,
            allowAccessibilityContext = this[Keys.ALLOW_ACCESSIBILITY] ?: fallback.allowAccessibilityContext,
            memoryEnabled = this[Keys.MEMORY_ENABLED] ?: fallback.memoryEnabled,
            userName = this[Keys.USER_NAME] ?: fallback.userName
        )
    }

    private fun readFromSharedPrefs(): UserSettings {
        val p = sp ?: return UserSettings()
        return try {
            val langCode = p.getString("language", NexoraLanguage.AUTO.code) ?: NexoraLanguage.AUTO.code
            val modelId = p.getString("model_choice", AiModelChoice.HYDROGEN.id) ?: AiModelChoice.HYDROGEN.id
            val personaId = p.getString("voice_persona", VoicePersona.SWEET_FEMALE.id) ?: VoicePersona.SWEET_FEMALE.id
            val persona = VoicePersona.entries.firstOrNull { it.id == personaId } ?: VoicePersona.SWEET_FEMALE
            UserSettings(
                onboardingDone = p.getBoolean("onboarding_done", false),
                darkTheme = p.getBoolean("dark_theme", true),
                language = NexoraLanguage.entries.firstOrNull { it.code == langCode } ?: NexoraLanguage.AUTO,
                modelChoice = AiModelChoice.entries.firstOrNull { it.id == modelId } ?: AiModelChoice.HYDROGEN,
                voicePersona = persona,
                preferredVoiceName = p.getString("preferred_voice", "") ?: "",
                speechRate = p.getFloat("speech_rate", persona.rate),
                speechPitch = p.getFloat("speech_pitch", persona.pitch),
                autoSpeakReplies = p.getBoolean("auto_speak", true),
                emergencyStopActive = p.getBoolean("emergency_stop", false),
                allowAppLaunch = p.getBoolean("allow_app_launch", true),
                allowSettingsOpen = p.getBoolean("allow_settings", true),
                allowBrowserActions = p.getBoolean("allow_browser", true),
                allowTermuxLaunch = p.getBoolean("allow_termux", true),
                allowAccessibilityContext = p.getBoolean("allow_accessibility", false),
                memoryEnabled = p.getBoolean("memory_enabled", true),
                userName = p.getString("user_name", "") ?: ""
            )
        } catch (_: Throwable) {
            UserSettings()
        }
    }

    private fun writeToSharedPrefs(s: UserSettings) {
        try {
            sp?.edit()
                ?.putBoolean("onboarding_done", s.onboardingDone)
                ?.putBoolean("dark_theme", s.darkTheme)
                ?.putString("language", s.language.code)
                ?.putString("model_choice", s.modelChoice.id)
                ?.putString("voice_persona", s.voicePersona.id)
                ?.putString("preferred_voice", s.preferredVoiceName)
                ?.putFloat("speech_rate", s.speechRate)
                ?.putFloat("speech_pitch", s.speechPitch)
                ?.putBoolean("auto_speak", s.autoSpeakReplies)
                ?.putBoolean("emergency_stop", s.emergencyStopActive)
                ?.putBoolean("allow_app_launch", s.allowAppLaunch)
                ?.putBoolean("allow_settings", s.allowSettingsOpen)
                ?.putBoolean("allow_browser", s.allowBrowserActions)
                ?.putBoolean("allow_termux", s.allowTermuxLaunch)
                ?.putBoolean("allow_accessibility", s.allowAccessibilityContext)
                ?.putBoolean("memory_enabled", s.memoryEnabled)
                ?.putString("user_name", s.userName)
                ?.apply()
        } catch (_: Throwable) {
        }
    }

    private suspend fun update(transform: (UserSettings) -> UserSettings, dsBlock: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        val next = transform(_state.value)
        _state.value = next
        writeToSharedPrefs(next)
        try {
            context.applicationContext.nexoraDataStore.edit(dsBlock)
        } catch (t: Throwable) {
            Log.w(tag, "DataStore write skipped; saved in SharedPreferences mirror", t)
        }
    }

    suspend fun completeOnboarding(language: NexoraLanguage, userName: String) {
        val cleanName = userName.trim()
        update(
            transform = { it.copy(onboardingDone = true, language = language, userName = cleanName) },
            dsBlock = {
                it[Keys.ONBOARDING_DONE] = true
                it[Keys.LANGUAGE] = language.code
                it[Keys.USER_NAME] = cleanName
            }
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        update({ it.copy(darkTheme = enabled) }) { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setLanguage(language: NexoraLanguage) {
        update({ it.copy(language = language) }) { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setModelChoice(choice: AiModelChoice) {
        update({ it.copy(modelChoice = choice) }) { it[Keys.MODEL_CHOICE] = choice.id }
    }

    suspend fun setVoicePersona(persona: VoicePersona) {
        update(
            transform = { it.copy(voicePersona = persona, speechRate = persona.rate, speechPitch = persona.pitch) },
            dsBlock = {
                it[Keys.VOICE_PERSONA] = persona.id
                it[Keys.SPEECH_RATE] = persona.rate
                it[Keys.SPEECH_PITCH] = persona.pitch
            }
        )
    }

    suspend fun setPreferredVoiceName(voiceName: String) {
        update({ it.copy(preferredVoiceName = voiceName) }) { it[Keys.PREFERRED_VOICE] = voiceName }
    }

    suspend fun setSpeechRate(rate: Float) {
        val safe = rate.coerceIn(0.6f, 1.8f)
        update({ it.copy(speechRate = safe) }) { it[Keys.SPEECH_RATE] = safe }
    }

    suspend fun setSpeechPitch(pitch: Float) {
        val safe = pitch.coerceIn(0.6f, 1.6f)
        update({ it.copy(speechPitch = safe) }) { it[Keys.SPEECH_PITCH] = safe }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        update({ it.copy(autoSpeakReplies = enabled) }) { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setEmergencyStop(active: Boolean) {
        update({ it.copy(emergencyStopActive = active) }) { it[Keys.EMERGENCY_STOP] = active }
    }

    suspend fun setAllowAppLaunch(enabled: Boolean) {
        update({ it.copy(allowAppLaunch = enabled) }) { it[Keys.ALLOW_APP_LAUNCH] = enabled }
    }

    suspend fun setAllowSettings(enabled: Boolean) {
        update({ it.copy(allowSettingsOpen = enabled) }) { it[Keys.ALLOW_SETTINGS] = enabled }
    }

    suspend fun setAllowBrowser(enabled: Boolean) {
        update({ it.copy(allowBrowserActions = enabled) }) { it[Keys.ALLOW_BROWSER] = enabled }
    }

    suspend fun setAllowTermux(enabled: Boolean) {
        update({ it.copy(allowTermuxLaunch = enabled) }) { it[Keys.ALLOW_TERMUX] = enabled }
    }

    suspend fun setAllowAccessibility(enabled: Boolean) {
        update({ it.copy(allowAccessibilityContext = enabled) }) { it[Keys.ALLOW_ACCESSIBILITY] = enabled }
    }

    suspend fun setMemoryEnabled(enabled: Boolean) {
        update({ it.copy(memoryEnabled = enabled) }) { it[Keys.MEMORY_ENABLED] = enabled }
    }

    suspend fun setUserName(name: String) {
        val clean = name.trim()
        update({ it.copy(userName = clean) }) { it[Keys.USER_NAME] = clean }
    }
}
