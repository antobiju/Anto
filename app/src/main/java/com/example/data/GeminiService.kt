package com.example.data

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

object GeminiService {
    private const val TAG = "GeminiService"
    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private const val MODEL_NAME = "gemini-3.5-flash"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"

    // High performance model call
    suspend fun generateStoryboard(promptIdea: String): StoryboardGenerationResult = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.e(TAG, "API Key is placeholder. Please configure GEMINI_API_KEY inside the Secrets panel.")
            return@withContext StoryboardGenerationResult.Error("API Key is not configured. Please add GEMINI_API_KEY inside the Secrets panel in AI Studio.")
        }

        val systemInstruction = """
            You are an expert film director, screenwriter, and cinematographer. 
            Given a short film concept or idea, expand it and break it down into exactly 5 logical, sequential storyboard scenes for an animatic.
            Provide details for:
            - dialogue: what is spoken in the frame (if any)
            - description: visual details of the frame (who/what is in screen, composition, lighting)
            - shotType: "Close-Up", "Extreme Close-Up", "Medium Shot", "Wide Shot", "Extreme Wide Shot", or "Over-the-shoulder"
            - cameraMovement: "Static", "Pan", "Tilt", "Zoom", "Dolly", or "Handheld"
            - durationMs: the length of the scene in milliseconds (e.g. 2000, 3000, 4000)
            - transitionType: "Cut", "Fade", or "Cross Dissolve"
            - audioPreset: Choose one fitting ambient mood: "Silence", "Windy Soundscape", "Eerie Tension", "Action Pulse", "Cinematic Pad", "Deep Water Hum", "Dramatic Strings"

            Your output must be a standard JSON array of 5 scene objects containing these keys: "dialogue", "description", "shotType", "cameraMovement", "durationMs", "transitionType", "audioPreset".
            Return ONLY the raw JSON array. DO NOT wrap in markdown screen ```json or text. Start directly with [ and end with ].
        """.trimIndent()

        val url = "$BASE_URL/$MODEL_NAME:generateContent?key=$apiKey"

        val jsonRequest = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", "Expand this concept: '$promptIdea'")
                        })
                    })
                })
            })
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().apply {
                    put(JSONObject().apply {
                        put("text", systemInstruction)
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("responseMimeType", "application/json")
                put("temperature", 0.7)
            })
        }

        val requestBody = jsonRequest.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()

        try {
            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""
            if (!response.isSuccessful) {
                Log.e(TAG, "Failed response: code=${response.code}, body=$responseBody")
                return@withContext StoryboardGenerationResult.Error("API call failed with code ${response.code}")
            }

            Log.d(TAG, "Raw response of model: $responseBody")
            val candidates = JSONObject(responseBody).getJSONArray("candidates")
            val textRaw = candidates.getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")

            val jsonText = trimJson(textRaw)
            val jsonArray = JSONArray(jsonText)
            val generatedFrames = mutableListOf<GeneratedSceneFrame>()

            for (i in 0 until jsonArray.length()) {
                val item = jsonArray.getJSONObject(i)
                generatedFrames.add(
                    GeneratedSceneFrame(
                        dialogue = item.optString("dialogue", ""),
                        description = item.optString("description", "No description provided"),
                        shotType = item.optString("shotType", "Medium Shot"),
                        cameraMovement = item.optString("cameraMovement", "Static"),
                        durationMs = item.optLong("durationMs", 2500L),
                        transitionType = item.optString("transitionType", "Cut"),
                        audioPreset = item.optString("audioPreset", "Silence")
                    )
                )
            }

            StoryboardGenerationResult.Success(generatedFrames)
        } catch (e: Exception) {
            Log.e(TAG, "Error generating content", e)
            StoryboardGenerationResult.Error("Error: ${e.localizedMessage}")
        }
    }

    private fun trimJson(text: String): String {
        var trimmed = text.trim()
        if (trimmed.startsWith("```json")) {
            trimmed = trimmed.substring(7)
        } else if (trimmed.startsWith("```")) {
            trimmed = trimmed.substring(3)
        }
        if (trimmed.endsWith("```")) {
            trimmed = trimmed.substring(0, trimmed.length - 3)
        }
        return trimmed.trim()
    }
}

data class GeneratedSceneFrame(
    val dialogue: String,
    val description: String,
    val shotType: String,
    val cameraMovement: String,
    val durationMs: Long,
    val transitionType: String,
    val audioPreset: String
)

sealed class StoryboardGenerationResult {
    data class Success(val frames: List<GeneratedSceneFrame>) : StoryboardGenerationResult()
    data class Error(val message: String) : StoryboardGenerationResult()
}
