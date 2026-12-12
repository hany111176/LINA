package com.lina.app

import android.content.Context
import android.media.MediaPlayer
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

enum class CloudError {
    NOT_CONFIGURED,
    NETWORK,
    SERVER,
    QUOTA,
    TIMEOUT,
    EMPTY
}

sealed class CloudSpeech {
    data class Ready(val file: File) : CloudSpeech()
    data class Failed(val kind: CloudError, val code: Int = 0) : CloudSpeech()
}

/**
 * The Egyptian voice from the cloud: the Worker turns text into mp3 with Azure's
 * ar-EG neural voice and this class plays it. Short phrases are cached on the phone
 * so the same reply is never fetched (or paid for) twice.
 */
class CloudVoice(private val context: Context, private val baseUrl: String, private val appToken: String) {

    private var player: MediaPlayer? = null

    private val cacheDir: File by lazy {
        File(context.cacheDir, "tts").apply { if (!exists()) mkdirs() }
    }

    fun fetch(text: String): CloudSpeech {
        val clean = text.trim()
        if (clean.isEmpty()) return CloudSpeech.Failed(CloudError.EMPTY)

        val cached = File(cacheDir, fileName(clean))
        if (cached.exists() && cached.length() > 0L) {
            return CloudSpeech.Ready(cached)
        }

        var connection: HttpURLConnection? = null
        return try {
            val conn = (URL(baseUrl.trimEnd('/') + "/tts").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10000
                readTimeout = 20000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "audio/mpeg")
                if (appToken.isNotEmpty()) setRequestProperty("x-lina-key", appToken)
            }
            connection = conn

            val payload = JSONObject().put("text", clean)
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            if (code == 503) {
                return CloudSpeech.Failed(CloudError.NOT_CONFIGURED, code)
            }
            if (code == 429) {
                return CloudSpeech.Failed(CloudError.QUOTA, code)
            }
            if (code !in 200..299) {
                return CloudSpeech.Failed(CloudError.SERVER, code)
            }

            // A 200 that is not audio (an error page, a captive portal, a proxy) must not
            // be handed to the player, or the failure looks like a silent one.
            val contentType = conn.contentType ?: ""
            if (!contentType.startsWith("audio", ignoreCase = true)) {
                return CloudSpeech.Failed(CloudError.SERVER, code)
            }

            val bytes = conn.inputStream.use { it.readBytes() }
            if (bytes.isEmpty()) return CloudSpeech.Failed(CloudError.EMPTY, code)

            val temp = File(cacheDir, fileName(clean) + ".part")
            temp.writeBytes(bytes)
            if (!temp.renameTo(cached)) {
                temp.delete()
                return CloudSpeech.Failed(CloudError.SERVER)
            }
            trimCache()
            CloudSpeech.Ready(cached)
        } catch (e: java.net.SocketTimeoutException) {
            CloudSpeech.Failed(CloudError.TIMEOUT)
        } catch (e: Exception) {
            CloudSpeech.Failed(CloudError.NETWORK)
        } finally {
            connection?.disconnect()
        }
    }

    fun play(file: File, onStart: () -> Unit, onDone: () -> Unit, onFailed: () -> Unit) {
        stop()
        val mp = MediaPlayer()
        player = mp
        return try {
            mp.setDataSource(file.absolutePath)
            mp.setOnPreparedListener { onStart() }
            mp.setOnCompletionListener {
                releasePlayer()
                onDone()
            }
            mp.setOnErrorListener { _, _, _ ->
                releasePlayer()
                onFailed()
                true
            }
            mp.prepareAsync()
        } catch (e: Exception) {
            releasePlayer()
            onFailed()
        }
    }

    fun stop() {
        try {
            player?.stop()
        } catch (e: Exception) {
            // already stopped
        }
        releasePlayer()
    }

    fun release() {
        stop()
    }

    private fun releasePlayer() {
        try {
            player?.release()
        } catch (e: Exception) {
            // ignore
        }
        player = null
    }

    private fun fileName(text: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(text.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) } + ".wav"
    }

    /** Keep the phone cache small: 80 phrases or so is plenty for repeated short replies. */
    private fun trimCache() {
        try {
            val files = cacheDir.listFiles()?.filter { it.name.endsWith(".wav") } ?: return
            if (files.size <= MAX_FILES) return
            files.sortedBy { it.lastModified() }
                .take(files.size - MAX_FILES)
                .forEach { it.delete() }
        } catch (e: Exception) {
            // cache trimming is housekeeping only
        }
    }

    private companion object {
        const val MAX_FILES = 80
    }
}
