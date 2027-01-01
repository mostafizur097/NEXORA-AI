package com.example.nexora.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.example.nexora.core.NexoraLanguage
import com.example.nexora.core.SystemUtils
import com.example.nexora.core.VoicePersona
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class VoiceOption(
    val name: String,
    val label: String,
    val localeTag: String,
    val isFemaleLikely: Boolean,
    val isHighQuality: Boolean
)

data class VoiceUiState(
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val rmsLevel: Float = 0f,
    val partialTranscript: String = "",
    val lastError: String? = null,
    val ttsReady: Boolean = false,
    val sttAvailable: Boolean = true,
    val activeVoiceLabel: String = "Bhabona Sweet Female",
    val availableVoices: List<VoiceOption> = emptyList()
)

class VoiceAssistantManager(
    private val context: Context,
    private val onFinalTranscript: (String) -> Unit
) {
    private val tag = "BhabonaVoice"
    private val _state = MutableStateFlow(VoiceUiState(sttAvailable = true))
    val state: StateFlow<VoiceUiState> = _state.asStateFlow()

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsInitStarted = false
    private var currentRate = VoicePersona.SWEET_FEMALE.rate
    private var currentPitch = VoicePersona.SWEET_FEMALE.pitch
    private var preferredVoiceName: String = ""

    fun warmUp() {
        val available = try {
            SpeechRecognizer.isRecognitionAvailable(context)
        } catch (t: Throwable) {
            Log.w(tag, "SpeechRecognizer availability check failed", t)
            false
        }
        _state.value = _state.value.copy(sttAvailable = available)
        if (!ttsInitStarted) {
            ttsInitStarted = true
            initTts()
        }
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                val ready = status == TextToSpeech.SUCCESS
                _state.value = _state.value.copy(ttsReady = ready)
                if (ready) {
                    try {
                        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {
                                _state.value = _state.value.copy(isSpeaking = true)
                            }

                            override fun onDone(utteranceId: String?) {
                                _state.value = _state.value.copy(isSpeaking = false)
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                _state.value = _state.value.copy(isSpeaking = false)
                            }
                        })
                        refreshAvailableVoices()
                        applyBestFemaleVoice(tts, Locale.forLanguageTag("bn-BD"))
                    } catch (t: Throwable) {
                        Log.w(tag, "Failed setting TTS listener or voice", t)
                    }
                }
            }
        } catch (t: Throwable) {
            Log.e(tag, "TTS init failed", t)
            _state.value = _state.value.copy(ttsReady = false)
        }
    }

    private fun refreshAvailableVoices() {
        val engine = tts ?: return
        try {
            val all = engine.voices.orEmpty()
            val filtered = all
                .filter { v ->
                    val lang = v.locale?.language?.lowercase().orEmpty()
                    lang == "bn" || lang == "en"
                }
                .sortedWith(
                    compareByDescending<Voice> { it.locale?.language == "bn" }
                        .thenByDescending { isFemaleLikely(it) }
                        .thenByDescending { it.quality }
                        .thenBy { it.isNetworkConnectionRequired }
                )
                .take(16)
                .mapIndexed { idx, v ->
                    val isBn = v.locale?.language == "bn"
                    val fem = isFemaleLikely(v)
                    val hq = v.quality >= Voice.QUALITY_HIGH
                    val country = v.locale?.country?.uppercase().orEmpty()
                    val langPart = if (isBn) "বাংলা${if (country.isNotBlank()) " ($country)" else ""}" else "EN${if (country.isNotBlank()) " ($country)" else ""}"
                    val genderPart = if (fem) "নারী" else "Voice"
                    val qualityPart = if (hq) " • HD" else ""
                    VoiceOption(
                        name = v.name,
                        label = "$langPart $genderPart ${idx + 1}$qualityPart",
                        localeTag = v.locale?.toLanguageTag().orEmpty(),
                        isFemaleLikely = fem,
                        isHighQuality = hq
                    )
                }
            _state.value = _state.value.copy(availableVoices = filtered)
        } catch (t: Throwable) {
            Log.w(tag, "Could not enumerate TTS voices", t)
        }
    }

    /**
     * Heuristic scoring to pick the sweetest, highest-quality female voice
     * installed on Android TTS engines (Google TTS, Samsung TTS, Xiaomi/MIUI).
     */
    private fun isFemaleLikely(voice: Voice): Boolean {
        val n = voice.name.lowercase(Locale.ROOT)
        val features = voice.features.orEmpty().joinToString(" ").lowercase(Locale.ROOT)
        val combined = "$n $features"
        if (Regex("\\b(male|man|boy|bnm|bnc|enc|end|iom|tpd)\\b").containsMatchIn(combined)) {
            return false
        }
        val femaleHints = listOf(
            "female", "woman", "girl", "sfg", "tpc", "iob", "ena", "ene",
            "bnf", "bna", "ban", "fis", "f00", "f01", "f02", "#female", "feminine",
            "bhabona", "aria", "neha", "tanisha", "priya", "puja"
        )
        return femaleHints.any { it in combined }
    }

    private fun scoreVoice(voice: Voice, targetLocale: Locale): Int {
        var score = 0
        val vLang = voice.locale?.language?.lowercase().orEmpty()
        val vCountry = voice.locale?.country?.uppercase().orEmpty()
        val targetLang = targetLocale.language.lowercase()
        val targetCountry = targetLocale.country.uppercase()

        if (vLang == targetLang) score += 100
        if (vLang == targetLang && vCountry == targetCountry) score += 30
        if (targetLang == "bn" && vLang == "bn" && (vCountry == "BD" || vCountry == "IN")) score += 20
        if (targetLang == "en" && vLang == "en" && vCountry == "IN") score += 12

        if (isFemaleLikely(voice)) score += 60
        when {
            voice.quality >= Voice.QUALITY_VERY_HIGH -> score += 28
            voice.quality >= Voice.QUALITY_HIGH -> score += 20
            voice.quality >= Voice.QUALITY_NORMAL -> score += 10
        }
        // Prefer low-latency local voices so replies feel immediate and reliable
        if (!voice.isNetworkConnectionRequired) score += 10
        // Slight penalty for obviously male codes
        val n = voice.name.lowercase(Locale.ROOT)
        if ("male" in n && "female" !in n) score -= 80
        return score
    }

    private fun applyBestFemaleVoice(engine: TextToSpeech?, targetLocale: Locale) {
        if (engine == null) return
        try {
            val allVoices = engine.voices.orEmpty()
            val explicit = if (preferredVoiceName.isNotBlank()) {
                allVoices.firstOrNull {
                    it.name == preferredVoiceName &&
                        it.locale?.language.equals(targetLocale.language, ignoreCase = true)
                } ?: allVoices.firstOrNull { it.name == preferredVoiceName }
            } else null

            val chosen = explicit ?: allVoices
                .filter { it.locale?.language.equals(targetLocale.language, ignoreCase = true) }
                .maxByOrNull { scoreVoice(it, targetLocale) }
                ?: allVoices
                    .filter { it.locale?.language == "en" }
                    .maxByOrNull { scoreVoice(it, Locale.forLanguageTag("en-IN")) }

            if (chosen != null) {
                engine.voice = chosen
                val isBn = chosen.locale?.language == "bn"
                val friendly = when {
                    isBn && isFemaleLikely(chosen) -> "ভাবনা • মিষ্টি বাংলা নারী কণ্ঠ"
                    isBn -> "ভাবনা • বাংলা কণ্ঠ"
                    isFemaleLikely(chosen) -> "Bhabona • Sweet Female Voice"
                    else -> "Bhabona • ${chosen.locale?.displayLanguage ?: "Voice"}"
                }
                _state.value = _state.value.copy(activeVoiceLabel = friendly)
                Log.d(tag, "Selected TTS voice: ${chosen.name} (${chosen.locale}, female=${isFemaleLikely(chosen)})")
            } else {
                val availability = engine.isLanguageAvailable(targetLocale)
                engine.language = if (availability >= TextToSpeech.LANG_AVAILABLE) targetLocale else Locale.US
                _state.value = _state.value.copy(
                    activeVoiceLabel = if (targetLocale.language == "bn") "ভাবনা • বাংলা কণ্ঠ" else "Bhabona • Sweet Voice"
                )
            }
        } catch (t: Throwable) {
            Log.w(tag, "Failed selecting female voice", t)
        }
    }

    fun updateSpeechParams(rate: Float, pitch: Float, preferredVoice: String = preferredVoiceName) {
        currentRate = rate.coerceIn(0.6f, 1.8f)
        currentPitch = pitch.coerceIn(0.6f, 1.6f)
        preferredVoiceName = preferredVoice
        try {
            tts?.setSpeechRate(currentRate)
            tts?.setPitch(currentPitch)
        } catch (t: Throwable) {
            Log.w(tag, "Failed updating TTS params", t)
        }
    }

    fun startListening(language: NexoraLanguage) {
        val available = try {
            SpeechRecognizer.isRecognitionAvailable(context)
        } catch (_: Throwable) {
            false
        }
        if (!available) {
            _state.value = _state.value.copy(
                sttAvailable = false,
                lastError = "Speech recognition service is not available on this device."
            )
            return
        }
        stopSpeaking()
        destroyRecognizer()

        val recognizer = try {
            SpeechRecognizer.createSpeechRecognizer(context)
        } catch (t: Throwable) {
            Log.e(tag, "Failed creating SpeechRecognizer", t)
            _state.value = _state.value.copy(
                isListening = false,
                lastError = "Voice service unavailable: ${t.localizedMessage ?: "error"}"
            )
            return
        }
        speechRecognizer = recognizer
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _state.value = _state.value.copy(
                    isListening = true,
                    partialTranscript = "",
                    lastError = null
                )
            }

            override fun onBeginningOfSpeech() {}

            override fun onRmsChanged(rmsdB: Float) {
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                _state.value = _state.value.copy(rmsLevel = normalized)
            }

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                _state.value = _state.value.copy(isListening = false, rmsLevel = 0f)
            }

            override fun onError(error: Int) {
                val message = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network error during voice recognition."
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech recognized. Please try again."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected."
                    else -> "Voice recognition unavailable (code $error)."
                }
                _state.value = _state.value.copy(
                    isListening = false,
                    rmsLevel = 0f,
                    lastError = message
                )
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val finalText = matches?.firstOrNull().orEmpty().trim()
                _state.value = _state.value.copy(
                    isListening = false,
                    rmsLevel = 0f,
                    partialTranscript = finalText,
                    lastError = null
                )
                if (finalText.isNotBlank()) {
                    onFinalTranscript(finalText)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                if (partial.isNotBlank()) {
                    _state.value = _state.value.copy(partialTranscript = partial)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val localeTag = when (language) {
            NexoraLanguage.BENGALI -> "bn-BD"
            NexoraLanguage.ENGLISH -> "en-US"
            NexoraLanguage.AUTO -> Locale.getDefault().toLanguageTag()
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try {
            recognizer.startListening(intent)
        } catch (e: Exception) {
            Log.e(tag, "startListening failed", e)
            _state.value = _state.value.copy(isListening = false, lastError = e.localizedMessage)
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
        } catch (_: Exception) {
        }
        _state.value = _state.value.copy(isListening = false, rmsLevel = 0f)
    }

    fun speak(text: String, preferredLanguage: NexoraLanguage = NexoraLanguage.AUTO) {
        if (!ttsInitStarted) warmUp()
        val engine = tts ?: return
        if (!_state.value.ttsReady || text.isBlank()) return
        try {
            val useBengali = when (preferredLanguage) {
                NexoraLanguage.BENGALI -> true
                NexoraLanguage.ENGLISH -> false
                NexoraLanguage.AUTO -> SystemUtils.containsBengali(text)
            }
            val locale = if (useBengali) Locale.forLanguageTag("bn-BD") else Locale.forLanguageTag("en-IN")
            applyBestFemaleVoice(engine, locale)
            engine.setSpeechRate(currentRate)
            engine.setPitch(currentPitch)
            val cleanText = text
                .replace(Regex("[*#`_]"), "")
                .replace(Regex("https?://\\S+"), "")
                .trim()
                .take(1200)
            if (cleanText.isNotEmpty()) {
                engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, "bhabona_${System.currentTimeMillis()}")
            }
        } catch (t: Throwable) {
            Log.w(tag, "TTS speak failed", t)
            _state.value = _state.value.copy(isSpeaking = false)
        }
    }

    fun stopSpeaking() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        _state.value = _state.value.copy(isSpeaking = false)
    }

    private fun destroyRecognizer() {
        try {
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
    }

    fun release() {
        stopListening()
        stopSpeaking()
        destroyRecognizer()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
    }
}
