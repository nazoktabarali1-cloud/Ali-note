package com.note.app.sync

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class CloudSyncResult(
    val success: Boolean,
    val message: String,
    val remoteNotesJson: String? = null
)

object CloudSyncManager {
    private const val APP_NAME = "notes"
    private const val CONNECT_TIMEOUT_MS = 20_000
    private const val READ_TIMEOUT_MS = 60_000

    fun pushNotes(
        serverUrl: String,
        apiKey: String,
        userId: String,
        notesJson: String
    ): CloudSyncResult {
        val baseUrl = serverUrl.trim().trimEnd('/')
        if (baseUrl.isBlank()) {
            return CloudSyncResult(false, "آدرس سرور خالی است.")
        }

        val safeUser = userId.trim().ifBlank { "ali" }
        val encodedUser = URLEncoder.encode(safeUser, "UTF-8")
        val endpoint = "$baseUrl/api/v1/$APP_NAME?userId=$encodedUser"

        return try {
            val notesArray = try {
                JSONArray(notesJson)
            } catch (_: Exception) {
                val obj = JSONObject(notesJson)
                obj.optJSONArray("notes") ?: obj.optJSONArray("data") ?: JSONArray()
            }

            val payload = JSONObject()
                .put("app", APP_NAME)
                .put("userId", safeUser)
                .put("updatedAt", System.currentTimeMillis())
                .put("notes", notesArray)
                .put("data", notesArray)

            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("X-App-Name", "ali-$APP_NAME")
                setRequestProperty("X-User-Id", safeUser)
                if (apiKey.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer ${apiKey.trim()}")
                }
            }

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.let { s ->
                BufferedReader(InputStreamReader(s, Charsets.UTF_8)).use { it.readText() }
            }.orEmpty()
            conn.disconnect()

            if (code in 200..299) {
                CloudSyncResult(true, "یادداشت‌ها با موفقیت روی سرور ذخیره شدند.")
            } else {
                CloudSyncResult(false, "خطای سرور (HTTP $code): ${body.take(180)}")
            }
        } catch (e: Exception) {
            CloudSyncResult(false, "خطا در آپلود (${e.javaClass.simpleName}: ${e.message})")
        }
    }

    fun pullNotes(
        serverUrl: String,
        apiKey: String,
        userId: String
    ): CloudSyncResult {
        val baseUrl = serverUrl.trim().trimEnd('/')
        if (baseUrl.isBlank()) {
            return CloudSyncResult(false, "آدرس سرور خالی است.")
        }

        val safeUser = userId.trim().ifBlank { "ali" }
        val encodedUser = URLEncoder.encode(safeUser, "UTF-8")
        val endpoint = "$baseUrl/api/v1/$APP_NAME?userId=$encodedUser"

        return try {
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/json")
                setRequestProperty("X-App-Name", "ali-$APP_NAME")
                setRequestProperty("X-User-Id", safeUser)
                if (apiKey.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer ${apiKey.trim()}")
                }
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.let { s ->
                BufferedReader(InputStreamReader(s, Charsets.UTF_8)).use { it.readText() }
            }.orEmpty()
            conn.disconnect()

            if (code !in 200..299) {
                return CloudSyncResult(false, "خطای دریافت از سرور (HTTP $code): ${body.take(180)}")
            }

            val extractedJson = try {
                val root = JSONObject(body)
                val arr = root.optJSONArray("notes") ?: root.optJSONArray("data") ?: JSONArray()
                arr.toString()
            } catch (_: Exception) {
                body
            }

            CloudSyncResult(
                success = true,
                message = "داده‌ها با موفقیت از سرور دریافت شدند.",
                remoteNotesJson = extractedJson
            )
        } catch (e: Exception) {
            CloudSyncResult(false, "خطا در دریافت (${e.javaClass.simpleName}: ${e.message})")
        }
    }
}
