package com.lina.app

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL

sealed class ChatResult {
    data class Success(val reply: String) : ChatResult()
    data class Failure(val kind: ErrorKind) : ChatResult()
}

enum class ErrorKind { NETWORK, SERVER, TIMEOUT, EMPTY }

class LinaApi(private val baseUrl: String, private val appToken: String) {

    fun send(messages: List<ChatMessage>, language: String): ChatResult {
        var connection: HttpURLConnection? = null
        return try {
            val conn = (URL(baseUrl.trimEnd('/') + "/chat").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15000
                readTimeout = 30000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
                if (appToken.isNotEmpty()) setRequestProperty("x-lina-key", appToken)
            }
            connection = conn

            val payload = JSONObject().apply {
                put("lang", language)
                put("messages", JSONArray().apply {
                    messages.filter { !it.isError }.takeLast(20).forEach { m ->
                        put(
                            JSONObject()
                                .put("role", if (m.fromLina) "lina" else "user")
                                .put("text", m.text)
                        )
                    }
                })
            }

            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }

            if (conn.responseCode !in 200..299) {
                return ChatResult.Failure(ErrorKind.SERVER)
            }

            val body = conn.inputStream.bufferedReader().use(BufferedReader::readText)
            val reply = JSONObject(body).optString("reply").trim()
            if (reply.isEmpty()) ChatResult.Failure(ErrorKind.EMPTY) else ChatResult.Success(reply)
        } catch (e: java.net.SocketTimeoutException) {
            ChatResult.Failure(ErrorKind.TIMEOUT)
        } catch (e: Exception) {
            ChatResult.Failure(ErrorKind.NETWORK)
        } finally {
            connection?.disconnect()
        }
    }
}
