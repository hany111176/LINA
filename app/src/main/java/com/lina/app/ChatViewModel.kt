package com.lina.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val input: String = "",
    val sending: Boolean = false,
    val language: String = "ar"
)

class ChatViewModel(application: Application) : AndroidViewModel(application) {

    private val store = ChatStore(application)
    private val api = LinaApi(BuildConfig.LINA_API_URL)

    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state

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
        _state.value = ChatUiState(messages = messages, language = language)
    }

    fun onInputChange(value: String) {
        _state.value = _state.value.copy(input = value)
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
        _state.value = snapshot.copy(messages = withUser, input = "", sending = true)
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
        }
    }

    fun setLanguage(language: String) {
        if (language == _state.value.language) return
        store.saveLanguage(language)
        _state.value = _state.value.copy(language = language)
    }

    fun clearConversation() {
        val greeting = greetingMessage(_state.value.language)
        store.saveMessages(listOf(greeting))
        _state.value = _state.value.copy(messages = listOf(greeting), sending = false)
    }

    private fun greetingMessage(language: String): ChatMessage = ChatMessage(
        id = 1L,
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
