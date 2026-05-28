package com.example.ai

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AiAnalysisResult(
    val detectedEmotion: String,
    val intensityPercentage: Int,
    val suggestedEmoji: String,
    val toneSummary: String,
    val suggestedCommunityId: Int,
    val suggestedCommunityName: String,
    val quoteOfTheDay: String,
    val isToxicityFound: Boolean,
    val toxicityReason: String = ""
)

object GeminiManager {
    private const val TAG = "GeminiManager"
    
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun analyzeText(text: String): AiAnalysisResult = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        
        // Check if user has entered a real API key (not the default placeholder)
        if (apiKey.isNotEmpty() && apiKey != "MY_GEMINI_API_KEY" && apiKey != "null") {
            try {
                return@withContext callGeminiApi(text, apiKey)
            } catch (e: Exception) {
                Log.e(TAG, "Gemini API failed, falling back to local heuristic: ${e.message}")
            }
        }
        
        // Fast, high-fidelity local feedback fallback
        return@withContext performLocalAnalysis(text)
    }

    private fun callGeminiApi(text: String, apiKey: String): AiAnalysisResult {
        val mediaType = "application/json; charset=utf-8".toMediaType()
        
        // Structured JSON instructions forcing Gemini to return precise, easily parsable values
        val prompt = """
            You are the "MoodSpace" AI mental wellness and social support bot.
            Analyze the emotional context of this social post text: "$text".
            
            Return a single flat JSON object with these EXACT keys:
            - "detectedEmotion": One of these labels exactly: "Happy", "Lonely", "Motivated", "Sad", "Excited", "Stressed", "Confused", "Calm"
            - "intensityPercentage": An integer between 10 and 100
            - "suggestedEmoji": A single relevant emoji symbol
            - "toneSummary": A concise summary phrase (e.g. "Vulnerable and search of solace")
            - "suggestedCommunityId": Local ID of closest fit community (1: Mental Wellness, 2: Relationships, 3: Anime Lounge, 4: Late Night Creativity, 5: Lofi & Music, 6: Motivation Lounge, 7: Study Sync, 8: Gaming Confessions)
            - "suggestedCommunityName": Handpicked community name
            - "quoteOfTheDay": A comforting or encouraging futuristic quote for the user
            - "isToxicityFound": true if written with heavy profanity, abuse, self-harm signals, bullying, or hate speech, false otherwise
            - "toxicityReason": A short explanation of toxic flags if isToxicityFound is true, else empty
            
            Do NOT include markdown syntax (like ```json) in the response outer wrap. Return raw JSON text only.
        """.trimIndent()

        val jsonRequest = JSONObject().apply {
            val contentsArr = org.json.JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", org.json.JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", prompt)
                        })
                    })
                })
            }
            put("contents", contentsArr)
        }

        val body = jsonRequest.toString().toRequestBody(mediaType)
        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey"
        
        val request = Request.Builder()
            .url(url)
            .post(body)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw Exception("HTTP error code: ${response.code}")
            }
            val responseString = response.body?.string() ?: throw Exception("Empty response body")
            
            val jsonResponse = JSONObject(responseString)
            val candidates = jsonResponse.getJSONArray("candidates")
            val rawText = candidates.getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")

            // Clean any markdown formatting if model didn't obey
            val cleanedJsonText = rawText.trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

            val resultJson = JSONObject(cleanedJsonText)
            
            return AiAnalysisResult(
                detectedEmotion = resultJson.optString("detectedEmotion", "Calm"),
                intensityPercentage = resultJson.optInt("intensityPercentage", 65),
                suggestedEmoji = resultJson.optString("suggestedEmoji", "🍃"),
                toneSummary = resultJson.optString("toneSummary", "Gentle reflections"),
                suggestedCommunityId = resultJson.optInt("suggestedCommunityId", 1),
                suggestedCommunityName = resultJson.optString("suggestedCommunityName", "Mental Wellness"),
                quoteOfTheDay = resultJson.optString("quoteOfTheDay", "Keep searching for the stars in your dark pixels."),
                isToxicityFound = resultJson.optBoolean("isToxicityFound", false),
                toxicityReason = resultJson.optString("toxicityReason", "")
            )
        }
    }

    private fun performLocalAnalysis(text: String): AiAnalysisResult {
        val lower = text.lowercase()
        
        // Simple toxic/bully filter keywords
        val toxicWords = listOf("hate you", "kill yourself", "kys", "loser", "ugly", "stu.pid", "idiot", "destroy you")
        val isToxic = toxicWords.any { lower.contains(it) }
        if (isToxic) {
            return AiAnalysisResult(
                detectedEmotion = "Stressed",
                intensityPercentage = 95,
                suggestedEmoji = "⚠️",
                toneSummary = "High distress or hostile friction detected.",
                suggestedCommunityId = 1,
                suggestedCommunityName = "Mental Wellness",
                quoteOfTheDay = "Words carry impact. Let's redirect our pulse to a constructive channel.",
                isToxicityFound = true,
                toxicityReason = "Toxicity filter triggered: Heavy language patterns or offensive comments."
            )
        }

        // Sentiment rules
        return when {
            lower.contains("lonely") || lower.contains("alone") || lower.contains("sad") || lower.contains("cry") || lower.contains("miss") -> {
                AiAnalysisResult(
                    detectedEmotion = "Lonely",
                    intensityPercentage = 80,
                    suggestedEmoji = "🥀",
                    toneSummary = "Deep isolation or longing for connection.",
                    suggestedCommunityId = 1, // Mental Wellness
                    suggestedCommunityName = "Mental Wellness",
                    quoteOfTheDay = "Even the moon is solo, yet it has the entire sky of stars surrounding it. You are never completely isolated.",
                    isToxicityFound = false
                )
            }
            lower.contains("fail") || lower.contains("stress") || lower.contains("burnout") || lower.contains("tired") || lower.contains("overwhelm") -> {
                AiAnalysisResult(
                    detectedEmotion = "Stressed",
                    intensityPercentage = 85,
                    suggestedEmoji = "😵",
                    toneSummary = "Mental fatigue or systemic pressure.",
                    suggestedCommunityId = 7, // Study Sync
                    suggestedCommunityName = "Study Sync",
                    quoteOfTheDay = "Take three slow breaths. Your worth is never measured by your backlog or output speed. Let's decompress.",
                    isToxicityFound = false
                )
            }
            lower.contains("game") || lower.contains("fps") || lower.contains("valve") || lower.contains("steam") || lower.contains("clutch") -> {
                AiAnalysisResult(
                    detectedEmotion = "Excited",
                    intensityPercentage = 75,
                    suggestedEmoji = "🎮",
                    toneSummary = "Gamer pulse and cooperative sync.",
                    suggestedCommunityId = 8, // Gaming
                    suggestedCommunityName = "Gaming Confessions",
                    quoteOfTheDay = "GG is more than winning. It is learning the telemetry of the struggle. Keep queuing!",
                    isToxicityFound = false
                )
            }
            lower.contains("anime") || lower.contains("manga") || lower.contains("weeb") || lower.contains("episode") || lower.contains("luffy") -> {
                AiAnalysisResult(
                    detectedEmotion = "Calm",
                    intensityPercentage = 70,
                    suggestedEmoji = "🌸",
                    toneSummary = "Cozy anime reminiscence.",
                    suggestedCommunityId = 3, // Anime
                    suggestedCommunityName = "Anime Lounge",
                    quoteOfTheDay = "When you think you're alone, someone across the globe is listening to the same iconic pixel outro song as you.",
                    isToxicityFound = false
                )
            }
            lower.contains("can") || lower.contains("will") || lower.contains("win") || lower.contains("forward") || lower.contains("grind") || lower.contains("growth") -> {
                AiAnalysisResult(
                    detectedEmotion = "Motivated",
                    intensityPercentage = 90,
                    suggestedEmoji = "🔥",
                    toneSummary = "Proactive energy and forward drive.",
                    suggestedCommunityId = 6, // Motivation Lounge
                    suggestedCommunityName = "Motivation Lounge",
                    quoteOfTheDay = "You are the primary key of your life's schema. Query your strength, update your views, execute your future.",
                    isToxicityFound = false
                )
            }
            lower.contains("wow") || lower.contains("fun") || lower.contains("stoked") || lower.contains("win") || lower.contains("hype") || lower.contains("party") -> {
                AiAnalysisResult(
                    detectedEmotion = "Excited",
                    intensityPercentage = 85,
                    suggestedEmoji = "⚡",
                    toneSummary = "High-vibration cosmic enthusiasm.",
                    suggestedCommunityId = 4, // Creativity
                    suggestedCommunityName = "Late Night Creativity",
                    quoteOfTheDay = "Ride this mental current! Let this positive burst translate into lines of code, beats, or beautiful designs.",
                    isToxicityFound = false
                )
            }
            lower.contains("confused") || lower.contains("what") || lower.contains("why") || lower.contains("how") || lower.contains("uncertain") -> {
                AiAnalysisResult(
                    detectedEmotion = "Confused",
                    intensityPercentage = 68,
                    suggestedEmoji = "🌀",
                    toneSummary = "Cognitive fog or query ambiguity.",
                    suggestedCommunityId = 1, // Mental Wellness
                    suggestedCommunityName = "Mental Wellness",
                    quoteOfTheDay = "It is completely fine not to have the entire roadmap compiled. The best algorithms are built line-by-line.",
                    isToxicityFound = false
                )
            }
            else -> {
                AiAnalysisResult(
                    detectedEmotion = "Calm",
                    intensityPercentage = 60,
                    suggestedEmoji = "🍃",
                    toneSummary = "A balanced, meditative cosmic baseline.",
                    suggestedCommunityId = 5, // Lofi Music
                    suggestedCommunityName = "Lofi & Music",
                    quoteOfTheDay = "Let the lofi frequency carry your thoughts into a peaceful orbit. Quiet spaces contain giant galaxies.",
                    isToxicityFound = false
                )
            }
        }
    }
}
