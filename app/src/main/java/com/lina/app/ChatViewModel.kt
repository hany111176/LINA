package com.lina.app

import android.app.Application
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val input: String = "",
    val sending: Boolean = false,
    val language: String = "ar",
    val listening: Boolean = false,
    val speaking: Boolean = false,
    val recognitionReady: Boolean = true,
    val ttsReady: Boolean = true,
    val notice: String? = null,
    val handsFree: Boolean = false,
    val voiceMode: String = ChatStore.VOICE_MODE_CLOUD,
    val voices: List<VoiceOption> = emptyList(),
    val currentVoice: String? = null
)

class ChatViewModel(application: Application) : AndroidViewModel(application) {

    private val store = ChatStore(application)
    private val api = LinaApi(BuildConfig.LINA_API_URL, BuildConfig.LINA_APP_TOKEN)
    private val cloud = CloudVoice(application, BuildConfig.LINA_API_URL, BuildConfig.LINA_APP_TOKEN)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state

    private var voiceInitialised = false

    private val voice: VoiceEngine by lazy {
        voiceInitialised = true
        VoiceEngine(
            context = getApplication(),
            onListeningChanged = { listening -> onMain { _state.value = _state.value.copy(listening = listening) } },
            onPartial = { text -> onMain { _state.value = _state.value.copy(input = text) } },
            onFinal = { text -> onMain { _state.value = _state.value.copy(input = text, listening = false); send() } },
            onSpeakingChanged = { speaking -> onMain { _state.value = _state.value.copy(speaking = speaking) } },
            onSpokenFinished = { onMain { resumeListeningIfHandsFree() } },
            onError = { kind -> onMain { showVoiceError(kind) } },
            onReady = { recognitionReady, ttsReady ->
                onMain { _state.value = _state.value.copy(recognitionReady = recognitionReady, ttsReady = ttsReady) }
            },
            onVoicesChanged = { voices, current ->
                onMain { _state.value = _state.value.copy(voices = voices, currentVoice = current) }
            }
        )
    }

    init {
        val language = store.loadLanguage()
        val saved = store.loadMessages()
        val messages = if (saved.isEmpty()) {
            val greeting = greetingMessage(language)
            store.saveMessages(listOf(greeting))
            listOf(greeting)
        } else {
            saved
        }
        _state.value = ChatUiState(
            messages = messages,
            language = language,
            handsFree = store.loadHandsFree(),
            voiceMode = store.loadVoiceMode()
        )
        // Touch the engine once so it loads the installed voices and reports them.
        voice.setPreferredVoice(store.loadVoiceName())
        voice.setLanguage(voiceTag(language))
    }

    fun onInputChange(value: String) {
        _state.value = _state.value.copy(input = value)
    }

    fun dismissNotice() {
        _state.value = _state.value.copy(notice = null)
    }

    fun send() {
        val snapshot = _state.value
        val text = snapshot.input.trim()
        if (text.isEmpty() || snapshot.sending) return

        val withUser = snapshot.messages + ChatMessage(
            id = System.currentTimeMillis(),
            text = text,
            fromLina = false
        )
        _state.value = snapshot.copy(messages = withUser, input = "", sending = true, notice = null)
        store.saveMessages(withUser)

        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { api.send(withUser, snapshot.language) }
            val current = _state.value
            val answer = when (result) {
                is ChatResult.Success -> ChatMessage(
                    id = System.currentTimeMillis() + 1,
                    text = result.reply,
                    fromLina = true
                )
                is ChatResult.Failure -> ChatMessage(
                    id = System.currentTimeMillis() + 1,
                    text = errorText(result.kind, snapshot.language),
                    fromLina = true,
                    isError = true
                )
            }
            val next = current.messages + answer
            _state.value = current.copy(messages = next, sending = false)
            store.saveMessages(next)

            if (result is ChatResult.Success) {
                speakReply(result.reply)
            }
        }
    }

    fun setLanguage(language: String) {
        if (language == _state.value.language) return
        store.saveLanguage(language)
        voice.setLanguage(voiceTag(language))
        val greeting = greetingMessage(language)
        val messages = _state.value.messages + greeting
        store.saveMessages(messages)
        _state.value = _state.value.copy(language = language, messages = messages)
    }

    fun setHandsFree(enabled: Boolean) {
        store.saveHandsFree(enabled)
        _state.value = _state.value.copy(handsFree = enabled)
    }

    fun clearConversation() {
        val greeting = greetingMessage(_state.value.language)
        store.saveMessages(listOf(greeting))
        _state.value = _state.value.copy(messages = listOf(greeting), sending = false, notice = null)
    }

    fun selectVoice(name: String) {
        store.saveVoiceName(name)
        voice.setPreferredVoice(name)
        _state.value = _state.value.copy(notice = null)
    }

    fun sampleVoice(name: String) {
        val text = uiText(_state.value.language)
        selectVoice(name)
        voice.setLanguage(voiceTag(_state.value.language))
        voice.sample(text.voiceSampleText)
    }

    /** Hear the phone voice on its own, for a straight comparison with the cloud one. */
    fun samplePhoneVoice() {
        val text = uiText(_state.value.language)
        voice.setLanguage(voiceTag(_state.value.language))
        voice.sample(text.voiceSampleText)
    }

    /** Hear the cloud voice without moving the switch, so the two can be compared. */
    fun sampleCloudVoice() {
        speakCloud(uiText(_state.value.language).voiceSampleText)
    }

    fun setVoiceMode(mode: String) {
        store.saveVoiceMode(mode)
        _state.value = _state.value.copy(voiceMode = mode, notice = null)
        if (mode == ChatStore.VOICE_MODE_PHONE) cloud.stop()
    }

    fun startListening() {
        if (_state.value.sending) return
        voice.setLanguage(voiceTag(_state.value.language))
        voice.startListening()
    }

    fun stopListening() {
        voice.stopListening()
    }

    fun stopSpeaking() {
        cloud.stop()
        voice.stopSpeaking()
        _state.value = _state.value.copy(speaking = false)
    }

    fun reportVoiceError(kind: VoiceErrorKind) {
        showVoiceError(kind)
    }

    override fun onCleared() {
        super.onCleared()
        cloud.release()
        if (voiceInitialised) voice.destroy()
    }

    private fun voiceTag(language: String): String = if (language == "en") "en-US" else "ar-EG"

    /**
     * The Egyptian voice comes from Azure Speech ar-EG-SalmaNeural through the Worker. The phone voice is
     * only a fallback, used when the call fails, with a short Arabic line saying so.
     */
    private fun speakReply(text: String) {
        val snapshot = _state.value
        when {
            snapshot.language != "ar" -> speakWithPhone(text)
            snapshot.voiceMode == ChatStore.VOICE_MODE_PHONE -> speakWithPhone(text)
            snapshot.voiceMode == ChatStore.VOICE_MODE_AUTO && !hasValidatedInternet() -> speakWithPhone(text)
            else -> speakCloud(text)
        }
    }

    /** Automatic mode avoids a slow cloud timeout when the device is clearly offline. */
    private fun hasValidatedInternet(): Boolean {
        return try {
            val manager = getApplication<Application>().getSystemService(android.content.Context.CONNECTIVITY_SERVICE)
                    as android.net.ConnectivityManager
            val network = manager.activeNetwork ?: return false
            val capabilities = manager.getNetworkCapabilities(network) ?: return false
            capabilities.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                capabilities.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } catch (_: Exception) {
            false
        }
    }

    private fun speakCloud(text: String) {
        viewModelScope.launch {
            val fetched = withContext(Dispatchers.IO) { cloud.fetch(text) }
            when (fetched) {
                is CloudSpeech.Ready -> cloud.play(
                    file = fetched.file,
                    onStart = { onMain { _state.value = _state.value.copy(speaking = true) } },
                    onDone = {
                        onMain {
                            _state.value = _state.value.copy(speaking = false)
                            resumeListeningIfHandsFree()
                        }
                    },
                    onFailed = {
                        onMain {
                            showCloudError(CloudError.SERVER)
                            speakWithPhone(text)
                        }
                    }
                )
                is CloudSpeech.Failed -> {
                    onMain {
                        showCloudError(fetched.kind, fetched.code)
                        speakWithPhone(text)
                    }
                }
            }
        }
    }

    private fun speakWithPhone(text: String) {
        if (_state.value.ttsReady) voice.speak(text) else resumeListeningIfHandsFree()
    }

    private fun showCloudError(kind: CloudError, code: Int = 0) {
        val text = uiText(_state.value.language)
        val message = when (kind) {
            CloudError.NOT_CONFIGURED -> text.voiceCloudNotSetUp
            CloudError.QUOTA -> text.voiceCloudQuota
            else -> text.voiceCloudFailed
        }
        val shown = if (code > 0) message + " (" + code + ")" else message
        _state.value = _state.value.copy(notice = shown)
    }

    private fun onMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block() else mainHandler.post(block)
    }

    private fun resumeListeningIfHandsFree() {
        if (!_state.value.handsFree) return
        if (!_state.value.recognitionReady) return
        viewModelScope.launch {
            delay(400)
            if (_state.value.handsFree && !_state.value.sending) {
                voice.startListening()
            }
        }
    }

    private fun showVoiceError(kind: VoiceErrorKind) {
        val text = uiText(_state.value.language)
        val message = when (kind) {
            VoiceErrorKind.PERMISSION -> text.voicePermission
            VoiceErrorKind.NO_RECOGNIZER -> text.voiceNoRecognizer
            VoiceErrorKind.NO_MATCH -> text.voiceNoMatch
            VoiceErrorKind.TIMEOUT -> text.voiceTimeout
            VoiceErrorKind.NETWORK -> text.voiceNetwork
            VoiceErrorKind.BUSY -> text.voiceBusy
            VoiceErrorKind.AUDIO -> text.voiceAudio
            VoiceErrorKind.LANGUAGE -> text.voiceNoRecognizer
            VoiceErrorKind.NO_TTS_VOICE -> text.voiceNoTts
            VoiceErrorKind.UNKNOWN -> text.voiceUnknown
        }
        _state.value = _state.value.copy(notice = message, listening = false)
    }

    private fun greetingMessage(language: String): ChatMessage = ChatMessage(
        id = System.currentTimeMillis(),
        text = uiText(language).greeting,
        fromLina = true
    )

    private fun errorText(kind: ErrorKind, language: String): String {
        val text = uiText(language)
        return when (kind) {
            ErrorKind.NETWORK -> text.errorNetwork
            ErrorKind.SERVER -> text.errorServer
            ErrorKind.TIMEOUT -> text.errorTimeout
            ErrorKind.EMPTY -> text.errorEmpty
        }
    }
}
