package com.lina.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

enum class VoiceErrorKind {
    PERMISSION,
    NO_RECOGNIZER,
    NO_MATCH,
    TIMEOUT,
    NETWORK,
    BUSY,
    AUDIO,
    LANGUAGE,
    NO_TTS_VOICE,
    UNKNOWN
}

/**
 * Wraps the phone's own speech recognition and text to speech.
 * Nothing leaves the device except the audio the phone's recogniser already sends.
 */
class VoiceEngine(
    private val context: Context,
    private val onListeningChanged: (Boolean) -> Unit,
    private val onPartial: (String) -> Unit,
    private val onFinal: (String) -> Unit,
    private val onSpeakingChanged: (Boolean) -> Unit,
    private val onSpokenFinished: () -> Unit,
    private val onError: (VoiceErrorKind) -> Unit,
    private val onReady: (recognitionReady: Boolean, ttsVoiceReady: Boolean) -> Unit
) {

    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsInitialised = false
    private var ttsVoiceReady = false
    private var recognitionReady = false
    private var languageTag = "ar-EG"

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
        }
    }

    fun setLanguage(tag: String) {
        if (tag == languageTag) return
        languageTag = tag
        if (ttsInitialised) applyTtsLanguage()
    }

    private fun handleTtsInit(status: Int) {
        ttsInitialised = true
        if (status != TextToSpeech.SUCCESS) {
            ttsVoiceReady = false
            notifyReady()
            return
        }
        val engine = tts
        if (engine != null) {
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    onSpeakingChanged(true)
                }

                override fun onDone(utteranceId: String?) {
                    onSpeakingChanged(false)
                    onSpokenFinished()
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    onSpeakingChanged(false)
                    onSpokenFinished()
                }
            })
        }
        applyTtsLanguage()
    }

    private fun applyTtsLanguage() {
        val engine = tts
        if (engine == null) {
            ttsVoiceReady = false
            notifyReady()
            return
        }
        val result = try {
            engine.setLanguage(Locale.forLanguageTag(languageTag))
        } catch (e: Exception) {
            TextToSpeech.LANG_NOT_SUPPORTED
        }
        ttsVoiceReady = result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED
        if (ttsVoiceReady) {
            try {
                engine.setSpeechRate(1.0f)
                engine.setPitch(1.0f)
            } catch (e: Exception) {
                // rate and pitch are cosmetic; ignore
            }
        }
        notifyReady()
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
            // nothing to stop
        }
        onListeningChanged(false)
    }

    fun speak(text: String) {
        val engine = tts
        if (engine == null || !ttsVoiceReady || text.isBlank()) {
            if (!ttsVoiceReady) onError(VoiceErrorKind.NO_TTS_VOICE)
            return
        }
        val params = Bundle()
        onSpeakingChanged(true)
        try {
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, UTTERANCE_ID)
        } catch (e: Exception) {
            onSpeakingChanged(false)
        }
    }

    fun stopSpeaking() {
        try {
            tts?.stop()
        } catch (e: Exception) {
            // nothing to stop
        }
        onSpeakingChanged(false)
    }

    fun destroy() {
        try {
            recognizer?.destroy()
        } catch (e: Exception) {
            // ignore
        }
        recognizer = null
        try {
            tts?.shutdown()
        } catch (e: Exception) {
            // ignore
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
            if (text.isNullOrBlank()) {
                onError(VoiceErrorKind.NO_MATCH)
            } else {
                onFinal(text)
            }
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
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> VoiceErrorKind.NETWORK
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> VoiceErrorKind.BUSY
        SpeechRecognizer.ERROR_AUDIO -> VoiceErrorKind.AUDIO
        SpeechRecognizer.ERROR_CLIENT, SpeechRecognizer.ERROR_SERVER -> VoiceErrorKind.UNKNOWN
        else -> VoiceErrorKind.UNKNOWN
    }

    private companion object {
        const val UTTERANCE_ID = "lina-reply"
    }
}
