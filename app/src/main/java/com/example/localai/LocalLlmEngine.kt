package com.example.localai

import android.content.Context
import android.net.Uri
import android.os.Build
import com.example.data.local.ChatMessageEntity
import com.example.model.LocalEngineMetrics
import com.example.model.LocalModelSpec
import com.example.model.PreferredResponseStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.nehuatl.llamacpp.LlamaAndroid
import java.io.File

class LocalLlmEngine(private val context: Context) {

  private val llama by lazy { LlamaAndroid(context.contentResolver) }
  private val engineMutex = Mutex()

  private var activeContextId: Int? = null
  @Volatile private var activeTokenListener: ((String) -> Unit)? = null

  private val _metrics = MutableStateFlow(LocalEngineMetrics())
  val metrics: StateFlow<LocalEngineMetrics> = _metrics.asStateFlow()

  suspend fun loadModel(
    spec: LocalModelSpec,
    modelFile: File,
    contextLength: Int,
    threads: Int
  ): Result<Unit> = withContext(Dispatchers.IO) {
    engineMutex.withLock {
      if (Build.SUPPORTED_64_BIT_ABIS.isEmpty()) {
        return@withLock Result.failure(
          IllegalStateException("On-device GGUF inference requires a 64-bit Android CPU (arm64-v8a or x86_64).")
        )
      }
      if (!modelFile.exists()) {
        return@withLock Result.failure(IllegalStateException("Model file not found on device."))
      }

      // Always unload previous model before loading a new one to respect device RAM
      unloadInternal()

      val fileUri = Uri.fromFile(modelFile).toString()
      val isGguf = runCatching { llama.isGGUF(Uri.fromFile(modelFile)) }.getOrDefault(false)
      if (!isGguf) {
        return@withLock Result.failure(IllegalStateException("File failed GGUF verification."))
      }

      val nThreads = threads.coerceIn(1, Runtime.getRuntime().availableProcessors().coerceAtLeast(2))
      val nCtx = contextLength.coerceIn(512, 4096)

      val params = mapOf(
        "model" to fileUri,
        "n_ctx" to nCtx,
        "n_batch" to 512,
        "n_threads" to nThreads,
        "n_gpu_layers" to 0,
        "use_mmap" to true,
        "use_mlock" to false
      )

      val resultMap = runCatching {
        llama.startEngine(params) { token ->
          activeTokenListener?.invoke(token)
        }
      }.getOrElse { err ->
        return@withLock Result.failure(IllegalStateException("Failed to initialize local engine: ${err.message}", err))
      }

      val ctxId = (resultMap?.get("contextId") as? Number)?.toInt()
        ?: return@withLock Result.failure(IllegalStateException("Local inference context failed to allocate (insufficient RAM or unsupported quant)."))

      activeContextId = ctxId
      val gpu = resultMap?.get("gpu") as? Boolean ?: false
      val reasonNoGpu = (resultMap?.get("reasonNoGPU") as? String).orEmpty()
      val estRamMb = ((modelFile.length() / (1024f * 1024f)) * 1.18f).toInt().coerceAtLeast(128)

      _metrics.value = LocalEngineMetrics(
        loadedModelId = spec.id,
        loadedModelName = spec.name,
        isGenerating = false,
        tokensPerSecond = 0f,
        estimatedRamMb = estRamMb,
        contextLength = nCtx,
        gpuAccelerated = gpu,
        backendDetail = if (gpu) "GPU Offload Active" else "CPU ($nThreads threads)${if (reasonNoGpu.isNotBlank()) " · $reasonNoGpu" else ""}"
      )
      Result.success(Unit)
    }
  }

  suspend fun generateResponse(
    companionName: String,
    companionPersonality: String,
    responseStyle: PreferredResponseStyle,
    memorySnippets: List<String>,
    history: List<ChatMessageEntity>,
    userPrompt: String,
    maxTokens: Int = 512,
    temperature: Float = 0.7f,
    onPartialText: (String) -> Unit
  ): Result<String> = withContext(Dispatchers.IO) {
    val ctxId = activeContextId
      ?: return@withContext Result.failure(IllegalStateException("No local AI model is currently loaded."))

    engineMutex.withLock {
      _metrics.value = _metrics.value.copy(isGenerating = true)
      val startedAt = System.currentTimeMillis()
      val streamed = StringBuilder()
      var lastEmitMs = 0L

      activeTokenListener = { token ->
        streamed.append(token)
        val now = System.currentTimeMillis()
        if (now - lastEmitMs >= 90L) {
          lastEmitMs = now
          onPartialText(cleanGeneratedTokens(streamed.toString()))
        }
      }

      try {
        val styleNote = when (responseStyle) {
          PreferredResponseStyle.CONCISE -> "Keep answers crisp, clear, and concise (2-4 sentences unless code/steps are requested)."
          PreferredResponseStyle.BALANCED -> "Provide clear, helpful, conversational answers with practical detail."
          PreferredResponseStyle.DETAILED -> "Give thorough, well-structured explanations with helpful examples."
        }
        val memoryBlock = if (memorySnippets.isNotEmpty()) {
          "\nRelevant user context remembered from device memory:\n" +
            memorySnippets.joinToString("\n") { "- $it" }
        } else ""

        val systemMessage = buildString {
          append("You are CUTE AI, a friendly, warm, intelligent personal Android assistant. ")
          append("Active companion persona: $companionName ($companionPersonality). ")
          append("Respond naturally in the user's language (English, Hindi in Devanagari or Hinglish). ")
          append("Explain complex topics simply, write clean code when asked, ask a brief clarifying question only when genuinely needed, and avoid robotic repetition. ")
          append(styleNote)
          append(memoryBlock)
        }

        val chatMessages = mutableListOf<Map<String, Any>>(
          mapOf("role" to "system", "content" to systemMessage)
        )
        history.takeLast(8).forEach { msg ->
          val role = if (msg.role == "assistant") "assistant" else "user"
          chatMessages += mapOf("role" to role, "content" to msg.content)
        }
        chatMessages += mapOf("role" to "user", "content" to userPrompt)

        val formattedPrompt = runCatching {
          var formatted = ""
          llama.getFormattedChat(ctxId, chatMessages, "").collect { chunk ->
            formatted = chunk
          }
          formatted
        }.getOrDefault("").ifBlank {
          buildFallbackChatPrompt(systemMessage, history.takeLast(8), userPrompt)
        }

        val completionParams = mapOf(
          "prompt" to formattedPrompt,
          "n_predict" to maxTokens.coerceIn(64, 1024),
          "temperature" to temperature.coerceIn(0.1f, 1.3f),
          "top_p" to 0.92f,
          "top_k" to 40,
          "penalty_repeat" to 1.12f,
          "emit_partial_completion" to true,
          "stop" to listOf("<end_of_turn>", "<|im_end|>", "<|end|>", "<|eot_id|>", "</s>")
        )

        val res = llama.launchCompletion(ctxId, completionParams)
        val rawText = cleanGeneratedTokens((res?.get("text") as? String).orEmpty().ifBlank { streamed.toString() })
        val elapsedSec = ((System.currentTimeMillis() - startedAt).coerceAtLeast(1L)) / 1000f
        val approxTokens = (res?.get("tokens") as? Number)?.toInt() ?: (rawText.split(Regex("\\s+")).size * 1.3f).toInt()
        val tps = if (elapsedSec > 0f) approxTokens / elapsedSec else 0f

        _metrics.value = _metrics.value.copy(
          isGenerating = false,
          tokensPerSecond = tps
        )

        if (rawText.isBlank()) {
          Result.failure(IllegalStateException("Local model returned an empty response."))
        } else {
          onPartialText(rawText)
          Result.success(rawText)
        }
      } catch (t: Throwable) {
        _metrics.value = _metrics.value.copy(isGenerating = false)
        Result.failure(t)
      } finally {
        activeTokenListener = null
      }
    }
  }

  private fun cleanGeneratedTokens(raw: String): String {
    return raw
      .replace("<end_of_turn>", "")
      .replace("<|im_end|>", "")
      .replace("<|end|>", "")
      .replace("<|eot_id|>", "")
      .replace("</s>", "")
      .trim()
  }

  suspend fun stopGeneration() {
    val ctxId = activeContextId ?: return
    runCatching { llama.stopCompletion(ctxId) }
    _metrics.value = _metrics.value.copy(isGenerating = false)
  }

  suspend fun unloadModel() = withContext(Dispatchers.IO) {
    engineMutex.withLock {
      unloadInternal()
    }
  }

  private fun unloadInternal() {
    val existing = activeContextId
    if (existing != null) {
      runCatching { llama.releaseContext(existing) }
      activeContextId = null
    }
    _metrics.value = LocalEngineMetrics()
  }

  fun isModelLoaded(): Boolean = activeContextId != null

  private fun buildFallbackChatPrompt(
    system: String,
    history: List<ChatMessageEntity>,
    userPrompt: String
  ): String = buildString {
    append("<|im_start|>system\n").append(system).append("<|im_end|>\n")
    history.forEach { msg ->
      val role = if (msg.role == "assistant") "assistant" else "user"
      append("<|im_start|>").append(role).append("\n").append(msg.content).append("<|im_end|>\n")
    }
    append("<|im_start|>user\n").append(userPrompt).append("<|im_end|>\n<|im_start|>assistant\n")
  }
}
