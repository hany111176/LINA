package com.lina.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class ChatMessage(
    val id: Long,
    val text: String,
    val fromLina: Boolean,
    val isError: Boolean = false
)

class ChatStore(context: Context) {

    private val prefs = context.getSharedPreferences("lina", Context.MODE_PRIVATE)

    fun loadMessages(): List<ChatMessage> {
        val raw = prefs.getString(KEY_MESSAGES, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                ChatMessage(
                    id = o.optLong("id"),
                    text = o.optString("text"),
                    fromLina = o.optBoolean("fromLina"),
                    isError = o.optBoolean("isError")
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveMessages(messages: List<ChatMessage>) {
        val arr = JSONArray()
        messages.forEach { m ->
            arr.put(
                JSONObject()
                    .put("id", m.id)
                    .put("text", m.text)
                    .put("fromLina", m.fromLina)
                    .put("isError", m.isError)
            )
        }
        prefs.edit().putString(KEY_MESSAGES, arr.toString()).apply()
    }

    fun loadLanguage(): String = prefs.getString(KEY_LANG, "ar") ?: "ar"

    fun saveLanguage(language: String) {
        prefs.edit().putString(KEY_LANG, language).apply()
    }

    fun loadHandsFree(): Boolean = prefs.getBoolean(KEY_HANDS_FREE, false)

    fun loadVoiceMode(): String {
        val saved = prefs.getString(KEY_VOICE_MODE, VOICE_MODE_CLOUD) ?: VOICE_MODE_CLOUD
        return if (saved in setOf(VOICE_MODE_AUTO, VOICE_MODE_CLOUD, VOICE_MODE_PHONE)) saved else VOICE_MODE_AUTO
    }

    fun saveVoiceMode(mode: String) {
        prefs.edit().putString(KEY_VOICE_MODE, mode).apply()
    }

    fun loadVoiceName(): String? = prefs.getString(KEY_VOICE, null)

    fun saveVoiceName(name: String?) {
        prefs.edit().putString(KEY_VOICE, name).apply()
    }

    fun saveHandsFree(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HANDS_FREE, enabled).apply()
    }

    companion object {
        const val KEY_MESSAGES = "messages"
        const val KEY_LANG = "language"
        const val KEY_HANDS_FREE = "hands_free"
        const val KEY_VOICE = "tts_voice"
        const val KEY_VOICE_MODE = "voice_mode"
        const val VOICE_MODE_CLOUD = "cloud"
        const val VOICE_MODE_PHONE = "phone"
        const val VOICE_MODE_AUTO = "auto"
    }
}
