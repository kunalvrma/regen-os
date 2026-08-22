package com.kunalv.regenos.lifelog.data.remote

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL
import javax.net.ssl.HttpsURLConnection

class SheetsSyncService {
    private val json = Json { ignoreUnknownKeys = true }

    fun syncWithAppsScript(
        url: String,
        authToken: String,
        deviceLastSync: Long,
        dirtyDays: List<DayDto>,
        dirtyEntries: List<EntryDto>
    ): SyncResponse {
        val request = SyncRequest(
            deviceLastSync = deviceLastSync,
            authToken = authToken,
            days = dirtyDays,
            entries = dirtyEntries
        )
        val payload = json.encodeToString(request)
        
        var currentUrl = url
        var redirects = 0
        
        while (redirects < 5) {
            val connection = URL(currentUrl).openConnection() as HttpsURLConnection
            connection.requestMethod = "POST"
            connection.setRequestProperty("Content-Type", "application/json")
            connection.instanceFollowRedirects = false
            connection.doOutput = true

            connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }

            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_OK) {
                val responseText = connection.inputStream.bufferedReader().readText()
                return try {
                    json.decodeFromString<SyncResponse>(responseText)
                } catch (e: Exception) {
                    SyncResponse(ok = false, error = "Parse error: ${e.message}")
                }
            } else if (responseCode == HttpURLConnection.HTTP_MOVED_TEMP || 
                       responseCode == HttpURLConnection.HTTP_MOVED_PERM || 
                       responseCode == 307 || 
                       responseCode == 308) {
                val location = connection.getHeaderField("Location")
                if (location.isNullOrEmpty()) {
                    return SyncResponse(ok = false, error = "Redirect without Location header")
                }
                currentUrl = location
                redirects++
            } else {
                return SyncResponse(ok = false, error = "HTTP $responseCode")
            }
        }
        return SyncResponse(ok = false, error = "Too many redirects")
    }
}
