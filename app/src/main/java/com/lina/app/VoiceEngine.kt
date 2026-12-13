package com.lina.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import java.util.Locale

enum class VoiceErrorKind {
    PERMISSION, NO_RECOGNIZER, NO_MATCH, TIMEOUT, NETWORK, BUSY, AUDIO, LANGUAGE, NO_TTS_VOICE, UNKNOWN
}

data class VoiceOption(
    val name: String,
    val localeLabel: String,
    val isEgyptian: Boolean,
    val needsNetwork: Boolean
)

class VoiceEngine(
    private val context: Context,
    private val onListeningChanged: (Boolean) -> Unit,
    private val onPartial: (String) -> Unit,
    private val onFinal: (String) -> Unit,
    private val onSpeakingChanged: (Boolean) -> Unit,
    private val onSpokenFinished: () -> Unit,
    private val onError: (VoiceErrorKind) -> Unit,
    private val onReady: (recognitionReady: Boolean, ttsVoiceReady: Boolean) -> Unit,
    private val onVoicesChanged: (voices: List<VoiceOption>, currentVoice: String?) -> Unit
) {

    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsInitialised = false
    private var ttsVoiceReady = false
    private var recognitionReady = false
    private var languageTag = "ar-EG"
    private var arabicVoices: List<VoiceOption> = emptyList()
    private var egyptianVoices: List<VoiceOption> = emptyList()
    private var preferredVoiceName: String? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechGeneration = 0
    private var lastUtteranceId: String? = null

    init {
        recognitionReady = try {
            SpeechRecognizer.isRecognitionAvailable(context)
        } catch (e: Exception) {
            false
        }
        try {
            tts = TextToSpeech(context.applicationContext) { status -> handleTtsInit(status) }
        } catch (e: Exception) {
            tts = null
            ttsInitialised = true
            notifyReady()
            onVoicesChanged(emptyList(), null)
        }
    }

    fun setLanguage(tag: String) {
        languageTag = tag
        if (ttsInitialised) applyVoice()
    }

    fun setPreferredVoice(name: String?) {
        preferredVoiceName = name
        if (ttsInitialised) applyVoice()
    }

    fun sample(text: String) {
        speak(text)
    }

    private fun handleTtsInit(status: Int) {
        ttsInitialised = true
        if (status != TextToSpeech.SUCCESS) {
            ttsVoiceReady = false
            notifyReady()
            onVoicesChanged(emptyList(), null)
            return
        }
        val engine = tts
        if (engine != null) {
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    mainHandler.post {
                        if (isCurrent(utteranceId)) onSpeakingChanged(true)
                    }
                }

                override fun onDone(utteranceId: String?) {
                    mainHandler.post {
                        if (utteranceId != null && utteranceId == lastUtteranceId) finishSpeech()
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    mainHandler.post {
                        if (isCurrent(utteranceId)) {
                            try {
                                tts?.stop()
                            } catch (e: Exception) {
                            }
                            finishSpeech()
                        }
                    }
                }
            })
        }
        loadVoices()
        applyVoice()
    }

    private fun isCurrent(utteranceId: String?): Boolean =
        lastUtteranceId != null &&
            utteranceId?.startsWith("$UTTERANCE_ID-$speechGeneration-") == true

    private fun finishSpeech() {
        lastUtteranceId = null
        onSpeakingChanged(false)
        onSpokenFinished()
    }

    private fun loadVoices() {
        val engine = tts ?: return
        val voices: Set<Voice> = try {
            engine.voices ?: emptySet()
        } catch (e: Exception) {
            emptySet()
        }
        arabicVoices = voices
            .filter { it.locale.language == "ar" }
            .filterNot { it.features?.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) == true }
            .sortedWith(
                compareByDescending<Voice> { it.locale.country.equals("EG", ignoreCase = true) }
                    .thenByDescending { it.quality }
                    .thenBy { it.isNetworkConnectionRequired }
                    .thenBy { it.name }
            )
            .map { voice ->
                VoiceOption(
                    name = voice.name,
                    localeLabel = voice.locale.toString(),
                    isEgyptian = voice.locale.country.equals("EG", ignoreCase = true),
                    needsNetwork = voice.isNetworkConnectionRequired
                )
            }
        egyptianVoices = arabicVoices.filter { it.isEgyptian }
    }

    private fun applyVoice() {
        val engine = tts
        if (engine == null) {
            ttsVoiceReady = false
            notifyReady()
            onVoicesChanged(emptyList(), null)
            return
        }

        if (!languageTag.startsWith("ar")) {
            val result = try {
                engine.setLanguage(Locale.forLanguageTag(languageTag))
            } catch (e: Exception) {
                TextToSpeech.LANG_NOT_SUPPORTED
            }
            ttsVoiceReady = result != TextToSpeech.LANG_MISSING_DATA &&
                result != TextToSpeech.LANG_NOT_SUPPORTED
            notifyReady()
            onVoicesChanged(emptyList(), engine.voice?.name)
            return
        }

        if (arabicVoices.isEmpty()) loadVoices()

        val chosen = when {
            preferredVoiceName != null -> egyptianVoices.firstOrNull { it.name == preferredVoiceName }
            else -> null
        } ?: egyptianVoices.firstOrNull() ?: arabicVoices.firstOrNull()

        if (chosen == null) {
            ttsVoiceReady = false
            notifyReady()
            onVoicesChanged(emptyList(), null)
            return
        }

        val locale = try {
            Locale.forLanguageTag(chosen.localeLabel.replace('_', '-'))
        } catch (e: Exception) {
            Locale("ar", "EG")
        }

        val languageResult = try {
            engine.setLanguage(locale)
        } catch (e: Exception) {
            TextToSpeech.LANG_NOT_SUPPORTED
        }

        try {
            val voice = engine.voices?.firstOrNull { it.name == chosen.name }
            if (voice != null) engine.voice = voice
        } catch (e: Exception) {
        }

        ttsVoiceReady = languageResult != TextToSpeech.LANG_MISSING_DATA &&
            languageResult != TextToSpeech.LANG_NOT_SUPPORTED

        if (ttsVoiceReady) {
            try {
                engine.setSpeechRate(1.0f)
                engine.setPitch(1.0f)
            } catch (e: Exception) {
            }
        }
        notifyReady()
        onVoicesChanged(egyptianVoices, engine.voice?.name ?: chosen.name)
    }

    private fun notifyReady() {
        onReady(recognitionReady, ttsVoiceReady)
    }

    fun startListening() {
        if (!recognitionReady) {
            onError(VoiceErrorKind.NO_RECOGNIZER)
            return
        }
        if (recognizer == null) {
            recognizer = try {
                SpeechRecognizer.createSpeechRecognizer(context).apply {
                    setRecognitionListener(listener)
                }
            } catch (e: Exception) {
                null
            }
        }
        val engine = recognizer
        if (engine == null) {
            onError(VoiceErrorKind.NO_RECOGNIZER)
            return
        }
        stopSpeaking()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try {
            engine.cancel()
            engine.startListening(intent)
            onListeningChanged(true)
        } catch (e: Exception) {
            onListeningChanged(false)
            onError(VoiceErrorKind.UNKNOWN)
        }
    }

    fun stopListening() {
        try {
            recognizer?.stopListening()
        } catch (e: Exception) {
        }
        onListeningChanged(false)
    }

    fun speak(text: String) {
        val engine = tts
        if (engine == null || !ttsVoiceReady || text.isBlank()) {
            if (!ttsVoiceReady) onError(VoiceErrorKind.NO_TTS_VOICE)
            return
        }
        val chunks = splitForSpeech(cleanForSpeech(text))
        if (chunks.isEmpty()) return

        speechGeneration++
        lastUtteranceId = "$UTTERANCE_ID-$speechGeneration-${chunks.lastIndex}"
        onSpeakingChanged(true)

        for ((index, chunk) in chunks.withIndex()) {
            val mode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val id = "$UTTERANCE_ID-$speechGeneration-$index"
            val result = try {
                engine.speak(chunk, mode, Bundle(), id)
            } catch (e: Exception) {
                TextToSpeech.ERROR
            }
            if (result == TextToSpeech.ERROR) {
                stopSpeaking()
                onError(VoiceErrorKind.UNKNOWN)
                return
            }
        }
    }

    private fun cleanForSpeech(text: String): String =
        text
            .replace(Regex("(?m)^\\s*(#{1,6}|[-*•])\\s+"), "")
            .replace(Regex("[*`#]+"), "")
            .trim()

    private fun splitForSpeech(text: String): List<String> {
        val limit = minOf(TextToSpeech.getMaxSpeechInputLength() - 1, MAX_CHUNK_CHARS)
        val chunks = mutableListOf<String>()
        var rest = text
        while (rest.length > limit) {
            val window = rest.substring(0, limit)
            var cut = window.indexOfLast { it == '.' || it == '!' || it == '?' || it == '؟' || it == '\n' }
            if (cut <= 0) cut = window.lastIndexOf(' ')
            if (cut <= 0) cut = limit - 1
            chunks.add(rest.substring(0, cut + 1).trim())
            rest = rest.substring(cut + 1).trim()
        }
        if (rest.isNotEmpty()) chunks.add(rest)
        return chunks.filter { it.isNotEmpty() }
    }

    fun stopSpeaking() {
        speechGeneration++
        lastUtteranceId = null
        try {
            tts?.stop()
        } catch (e: Exception) {
        }
        onSpeakingChanged(false)
    }

    fun destroy() {
        speechGeneration++
        lastUtteranceId = null
        mainHandler.removeCallbacksAndMessages(null)
        try {
            recognizer?.destroy()
        } catch (e: Exception) {
        }
        recognizer = null
        try {
            tts?.shutdown()
        } catch (e: Exception) {
        }
        tts = null
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            onListeningChanged(true)
        }

        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            onListeningChanged(false)
        }

        override fun onError(error: Int) {
            onListeningChanged(false)
            onError(mapError(error))
        }

        override fun onResults(results: Bundle?) {
            onListeningChanged(false)
            val text = firstResult(results)
            if (text.isNullOrBlank()) onError(VoiceErrorKind.NO_MATCH) else onFinal(text)
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val text = firstResult(partialResults)
            if (!text.isNullOrBlank()) onPartial(text)
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private fun firstResult(bundle: Bundle?): String? {
        val list = bundle?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        return list?.firstOrNull()
    }

    private fun mapError(error: Int): VoiceErrorKind = when (error) {
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> VoiceErrorKind.PERMISSION
        SpeechRecognizer.ERROR_NO_MATCH -> VoiceErrorKind.NO_MATCH
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> VoiceErrorKind.TIMEOUT
        SpeechRecognizer.ERROR_NETWORK,
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> VoiceErrorKind.NETWORK
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> VoiceErrorKind.BUSY
        SpeechRecognizer.ERROR_AUDIO -> VoiceErrorKind.AUDIO
        12, 13 -> VoiceErrorKind.LANGUAGE
        SpeechRecognizer.ERROR_CLIENT,
        SpeechRecognizer.ERROR_SERVER -> VoiceErrorKind.UNKNOWN
        else -> VoiceErrorKind.UNKNOWN
    }

    private companion object {
        const val UTTERANCE_ID = "lina-reply"
        const val MAX_CHUNK_CHARS = 3500
    }
}