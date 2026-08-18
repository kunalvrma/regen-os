package com.kunalv.regenos.lifelog

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URL
import javax.net.ssl.HttpsURLConnection

class LifelogRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("lifelog_prefs", Context.MODE_PRIVATE)

    private val json = Json { ignoreUnknownKeys = true }

    var appsScriptUrl: String?
        get() = prefs.getString("apps_script_url", null)
        set(value) = prefs.edit().putString("apps_script_url", value).apply()

    var geminiApiKey: String?
        get() = prefs.getString("gemini_api_key", null)
        set(value) = prefs.edit().putString("gemini_api_key", value).apply()

    // Offline queue
    private var queue: MutableList<LifelogEntry>
        get() {
            val queueJson = prefs.getString("offline_queue", "[]") ?: "[]"
            return try {
                json.decodeFromString<List<LifelogEntry>>(queueJson).toMutableList()
            } catch (e: Exception) {
                mutableListOf()
            }
        }
        set(value) {
            prefs.edit().putString("offline_queue", json.encodeToString(value)).apply()
        }

    fun addToQueue(entry: LifelogEntry) {
        val q = queue
        q.add(entry)
        queue = q
    }

    fun removeFromQueue(id: String) {
        val q = queue
        q.removeAll { it.id == id }
        queue = q
    }

    fun getQueuedEntries(): List<LifelogEntry> = queue

    // Missed pings
    private var storedMissedPings: MutableList<MissedPing>
        get() {
            val pingJson = prefs.getString("missed_pings", "[]") ?: "[]"
            return try {
                json.decodeFromString<List<MissedPing>>(pingJson).toMutableList()
            } catch (e: Exception) {
                mutableListOf()
            }
        }
        set(value) {
            prefs.edit().putString("missed_pings", json.encodeToString(value)).apply()
        }

    fun addMissedPing(timestamp: Long) {
        val pings = storedMissedPings
        pings.add(MissedPing(timestamp))
        storedMissedPings = if (pings.size > 100) {
            pings.takeLast(100).toMutableList()
        } else {
            pings
        }
    }

    fun getMissedPings(): List<MissedPing> = storedMissedPings

    fun clearMissedPingsBefore(timestamp: Long) {
        storedMissedPings = storedMissedPings.filter { it.timestamp >= timestamp }.toMutableList()
    }

    // Entry history (local cache)
    private var entryHistory: List<LifelogEntry>
        get() {
            val historyJson = prefs.getString("entry_history", "[]") ?: "[]"
            return try {
                json.decodeFromString<List<LifelogEntry>>(historyJson)
            } catch (e: Exception) {
                emptyList()
            }
        }
        set(value) {
            prefs.edit().putString("entry_history", json.encodeToString(value)).apply()
        }

    fun cacheEntries(entries: List<LifelogEntry>) {
        val existing = entryHistory.toMutableList()
        existing.addAll(entries)
        // Keep last 1000
        entryHistory = existing.takeLast(1000)
    }

    fun getCachedEntries(): List<LifelogEntry> = entryHistory

    // Network operations
    suspend fun syncQueue(): SyncResult = withContext(Dispatchers.IO) {
        val url = appsScriptUrl
        if (url.isNullOrEmpty()) {
            return@withContext SyncResult.Error("Apps Script URL not configured")
        }

        val entries = getQueuedEntries()
        if (entries.isEmpty()) {
            return@withContext SyncResult.Success(0)
        }

        var synced = 0
        val failed = mutableListOf<LifelogEntry>()

        for (entry in entries) {
            try {
                val response = postToAppsScript(url, "logEntry", mapOf(
                    "id" to entry.id,
                    "timestamp" to entry.timestamp.toString(),
                    "activity" to entry.activity,
                    "mood" to entry.mood?.name,
                    "energy" to entry.energy?.name
                ))

                if (response.ok) {
                    removeFromQueue(entry.id)
                    synced++
                } else {
                    failed.add(entry)
                }
            } catch (e: Exception) {
                failed.add(entry)
            }
        }

        if (failed.isEmpty()) {
            SyncResult.Success(synced)
        } else {
            SyncResult.Partial(synced, failed.size)
        }
    }

    suspend fun fetchEntries(startDate: String, endDate: String): List<LifelogEntry> = withContext(Dispatchers.IO) {
        val url = appsScriptUrl ?: return@withContext emptyList()

        try {
            val response = postToAppsScript(url, "getEntries", mapOf(
                "startDate" to startDate,
                "endDate" to endDate
            ))

            if (response.ok && response.data != null) {
                val entriesArray = response.data["entries"]
                if (entriesArray != null) {
                    json.decodeFromString<List<LifelogEntry>>(entriesArray.toString())
                } else {
                    emptyList()
                }
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun postToAppsScript(url: String, action: String, data: Map<String, String?>): ApiResponse {
        val connection = URL(url).openConnection() as HttpsURLConnection
        connection.requestMethod = "POST"
        connection.setRequestProperty("Content-Type", "application/json")
        connection.doOutput = true

        val dataObj = JsonObject(data.mapValues { (_, v) ->
            if (v == null) JsonNull else JsonPrimitive(v)
        })
        val payload = JsonObject(
            mapOf(
                "action" to JsonPrimitive(action),
                "data" to dataObj
            )
        ).toString()
        connection.outputStream.use { it.write(payload.toByteArray()) }

        val responseCode = connection.responseCode
        if (responseCode == 200) {
            val responseText = connection.inputStream.bufferedReader().readText()
            val parsed = json.parseToJsonElement(responseText).jsonObject
            return ApiResponse(
                ok = parsed["ok"]?.jsonPrimitive?.booleanOrNull ?: false,
                data = parsed["data"]?.jsonObject,
                error = parsed["error"]?.jsonPrimitive?.contentOrNull
            )
        } else {
            return ApiResponse(ok = false, error = "HTTP $responseCode")
        }
    }

    data class ApiResponse(
        val ok: Boolean,
        val data: JsonObject? = null,
        val error: String? = null
    )

    sealed class SyncResult {
        data class Success(val count: Int) : SyncResult()
        data class Partial(val synced: Int, val failed: Int) : SyncResult()
        data class Error(val message: String) : SyncResult()
    }
}
