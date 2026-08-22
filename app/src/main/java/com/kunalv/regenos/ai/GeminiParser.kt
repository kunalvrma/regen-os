package com.kunalv.regenos.ai

import android.content.Context
import com.kunalv.regenos.lifelog.data.sync.SecureConfigStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URL
import javax.net.ssl.HttpsURLConnection

@Serializable
data class GeminiRequest(
    val contents: List<Content>,
    val systemInstruction: Content? = null
) {
    @Serializable
    data class Content(val parts: List<Part>)
    
    @Serializable
    data class Part(val text: String)
}

@Serializable
data class GeminiResponse(
    val candidates: List<Candidate>
) {
    @Serializable
    data class Candidate(val content: Content)
    
    @Serializable
    data class Content(val parts: List<Part>)
    
    @Serializable
    data class Part(val text: String)
}

class GeminiParser(context: Context) {
    private val json = Json { ignoreUnknownKeys = true }
    private val secureStore = SecureConfigStore(context)

    // Returns a Pair: Pair(aiSummaryJson, mirrorToast)
    suspend fun generateSummary(prompt: String): Pair<String?, String?> = withContext(Dispatchers.IO) {
        val apiKey = secureStore.geminiApiKeyFlow.first()
        if (apiKey.isBlank()) return@withContext Pair(null, null)

        try {
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=$apiKey")
            val connection = url.openConnection() as HttpsURLConnection
            connection.requestMethod = "POST"
            connection.setRequestProperty("Content-Type", "application/json")
            connection.doOutput = true
            
            // Format output as JSON with two fields
            val systemPrompt = "Analyze the provided day log. Return ONLY raw JSON with exactly two keys: 'summary' (a concise statistical breakdown) and 'mirror' (a brutal 1-sentence tough-love reflection). Do not use markdown."

            val request = GeminiRequest(
                contents = listOf(
                    GeminiRequest.Content(parts = listOf(GeminiRequest.Part(text = prompt)))
                ),
                systemInstruction = GeminiRequest.Content(parts = listOf(GeminiRequest.Part(text = systemPrompt)))
            )
            
            val payload = json.encodeToString(request)
            connection.outputStream.use { it.write(payload.toByteArray()) }

            if (connection.responseCode == 200) {
                val responseText = connection.inputStream.bufferedReader().readText()
                val response = json.decodeFromString<GeminiResponse>(responseText)
                val text = response.candidates.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: ""
                
                // Parse the JSON output from Gemini
                val resultJson = Json.parseToJsonElement(text.replace("```json", "").replace("```", "")).jsonObject
                val summary = resultJson["summary"]?.jsonPrimitive?.content
                val mirror = resultJson["mirror"]?.jsonPrimitive?.content
                Pair(summary, mirror)
            } else {
                Pair(null, null)
            }
        } catch (_: Exception) {
            Pair(null, null)
        }
    }
}

