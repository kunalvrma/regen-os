package com.kunalv.regenos.ai

import android.content.Context
import com.kunalv.regenos.lifelog.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URL
import javax.net.ssl.HttpsURLConnection

class GeminiParser(private val context: Context) {

    private val prefs = context.getSharedPreferences("lifelog_prefs", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    private val apiKey: String?
        get() = prefs.getString("gemini_api_key", null)

    suspend fun parseActivities(text: String): List<ParsedActivity> = withContext(Dispatchers.IO) {
        val key = apiKey
        if (key.isNullOrEmpty()) {
            // Fallback to keyword matching
            return@withContext parseWithKeywords(text)
        }

        try {
            val response = callGeminiApi(key, text)
            response.activities.map { it.toParsedActivity() }
        } catch (e: Exception) {
            // Fallback on error
            parseWithKeywords(text)
        }
    }

    private fun parseWithKeywords(text: String): List<ParsedActivity> {
        val activities = mutableListOf<ParsedActivity>()
        val parts = text.split(",").map { it.trim() }.filter { it.isNotEmpty() }

        for (part in parts) {
            val category = inferCategory(part)
            val mood = inferMood(part)
            val energy = inferEnergy(part)

            activities.add(ParsedActivity(
                activity = part,
                category = category,
                mood = mood,
                energy = energy
            ))
        }

        return activities
    }

    private fun inferCategory(text: String): String {
        val lower = text.lowercase()

        return when {
            lower.contains("code") || lower.contains("debug") || lower.contains("ship") ||
            lower.contains("pr") || lower.contains("deploy") || lower.contains("review") ||
            lower.contains("frontend") || lower.contains("backend") || lower.contains("work") -> "work"

            lower.contains("gym") || lower.contains("workout") || lower.contains("exercise") ||
            lower.contains("ran") || lower.contains("run") || lower.contains("walk") ||
            lower.contains("yoga") || lower.contains("lifted") -> "movement"

            lower.contains("call") || lower.contains("text") || lower.contains("argued") ||
            lower.contains("mom") || lower.contains("dad") || lower.contains("friend") ||
            lower.contains("shruti") || lower.contains("rahul") -> "social"

            lower.contains("ate") || lower.contains("dinner") || lower.contains("lunch") ||
            lower.contains("breakfast") || lower.contains("cooked") || lower.contains("coffee") ||
            lower.contains("tea") -> "nourish"

            lower.contains("doomscroll") || lower.contains("twitter") || lower.contains("reddit") ||
            lower.contains("youtube") || lower.contains("instagram") || lower.contains("netflix") ||
            lower.contains("watched") -> "drift"

            lower.contains("slept") || lower.contains("nap") || lower.contains("woke") ||
            lower.contains("rest") || lower.contains("relax") -> "rest"

            else -> "general"
        }
    }

    private fun inferMood(text: String): Mood? {
        val lower = text.lowercase()

        return when {
            lower.contains("argued") || lower.contains("frustrated") ||
            lower.contains("stuck") || lower.contains("failed") ||
            lower.contains("bad") -> Mood.BAD

            lower.contains("finished") || lower.contains("shipped") ||
            lower.contains("crushed") || lower.contains("great") ||
            lower.contains("good") -> Mood.GOOD

            else -> null
        }
    }

    private fun inferEnergy(text: String): Energy? {
        val lower = text.lowercase()

        return when {
            lower.contains("exhausted") || lower.contains("tired") ||
            lower.contains("drained") -> Energy.LOW

            lower.contains("energized") || lower.contains("pumped") ||
            lower.contains("crushed") -> Energy.HIGH

            else -> null
        }
    }

    private suspend fun callGeminiApi(key: String, text: String): GeminiResponse = withContext(Dispatchers.IO) {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=$key"

        val prompt = """
Parse this activity log into structured JSON. Extract each distinct activity.

Input: "$text"

Return JSON in this exact format:
{
  "activities": [
    {
      "activity": "the activity description",
      "category": "one of: work, movement, social, nourish, drift, rest, general",
      "mood": "one of: good, neutral, bad, or null if unclear",
      "energy": "one of: high, medium, low, or null if unclear"
    }
  ]
}

Rules:
- Split comma-separated activities into separate entries
- Infer category from keywords and context
- Infer mood from emotional language (argued, crushed, stuck, etc.)
- Keep activity descriptions concise
""".trimIndent()

        val connection = URL(url).openConnection() as HttpsURLConnection
        connection.requestMethod = "POST"
        connection.setRequestProperty("Content-Type", "application/json")
        connection.doOutput = true

        val payload = JsonObject(
            mapOf(
                "contents" to JsonArray(
                    listOf(
                        JsonObject(
                            mapOf(
                                "parts" to JsonArray(
                                    listOf(JsonObject(mapOf("text" to JsonPrimitive(prompt))))
                                )
                            )
                        )
                    )
                )
            )
        ).toString()

        connection.outputStream.use { it.write(payload.toByteArray()) }

        val responseCode = connection.responseCode
        if (responseCode == 200) {
            val responseText = connection.inputStream.bufferedReader().readText()
            parseGeminiResponse(responseText)
        } else {
            throw Exception("Gemini API error: $responseCode")
        }
    }

    private fun parseGeminiResponse(responseText: String): GeminiResponse {
        val doc = json.parseToJsonElement(responseText)
        val candidates = doc.jsonObject["candidates"]?.jsonArray?.get(0)?.jsonObject
        val content = candidates?.get("content")?.jsonObject
        val parts = content?.get("parts")?.jsonArray?.get(0)?.jsonObject
        val text = parts?.get("text")?.jsonPrimitive?.content ?: ""

        // Extract JSON from markdown code block if present
        val jsonText = if (text.contains("```json")) {
            text.substringAfter("```json").substringBefore("```").trim()
        } else if (text.contains("```")) {
            text.substringAfter("```").substringBefore("```").trim()
        } else {
            text.trim()
        }

        return json.decodeFromString<GeminiResponse>(jsonText)
    }

    @Serializable
    data class GeminiResponse(
        val activities: List<ParsedActivityJson>
    )

    @Serializable
    data class ParsedActivityJson(
        val activity: String,
        val category: String? = null,
        val mood: String? = null,
        val energy: String? = null
    ) {
        fun toParsedActivity(): ParsedActivity {
            return ParsedActivity(
                activity = activity,
                category = category,
                mood = mood?.uppercase()?.let { try { Mood.valueOf(it) } catch (e: Exception) { null } },
                energy = energy?.uppercase()?.let { try { Energy.valueOf(it) } catch (e: Exception) { null } }
            )
        }
    }
}
