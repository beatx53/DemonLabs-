package com.example.data.network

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
import java.util.concurrent.TimeUnit

object GeminiClient {
    private const val TAG = "GeminiClient"
    private const val MODEL_NAME = "gemini-3.5-flash"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL_NAME:generateContent"

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val mediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun generateContent(
        prompt: String,
        systemInstruction: String? = null
    ): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.e(TAG, "Gemini API Key is placeholder or empty.")
            return@withContext "API_KEY_ERROR"
        }

        try {
            // Build the JSON request body manually using org.json
            val requestJson = JSONObject()
            
            // contents array
            val contentsArray = JSONArray()
            val contentObj = JSONObject()
            val partsArray = JSONArray()
            val partObj = JSONObject()
            partObj.put("text", prompt)
            partsArray.put(partObj)
            contentObj.put("parts", partsArray)
            contentsArray.put(contentObj)
            requestJson.put("contents", contentsArray)

            // systemInstruction
            if (systemInstruction != null) {
                val sysInstObj = JSONObject()
                val sysPartsArray = JSONArray()
                val sysPartObj = JSONObject()
                sysPartObj.put("text", systemInstruction)
                sysPartsArray.put(sysPartObj)
                sysInstObj.put("parts", sysPartsArray)
                requestJson.put("systemInstruction", sysInstObj)
            }

            // generationConfig
            val generationConfig = JSONObject()
            generationConfig.put("temperature", 0.5)
            requestJson.put("generationConfig", generationConfig)

            val requestBodyString = requestJson.toString()
            Log.d(TAG, "Request payload: $requestBodyString")

            val url = "$BASE_URL?key=$apiKey"
            val request = Request.Builder()
                .url(url)
                .post(requestBodyString.toRequestBody(mediaType))
                .header("Content-Type", "application/json")
                .build()

            val response = client.newCall(request).execute()
            val responseBodyString = response.body?.string() ?: ""
            Log.d(TAG, "Response code: ${response.code}, body: $responseBodyString")

            if (response.isSuccessful && responseBodyString.isNotEmpty()) {
                val responseJson = JSONObject(responseBodyString)
                val candidates = responseJson.optJSONArray("candidates")
                if (candidates != null && candidates.length() > 0) {
                    val candidate = candidates.getJSONObject(0)
                    val content = candidate.optJSONObject("content")
                    if (content != null) {
                        val parts = content.optJSONArray("parts")
                        if (parts != null && parts.length() > 0) {
                            return@withContext parts.getJSONObject(0).optString("text", "No response text")
                        }
                    }
                }
            }
            return@withContext "ERROR: Server returned code ${response.code}"
        } catch (e: Exception) {
            Log.e(TAG, "Error generating content: ", e)
            return@withContext "ERROR: ${e.localizedMessage ?: "Unknown network error"}"
        }
    }

    /**
     * Parse natural language command to structured data using Gemini
     */
    suspend fun parseCommand(commandText: String): CommandParseResult = withContext(Dispatchers.IO) {
        val systemInstruction = """
            You are J.A.R.V.I.S., an advanced AI assistant. Your task is to analyze the user's spoken command and classify it into one of three intents:
            1. "SAVE_MEM" -> The user wants J.A.R.V.I.S. to note/remember a fact, a reminder, or details about an event.
            2. "GET_MEM" -> The user is asking J.A.R.V.I.S. to recall/remember something previously saved.
            3. "AUTO" -> The user wants to schedule an automated action (WhatsApp message, SMS, or phone call).
            4. "CHAT" -> General chat or simple commands that do not fall in the above categories.
            
            Return a strictly formatted JSON string with the following keys. Do NOT include markdown tags like ```json inside the text, just return raw JSON:
            {
               "intent": "SAVE_MEM" | "GET_MEM" | "AUTO" | "CHAT",
               "subject": "The main keyword or fact described (e.g. locker key, laptop charger, project meeting)",
               "summary": "Brief structured point to save or use for search",
               "automationType": "WHATSAPP" | "SMS" | "CALL" | "NONE",
               "recipientName": "Name of recipient (specifically for WHATSAPP/SMS/CALL)",
               "recipientPhone": "Phone number, default is empty string if none provided",
               "messageText": "Text of the SMS/WhatsApp message, default empty",
               "relativeMinutes": 5 // Number of minutes in future to trigger. If they say 8 PM and currently is 7 PM, it is 60. Parse time references from context relative, or return 0 if immediate or unspecified.
            }
        """.trimIndent()

        val prompt = "User command: \"$commandText\""
        val rawResponse = generateContent(prompt, systemInstruction)
        
        if (rawResponse.startsWith("ERROR") || rawResponse.startsWith("API_KEY_ERROR")) {
            // Fallback parsing offline (without API key)
            return@withContext fallbackParseOffline(commandText)
        }

        try {
            // Clean up backticks in case Gemini returned markdown json block
            val cleanJsonStr = rawResponse.replace("```json", "").replace("```", "").trim()
            val json = JSONObject(cleanJsonStr)
            
            val intent = json.optString("intent", "CHAT")
            val subject = json.optString("subject", "")
            val summary = json.optString("summary", commandText)
            val automationType = json.optString("automationType", "NONE")
            val recipientName = json.optString("recipientName", "")
            val recipientPhone = json.optString("recipientPhone", "")
            val messageText = json.optString("messageText", "")
            val relativeMinutes = json.optInt("relativeMinutes", 0)

            CommandParseResult(
                intent = intent,
                subject = subject,
                summary = summary,
                automationType = automationType,
                recipientName = recipientName,
                recipientPhone = recipientPhone,
                messageText = messageText,
                relativeMinutes = relativeMinutes,
                isParsedByAi = true,
                rawResponse = cleanJsonStr
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed parsing JSON response: $rawResponse", e)
            fallbackParseOffline(commandText)
        }
    }

    /**
     * Fallback offline heuristic parser if Gemini API key is missing or calls fail.
     */
    private fun fallbackParseOffline(command: String): CommandParseResult {
        val lower = command.lowercase()
        return when {
            // Memory storage rules
            lower.contains("note down") || lower.contains("remember") || lower.contains("save") || lower.contains("memorize") -> {
                val cleaned = command.replace("note down that", "", ignoreCase = true)
                    .replace("remember that", "", ignoreCase = true)
                    .replace("remember", "", ignoreCase = true)
                    .replace("save that", "", ignoreCase = true)
                    .trim()
                
                val subject = when {
                    lower.contains("locker key") -> "locker key"
                    lower.contains("charger") -> "charger"
                    lower.contains("meeting") -> "meeting"
                    else -> "general fact"
                }
                CommandParseResult(
                    intent = "SAVE_MEM",
                    subject = subject,
                    summary = cleaned,
                    automationType = "NONE",
                    recipientName = "",
                    recipientPhone = "",
                    messageText = "",
                    relativeMinutes = 0,
                    isParsedByAi = false,
                    rawResponse = "Offline simple parse"
                )
            }
            // Memory retrieval rules
            lower.contains("where is") || lower.contains("what is") || lower.contains("recall") || lower.contains("ask neco") || lower.contains("do you remember") -> {
                val item = when {
                    lower.contains("locker key") -> "locker key"
                    lower.contains("charger") -> "charger"
                    lower.contains("meeting") -> "meeting"
                    else -> ""
                }
                CommandParseResult(
                    intent = "GET_MEM",
                    subject = item,
                    summary = command,
                    automationType = "NONE",
                    recipientName = "",
                    recipientPhone = "",
                    messageText = "",
                    relativeMinutes = 0,
                    isParsedByAi = false,
                    rawResponse = "Offline simple parse"
                )
            }
            // Scheduled automation rules
            lower.contains("schedule") || lower.contains("whatsapp") || lower.contains("sms") || lower.contains("message") || lower.contains("call") -> {
                val actionType = when {
                    lower.contains("whatsapp") -> "WHATSAPP"
                    lower.contains("sms") || lower.contains("text") -> "SMS"
                    lower.contains("call") || lower.contains("phone") -> "CALL"
                    else -> "SMS"
                }
                // Try extracting message
                var nameText = "Amma"
                if (lower.contains("to ")) {
                    val index = lower.indexOf("to ")
                    val parts = lower.substring(index + 3).split(" ")
                    if (parts.isNotEmpty()) nameText = parts[0].capitalize()
                }
                
                var msgText = "Good Night"
                if (lower.contains("saying")) {
                    val index = lower.indexOf("saying")
                    msgText = command.substring(index + 6).replace("\"", "").trim()
                }

                // Relative minutes guess: e.g. "at 8 PM" or "in 5 minutes"
                val relative = if (lower.contains("minutes") || lower.contains("min")) {
                    val match = Regex("\\d+").find(lower)
                    match?.value?.toIntOrNull() ?: 5
                } else {
                    1 // 1 minute from now default
                }

                CommandParseResult(
                    intent = "AUTO",
                    subject = "Automation timer",
                    summary = command,
                    automationType = actionType,
                    recipientName = nameText,
                    recipientPhone = "0771234567", // Safe default mock phone
                    messageText = msgText,
                    relativeMinutes = relative,
                    isParsedByAi = false,
                    rawResponse = "Offline simple parse"
                )
            }
            else -> {
                CommandParseResult(
                    intent = "CHAT",
                    subject = "General conversation",
                    summary = command,
                    automationType = "NONE",
                    recipientName = "",
                    recipientPhone = "",
                    messageText = "",
                    relativeMinutes = 0,
                    isParsedByAi = false,
                    rawResponse = "Offline CHAT parse"
                )
            }
        }
    }
}

data class CommandParseResult(
    val intent: String, // SAVE_MEM, GET_MEM, AUTO, CHAT
    val subject: String,
    val summary: String,
    val automationType: String, // WHATSAPP, SMS, CALL, NONE
    val recipientName: String,
    val recipientPhone: String,
    val messageText: String,
    val relativeMinutes: Int,
    val isParsedByAi: Boolean,
    val rawResponse: String
)
