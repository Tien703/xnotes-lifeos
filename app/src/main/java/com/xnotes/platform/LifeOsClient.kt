package com.xnotes.platform

import android.util.Base64
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Minimal HTTP client connecting xnotes to the personal LifeOS Study & Wiki bridge. */
object LifeOsClient {
    const val DEFAULT_URL =
        "https://br-divine-meadow-bibrcc8r-lifeos.compute.c-5.ap-southeast-1.aws.neon.tech"

    data class QueueResult(
        val ok: Boolean,
        val queuedCount: Int = 0,
        val error: String? = null,
    )

    fun isLocalUrl(apiUrl: String): Boolean {
        val lower = apiUrl.trim().lowercase()
        return lower.contains("localhost") || lower.contains("127.0.0.1")
    }

    fun studyEmbedUrl(apiUrl: String, apiKey: String): String {
        val base = apiUrl.trim().trimEnd('/').ifEmpty { DEFAULT_URL }
        val key = apiKey.trim()
        return if (key.isNotEmpty()) {
            "$base/?embed=study&key=${URLEncoder.encode(key, "UTF-8")}"
        } else {
            "$base/?embed=study"
        }
    }

    fun enqueueCapture(
        apiUrl: String,
        apiKey: String,
        pngFile: File,
        docTitle: String,
    ): QueueResult {
        val base = apiUrl.trim().trimEnd('/').ifEmpty { DEFAULT_URL }
        val key = apiKey.trim()
        if (key.isEmpty() && !isLocalUrl(base)) {
            return QueueResult(
                ok = false,
                error = "Chưa nhập LIFEOS_API_KEY trong Preferences → Sync",
            )
        }
        val bytes = runCatching { pngFile.readBytes() }.getOrElse {
            return QueueResult(ok = false, error = "Không đọc được file ảnh tạm")
        }
        val body = JSONObject().apply {
            put("image_base64", Base64.encodeToString(bytes, Base64.NO_WRAP))
            put("image_mime", "image/png")
            put("source_app", "xnotes")
            put("source_doc_title", docTitle.ifBlank { pngFile.nameWithoutExtension })
        }

        val conn = (URL("$base/api/study/queue").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 25_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            if (key.isNotEmpty()) {
                setRequestProperty("X-LifeOS-Key", key)
            }
        }
        return try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(body.toString())
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = if (stream != null) {
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            } else {
                ""
            }
            if (code !in 200..299) {
                val errMsg = runCatching { JSONObject(text).optString("error") }
                    .getOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?: "HTTP $code"
                return QueueResult(ok = false, error = errMsg)
            }
            val json = JSONObject(text)
            QueueResult(ok = true, queuedCount = json.optInt("queued_count", 0))
        } catch (e: Exception) {
            QueueResult(ok = false, error = e.message ?: "Lỗi kết nối LifeOS")
        } finally {
            conn.disconnect()
        }
    }

    fun fetchQueuedCount(apiUrl: String, apiKey: String): Int? {
        val base = apiUrl.trim().trimEnd('/').ifEmpty { DEFAULT_URL }
        val key = apiKey.trim()
        if (key.isEmpty() && !isLocalUrl(base)) return null
        val conn = (URL("$base/api/study/state").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            if (key.isNotEmpty()) {
                setRequestProperty("X-LifeOS-Key", key)
            }
        }
        return try {
            if (conn.responseCode !in 200..299) return null
            val text = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use {
                it.readText()
            }
            JSONObject(text).optInt("queued_count", 0)
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }
}
