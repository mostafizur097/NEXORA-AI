package com.example.nexora.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.nexora.core.NexoraLanguage
import com.example.nexora.core.SystemUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class VoiceUiState(
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val rmsLevel: Float = 0f,
    val partialTranscript: String = "",
    val lastError: String? = null,
    val ttsReady: Boolean = false,
    val sttAvailable: Boolean = true
)

class VoiceAssistantManager(
    private val context: Context,
    private val onFinalTranscript: (String) -> Unit
) {
    private val tag = "NexoraVoice"
    private val _state = MutableStateFlow(VoiceUiState(sttAvailable = true))
    val state: StateFlow<VoiceUiState> = _state.asStateFlow()

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsInitStarted = false
    private var currentRate = 1.0f
    private var currentPitch = 1.0f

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
                    } catch (t: Throwable) {
                        Log.w(tag, "Failed setting TTS utterance listener", t)
                    }
                }
            }
        } catch (t: Throwable) {
            Log.e(tag, "TTS init failed", t)
            _state.value = _state.value.copy(ttsReady = false)
        }
    }

    fun updateSpeechParams(rate: Float, pitch: Float) {
        currentRate = rate.coerceIn(0.6f, 1.8f)
        currentPitch = pitch.coerceIn(0.6f, 1.6f)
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
            val locale = if (useBengali) Locale.forLanguageTag("bn-BD") else Locale.US
            val availability = engine.isLanguageAvailable(locale)
            engine.language = if (availability >= TextToSpeech.LANG_AVAILABLE) locale else Locale.US
            engine.setSpeechRate(currentRate)
            engine.setPitch(currentPitch)
            val cleanText = text.replace(Regex("[*#`_]"), "").take(1200)
            engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, "nexora_${System.currentTimeMillis()}")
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
