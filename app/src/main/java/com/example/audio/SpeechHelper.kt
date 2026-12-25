package com.example.audio

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.example.model.TargetLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

class SpeechHelper(context: Context) {
    private val appContext = context.applicationContext
    private val ttsExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "lumi-tts-worker").apply { isDaemon = true }
    }
    @Volatile
    private var tts: TextToSpeech? = null
    private val initRequested = AtomicBoolean(false)
    @Volatile
    private var isInitialized = false
    @Volatile
    private var isShutdown = false
    private val callbacks = ConcurrentHashMap<String, () -> Unit>()
    private val utteranceCounter = AtomicLong(0L)
    private val speechGeneration = AtomicLong(0L)

    // Accessed exclusively on ttsExecutor
    private var cachedVoices: List<Voice>? = null
    private var activeVoiceName: String? = null
    private var activeLocaleTag: String? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isOfflineMode = MutableStateFlow(true)
    val isOfflineMode: StateFlow<Boolean> = _isOfflineMode.asStateFlow()

    private val _isSlowSpeechMode = MutableStateFlow(false)
    val isSlowSpeechMode: StateFlow<Boolean> = _isSlowSpeechMode.asStateFlow()

    init {
        // Defer TextToSpeech service binding off cold-start first frame and run all TTS Binder IPC on ttsExecutor
        Handler(Looper.getMainLooper()).postDelayed({
            runOnTtsThread { ensureInitializedOnTtsThread() }
        }, 350L)
    }

    private fun runOnTtsThread(block: () -> Unit) {
        if (isShutdown || ttsExecutor.isShutdown) return
        try {
            ttsExecutor.execute {
                if (isShutdown) return@execute
                try {
                    block()
                } catch (_: Exception) {
                    // Guard against OEM TTS Binder failures so worker thread stays alive
                }
            }
        } catch (_: Exception) {
            // Executor already shut down
        }
    }

    private fun ensureInitializedOnTtsThread() {
        if (isShutdown || !initRequested.compareAndSet(false, true)) return
        val engine = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                runOnTtsThread {
                    if (isShutdown) return@runOnTtsThread
                    isInitialized = true
                    cachedVoices = try {
                        tts?.voices?.toList()
                    } catch (_: Exception) {
                        null
                    }
                    tts?.setPitch(1.65f)
                    tts?.setSpeechRate(0.92f)
                    selectVoiceOrLocaleOnTtsThread(Locale.US, offline = _isOfflineMode.value)
                }
            }
        }
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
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
        tts = engine
    }

    fun setOfflineMode(enabled: Boolean) {
        _isOfflineMode.value = enabled
        runOnTtsThread {
            activeVoiceName = null
            activeLocaleTag = null
            if (isInitialized && enabled) {
                selectVoiceOrLocaleOnTtsThread(Locale.US, offline = true)
            }
        }
    }

    fun setSlowSpeechMode(enabled: Boolean) {
        _isSlowSpeechMode.value = enabled
    }

    private fun getCachedVoicesOnTtsThread(): List<Voice> {
        cachedVoices?.let { return it }
        val loaded = try {
            tts?.voices?.toList()
        } catch (_: Exception) {
            null
        }
        if (loaded != null) {
            cachedVoices = loaded
            return loaded
        }
        return emptyList()
    }

    private fun selectVoiceOrLocaleOnTtsThread(locale: Locale, offline: Boolean) {
        val engine = tts ?: return
        val localeTag = locale.toLanguageTag()
        try {
            if (offline) {
                val matchingOffline = getCachedVoicesOnTtsThread().filter { voice ->
                    !voice.isNetworkConnectionRequired &&
                        voice.locale.language.equals(locale.language, ignoreCase = true)
                }
                val preferred = matchingOffline.firstOrNull {
                    it.locale.country.equals(locale.country, ignoreCase = true)
                } ?: matchingOffline.firstOrNull()

                if (preferred != null) {
                    if (activeVoiceName != preferred.name) {
                        engine.voice = preferred
                        activeVoiceName = preferred.name
                        activeLocaleTag = localeTag
                    }
                    return
                }
            }
            if (activeVoiceName != null || activeLocaleTag != localeTag) {
                engine.language = locale
                activeVoiceName = null
                activeLocaleTag = localeTag
            }
        } catch (_: Exception) {
            if (activeLocaleTag != localeTag) {
                try {
                    engine.language = locale
                    activeVoiceName = null
                    activeLocaleTag = localeTag
                } catch (_: Exception) {}
            }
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
        if (!isInitialized || isShutdown) return
        val gen = if (flush) speechGeneration.incrementAndGet() else speechGeneration.get()
        if (flush) {
            callbacks.clear()
        }
        val slow = _isSlowSpeechMode.value
        val offline = _isOfflineMode.value
        runOnTtsThread {
            if (!isInitialized || isShutdown) return@runOnTtsThread
            if (flush && speechGeneration.get() != gen) return@runOnTtsThread
            val engine = tts ?: return@runOnTtsThread
            selectVoiceOrLocaleOnTtsThread(Locale.US, offline = offline)
            engine.setPitch(1.65f)
            engine.setSpeechRate(if (slow) 0.72f else 0.92f)
            val queueMode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val utteranceId = "lumi_instruction_${utteranceCounter.incrementAndGet()}"
            if (onDone != null) {
                callbacks[utteranceId] = onDone
            }
            val params = Bundle().apply {
                putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
            }
            val result = engine.speak(instructionText, queueMode, params, utteranceId)
            if (result != TextToSpeech.SUCCESS) {
                callbacks.remove(utteranceId)
            }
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
        if (!isInitialized || isShutdown) return
        val gen = speechGeneration.incrementAndGet()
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
        val useSlowRate = slowOverride ?: _isSlowSpeechMode.value
        val offline = _isOfflineMode.value

        runOnTtsThread {
            if (!isInitialized || isShutdown || speechGeneration.get() != gen) return@runOnTtsThread
            val engine = tts ?: return@runOnTtsThread
            selectVoiceOrLocaleOnTtsThread(locale, offline = offline)
            engine.setPitch(1.35f)
            engine.setSpeechRate(if (useSlowRate) 0.58f else 0.85f)

            val utteranceId = "word_${utteranceCounter.incrementAndGet()}"
            if (onSpeechDone != null) {
                callbacks[utteranceId] = onSpeechDone
            }
            val params = Bundle().apply {
                putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
            }
            val result = engine.speak(word, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
            if (result != TextToSpeech.SUCCESS) {
                callbacks.remove(utteranceId)
            }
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
        if (!isInitialized || isShutdown) return
        if (englishIntro.isBlank()) {
            speakWord(word, targetLanguage, slowOverride = slowOverride)
            return
        }
        speakInstruction(englishIntro, flush = true) {
            speakWord(word, targetLanguage, slowOverride = slowOverride)
        }
    }

    fun stop() {
        speechGeneration.incrementAndGet()
        callbacks.clear()
        _isSpeaking.value = false
        runOnTtsThread {
            tts?.stop()
        }
    }

    fun shutdown() {
        isShutdown = true
        initRequested.set(true)
        speechGeneration.incrementAndGet()
        callbacks.clear()
        isInitialized = false
        _isSpeaking.value = false
        try {
            ttsExecutor.execute {
                try {
                    tts?.stop()
                    tts?.shutdown()
                } catch (_: Exception) {
                } finally {
                    tts = null
                    cachedVoices = null
                    activeVoiceName = null
                    activeLocaleTag = null
                }
            }
        } catch (_: Exception) {
            tts = null
        } finally {
            ttsExecutor.shutdown()
        }
    }
}
