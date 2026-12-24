package com.example.audio

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.model.TargetLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

class SpeechHelper(context: Context) {
    private var tts: TextToSpeech? = null
    @Volatile
    private var isInitialized = false
    private val callbacks = ConcurrentHashMap<String, () -> Unit>()
    private val utteranceCounter = AtomicLong(0L)

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isOfflineMode = MutableStateFlow(true)
    val isOfflineMode: StateFlow<Boolean> = _isOfflineMode.asStateFlow()

    private val _isSlowSpeechMode = MutableStateFlow(false)
    val isSlowSpeechMode: StateFlow<Boolean> = _isSlowSpeechMode.asStateFlow()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                isInitialized = true
                tts?.language = Locale.US
                tts?.setPitch(1.65f)
                tts?.setSpeechRate(0.92f)
                applyOfflineVoiceOptimization()
            }
        }

        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _isSpeaking.value = true
            }

            override fun onDone(utteranceId: String?) {
                _isSpeaking.value = false
                utteranceId?.let { id ->
                    callbacks.remove(id)?.invoke()
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _isSpeaking.value = false
                utteranceId?.let { id ->
                    callbacks.remove(id)
                }
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                _isSpeaking.value = false
                utteranceId?.let { id ->
                    callbacks.remove(id)
                }
            }

            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                _isSpeaking.value = false
                utteranceId?.let { id ->
                    callbacks.remove(id)
                }
            }
        })
    }

    fun setOfflineMode(enabled: Boolean) {
        _isOfflineMode.value = enabled
        if (enabled) {
            applyOfflineVoiceOptimization()
        }
    }

    fun setSlowSpeechMode(enabled: Boolean) {
        _isSlowSpeechMode.value = enabled
    }

    private fun applyOfflineVoiceOptimization() {
        if (!isInitialized) return
        try {
            val offlineEnglishVoices = tts?.voices?.filter {
                !it.isNetworkConnectionRequired &&
                    it.locale.language.equals(Locale.US.language, ignoreCase = true)
            }.orEmpty()
            val preferred = offlineEnglishVoices.firstOrNull {
                it.locale.country.equals(Locale.US.country, ignoreCase = true)
            } ?: offlineEnglishVoices.firstOrNull()
            if (preferred != null) {
                tts?.voice = preferred
            }
        } catch (_: Exception) {
            // Fallback gracefully on standard engine default
        }
    }

    /**
     * Speaks in Lumi's high-pitched, cheerful companion voice to guide lessons.
     */
    fun speakLumi(text: String, onDone: (() -> Unit)? = null) {
        speakInstruction(text, flush = true, onDone = onDone)
    }

    /**
     * Dynamic queue-flushing TTS speech synthesizer for Lumi's high-pitched instructions.
     */
    fun speakInstruction(instructionText: String, flush: Boolean = true, onDone: (() -> Unit)? = null) {
        if (!isInitialized) return
        if (flush) {
            callbacks.clear()
        }
        tts?.setPitch(1.65f)
        tts?.setSpeechRate(if (_isSlowSpeechMode.value) 0.72f else 0.92f)
        tts?.language = Locale.US
        val queueMode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        val utteranceId = "lumi_instruction_${utteranceCounter.incrementAndGet()}"
        if (onDone != null) {
            callbacks[utteranceId] = onDone
        }
        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
        }
        val result = tts?.speak(instructionText, queueMode, params, utteranceId)
        if (result != TextToSpeech.SUCCESS) {
            callbacks.remove(utteranceId)
        }
    }

    /**
     * Speaks a target vocabulary word in its native language with crystal-clear phonetic pronunciation.
     */
    fun speakWord(
        word: String,
        targetLanguage: TargetLanguage,
        slowOverride: Boolean? = null,
        onSpeechDone: (() -> Unit)? = null
    ) {
        if (!isInitialized) return
        callbacks.clear()

        val locale = when (targetLanguage) {
            TargetLanguage.SPANISH -> Locale.forLanguageTag("es-ES")
            TargetLanguage.FRENCH -> Locale.forLanguageTag("fr-FR")
            TargetLanguage.GERMAN -> Locale.forLanguageTag("de-DE")
            TargetLanguage.ITALIAN -> Locale.forLanguageTag("it-IT")
            TargetLanguage.JAPANESE -> Locale.forLanguageTag("ja-JP")
            TargetLanguage.KOREAN -> Locale.forLanguageTag("ko-KR")
            TargetLanguage.MANDARIN -> Locale.forLanguageTag("zh-CN")
            TargetLanguage.ENGLISH -> Locale.forLanguageTag("en-US")
            TargetLanguage.VIETNAMESE -> Locale.forLanguageTag("vi-VN")
        }

        try {
            if (_isOfflineMode.value) {
                val localVoice = tts?.voices?.firstOrNull { voice ->
                    !voice.isNetworkConnectionRequired &&
                            (voice.locale.language.equals(locale.language, ignoreCase = true))
                }
                if (localVoice != null) {
                    tts?.voice = localVoice
                } else {
                    tts?.language = locale
                }
            } else {
                tts?.language = locale
            }
        } catch (_: Exception) {
            tts?.language = locale
        }

        val useSlowRate = slowOverride ?: _isSlowSpeechMode.value
        tts?.setPitch(1.35f)
        tts?.setSpeechRate(if (useSlowRate) 0.58f else 0.85f)

        val utteranceId = "word_${utteranceCounter.incrementAndGet()}"
        if (onSpeechDone != null) {
            callbacks[utteranceId] = onSpeechDone
        }
        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
        }
        val result = tts?.speak(word, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        if (result != TextToSpeech.SUCCESS) {
            callbacks.remove(utteranceId)
        }
    }

    /**
     * Speaks a short English instruction followed immediately by the target word in its authentic native accent.
     */
    fun speakPromptThenWord(
        englishIntro: String,
        word: String,
        targetLanguage: TargetLanguage,
        slowOverride: Boolean? = null
    ) {
        if (!isInitialized) return
        if (englishIntro.isBlank()) {
            speakWord(word, targetLanguage, slowOverride = slowOverride)
            return
        }
        speakInstruction(englishIntro, flush = true) {
            speakWord(word, targetLanguage, slowOverride = slowOverride)
        }
    }

    fun stop() {
        callbacks.clear()
        tts?.stop()
        _isSpeaking.value = false
    }

    fun shutdown() {
        callbacks.clear()
        isInitialized = false
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
