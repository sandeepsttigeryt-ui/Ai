package com.example.network

import com.example.data.local.ChatMessageEntity
import com.example.model.AiProviderConfig
import com.example.model.AiProviderType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class AiProviderRepository {

  private val client = OkHttpClient.Builder()
    .connectTimeout(25, TimeUnit.SECONDS)
    .readTimeout(60, TimeUnit.SECONDS)
    .writeTimeout(25, TimeUnit.SECONDS)
    .build()

  private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

  suspend fun generateReply(
    config: AiProviderConfig,
    apiKey: String,
    companionName: String,
    companionPersonality: String,
    history: List<ChatMessageEntity>,
    userPrompt: String,
    responseStyle: com.example.model.PreferredResponseStyle = com.example.model.PreferredResponseStyle.BALANCED,
    memorySnippets: List<String> = emptyList()
  ): Result<String> = withContext(Dispatchers.IO) {
    if (!config.enabled) {
      return@withContext Result.failure(IllegalStateException("${config.providerType.displayName} is disabled in AI Provider settings."))
    }
    if (apiKey.isBlank()) {
      return@withContext Result.failure(IllegalStateException("No API key configured for ${config.providerType.displayName}. Add your API key in Settings > AI Providers."))
    }

    val styleNote = when (responseStyle) {
      com.example.model.PreferredResponseStyle.CONCISE -> "Keep answers concise and to the point unless details or code are requested."
      com.example.model.PreferredResponseStyle.BALANCED -> "Provide clear, helpful, human-like responses with balanced detail."
      com.example.model.PreferredResponseStyle.DETAILED -> "Give thorough, well-structured explanations with helpful examples."
    }
    val memBlock = if (memorySnippets.isNotEmpty()) {
      "\nRelevant user context remembered on device:\n" + memorySnippets.joinToString("\n") { "- $it" }
    } else ""

    val systemPrompt = buildString {
      append("You are CUTE AI, a polished, friendly, intelligent voice-first Android assistant. ")
      append("Your active companion persona is $companionName ($companionPersonality). ")
      append("Respond clearly, accurately, and naturally in the user's language (English, Hindi, or Hinglish) ")
      append("so your answer sounds great both on screen and when spoken aloud. ")
      append("Explain complicated things simply, write clean code when requested, avoid robotic repetition, and ask clarifying questions when helpful. ")
      append(styleNote)
      append(memBlock)
    }

    return@withContext when (config.providerType) {
      AiProviderType.GEMINI -> callGemini(config, apiKey, systemPrompt, history, userPrompt)
      AiProviderType.OPENAI,
      AiProviderType.GROQ,
      AiProviderType.OPENROUTER,
      AiProviderType.CUSTOM -> callOpenAiCompatible(config, apiKey, systemPrompt, history, userPrompt)
    }
  }

  suspend fun testConnection(config: AiProviderConfig, apiKey: String): Result<String> =
    withContext(Dispatchers.IO) {
      if (apiKey.isBlank()) {
        return@withContext Result.failure(IllegalArgumentException("Please enter an API key first."))
      }
      val testPrompt = "Reply with only: CUTE AI connection verified."
      when (config.providerType) {
        AiProviderType.GEMINI -> callGemini(
          config = config.copy(maxTokens = 64),
          apiKey = apiKey,
          systemPrompt = "Verification ping.",
          history = emptyList(),
          userPrompt = testPrompt
        )
        else -> callOpenAiCompatible(
          config = config.copy(maxTokens = 64),
          apiKey = apiKey,
          systemPrompt = "Verification ping.",
          history = emptyList(),
          userPrompt = testPrompt
        )
      }
    }

  private fun callGemini(
    config: AiProviderConfig,
    apiKey: String,
    systemPrompt: String,
    history: List<ChatMessageEntity>,
    userPrompt: String
  ): Result<String> {
    val base = config.baseUrl.trimEnd('/')
    val model = config.selectedModel.trim().ifBlank { AiProviderType.GEMINI.defaultModel }
    val url = "$base/models/$model:generateContent?key=$apiKey"

    val contents = JSONArray()
    history.takeLast(10).forEach { msg ->
      val role = if (msg.role == "assistant") "model" else "user"
      contents.put(
        JSONObject().apply {
          put("role", role)
          put("parts", JSONArray().put(JSONObject().put("text", msg.content)))
        }
      )
    }
    contents.put(
      JSONObject().apply {
        put("role", "user")
        put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
      }
    )

    val bodyObj = JSONObject().apply {
      put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))))
      put("contents", contents)
      put(
        "generationConfig",
        JSONObject().apply {
          put("temperature", config.temperature.toDouble())
          put("maxOutputTokens", config.maxTokens)
        }
      )
    }

    val request = Request.Builder()
      .url(url)
      .post(bodyObj.toString().toRequestBody(jsonMediaType))
      .build()

    return executeRequest(request) { body ->
      val root = JSONObject(body)
      val candidates = root.optJSONArray("candidates")
      val first = candidates?.optJSONObject(0)
      val parts = first?.optJSONObject("content")?.optJSONArray("parts")
      val text = buildString {
        if (parts != null) {
          for (i in 0 until parts.length()) {
            append(parts.optJSONObject(i)?.optString("text").orEmpty())
          }
        }
      }.trim()
      if (text.isBlank()) {
        throw IllegalStateException("Gemini returned an empty response.")
      }
      text
    }
  }

  private fun callOpenAiCompatible(
    config: AiProviderConfig,
    apiKey: String,
    systemPrompt: String,
    history: List<ChatMessageEntity>,
    userPrompt: String
  ): Result<String> {
    val base = config.baseUrl.trimEnd('/')
    val url = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"

    val messages = JSONArray().apply {
      put(JSONObject().put("role", "system").put("content", systemPrompt))
      history.takeLast(10).forEach { msg ->
        val role = if (msg.role == "assistant") "assistant" else "user"
        put(JSONObject().put("role", role).put("content", msg.content))
      }
      put(JSONObject().put("role", "user").put("content", userPrompt))
    }

    val bodyObj = JSONObject().apply {
      put("model", config.selectedModel.trim().ifBlank { config.providerType.defaultModel })
      put("messages", messages)
      put("max_tokens", config.maxTokens)
      if (config.providerType.supportsTemperature) {
        put("temperature", config.temperature.toDouble())
      }
    }

    val requestBuilder = Request.Builder()
      .url(url)
      .addHeader("Authorization", "Bearer $apiKey")
      .addHeader("Content-Type", "application/json")
      .post(bodyObj.toString().toRequestBody(jsonMediaType))

    if (config.providerType == AiProviderType.OPENROUTER) {
      requestBuilder.addHeader("HTTP-Referer", "https://cuteai.android.app")
      requestBuilder.addHeader("X-Title", "CUTE AI")
    }

    return executeRequest(requestBuilder.build()) { body ->
      val root = JSONObject(body)
      val choices = root.optJSONArray("choices")
      val content = choices?.optJSONObject(0)?.optJSONObject("message")?.optString("content").orEmpty().trim()
      if (content.isBlank()) {
        throw IllegalStateException("${config.providerType.displayName} returned an empty response.")
      }
      content
    }
  }

  private fun executeRequest(request: Request, parseSuccess: (String) -> String): Result<String> {
    return try {
      client.newCall(request).execute().use { resp ->
        val raw = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          val apiMsg = runCatching {
            val err = JSONObject(raw).optJSONObject("error")
            err?.optString("message")?.takeIf { it.isNotBlank() } ?: raw.take(240)
          }.getOrDefault(raw.take(240))
          return Result.failure(IllegalStateException("HTTP ${resp.code}: ${apiMsg.ifBlank { resp.message }}"))
        }
        Result.success(parseSuccess(raw))
      }
    } catch (t: Throwable) {
      Result.failure(t)
    }
  }
}
