package com.example.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.core.content.ContextCompat
import com.example.model.AiCoreState
import com.example.model.VoiceLanguageOption
import com.example.service.AssistantRuntimeBus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import kotlin.math.abs

data class TtsVoiceInfo(
  val name: String,
  val label: String,
  val languageTag: String,
  val isOfflineReady: Boolean
)

data class VoiceUiState(
  val ttsReady: Boolean = false,
  val ttsError: String? = null,
  val sttAvailable: Boolean = true,
  val isListening: Boolean = false,
  val isWakeModeActive: Boolean = false,
  val isSpeaking: Boolean = false,
  val isPaused: Boolean = false,
  val partialTranscript: String = "",
  val lastError: String? = null,
  val lastSpokenText: String = "",
  val availableVoices: List<String> = emptyList(),
  val voiceMeta: List<TtsVoiceInfo> = emptyList(),
  val hindiTtsReady: Boolean = false,
  val preferOfflineStt: Boolean = false,
  val onDeviceSttSupported: Boolean = false
)

class VoiceManager(private val context: Context) : TextToSpeech.OnInitListener {

  private val mainHandler = Handler(Looper.getMainLooper())
  private var tts: TextToSpeech? = null
  private var speechRecognizer: SpeechRecognizer? = null

  private val _state = MutableStateFlow(
    VoiceUiState(
      sttAvailable = SpeechRecognizer.isRecognitionAvailable(context),
      onDeviceSttSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(context) }.getOrDefault(false)
    )
  )
  val state: StateFlow<VoiceUiState> = _state.asStateFlow()

  private var speechQueueSentences: List<String> = emptyList()
  private var currentSentenceIndex: Int = 0
  private var activeRate: Float = 1.0f
  private var activePitch: Float = 1.0f
  private var activeVoiceName: String = ""
  private var activeLanguage: VoiceLanguageOption = VoiceLanguageOption.AUTO
  private var preferOfflineSpeech: Boolean = false

  private var wakeModeEnabled = false
  private var wakePhrase = "Hey Cute"
  private var wakeSensitivity = 0.7f
  private var wakeDelayMs = 600L
  private var onFinalQueryCallback: ((String) -> Unit)? = null
  private var onWakeDetectedCallback: ((String) -> Unit)? = null

  init {
    tts = TextToSpeech(context.applicationContext, this)
  }

  override fun onInit(status: Int) {
    if (status == TextToSpeech.SUCCESS) {
      val engine = tts ?: return
      engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String?) {
          _state.value = _state.value.copy(isSpeaking = true, isPaused = false)
          AssistantRuntimeBus.setCoreState(AiCoreState.SPEAKING)
          AssistantRuntimeBus.setVoiceAmplitude(0.65f)
        }

        override fun onDone(utteranceId: String?) {
          mainHandler.post {
            if (currentSentenceIndex + 1 < speechQueueSentences.size && !_state.value.isPaused) {
              currentSentenceIndex++
              speakCurrentSentence()
            } else if (!_state.value.isPaused) {
              _state.value = _state.value.copy(isSpeaking = false, isPaused = false)
              AssistantRuntimeBus.setVoiceAmplitude(0f)
              if (wakeModeEnabled && !AssistantRuntimeBus.isWakeListening.value) {
                startWakeListeningInternal()
              } else {
                AssistantRuntimeBus.setCoreState(AiCoreState.IDLE)
              }
            }
          }
        }

        @Deprecated("Deprecated in Java")
        override fun onError(utteranceId: String?) {
          mainHandler.post {
            _state.value = _state.value.copy(
              isSpeaking = false,
              isPaused = false,
              ttsError = "Speech playback encountered an error."
            )
            AssistantRuntimeBus.setVoiceAmplitude(0f)
            AssistantRuntimeBus.setCoreState(AiCoreState.ERROR)
          }
        }
      })

      val allVoices = runCatching {
        engine.voices.orEmpty()
          .filter { v ->
            val lang = v.locale.language.lowercase()
            lang == "hi" || lang == "en"
          }
          .sortedWith(compareBy({ it.isNetworkConnectionRequired }, { it.locale.language }, { it.name }))
      }.getOrDefault(emptyList())

      val voiceMeta = allVoices.take(40).map { v ->
        val offlineTag = if (!v.isNetworkConnectionRequired) "Offline" else "Online"
        val genderTag = when {
          v.name.contains("female", true) || v.name.contains("-f-", true) || v.name.contains("sfg", true) -> "Female"
          v.name.contains("male", true) || v.name.contains("-m-", true) -> "Male"
          else -> v.locale.displayLanguage
        }
        TtsVoiceInfo(
          name = v.name,
          label = "${v.locale.toLanguageTag()} · $genderTag ($offlineTag)",
          languageTag = v.locale.toLanguageTag(),
          isOfflineReady = !v.isNetworkConnectionRequired
        )
      }

      val hindiAvailable = runCatching {
        val res = engine.isLanguageAvailable(Locale("hi", "IN"))
        res >= TextToSpeech.LANG_AVAILABLE
      }.getOrDefault(false)

      _state.value = _state.value.copy(
        ttsReady = true,
        ttsError = null,
        availableVoices = voiceMeta.map { it.name },
        voiceMeta = voiceMeta,
        hindiTtsReady = hindiAvailable
      )
    } else {
      _state.value = _state.value.copy(
        ttsReady = false,
        ttsError = "Android TextToSpeech service is unavailable on this device."
      )
    }
  }

  fun updateVoiceConfig(
    language: VoiceLanguageOption,
    voiceName: String,
    rate: Float,
    pitch: Float,
    wakeEnabled: Boolean,
    wakeWord: String,
    sensitivity: Float,
    preferOffline: Boolean = false,
    lowPowerWake: Boolean = true
  ) {
    activeLanguage = language
    activeVoiceName = voiceName
    activeRate = rate.coerceIn(0.5f, 2.0f)
    activePitch = pitch.coerceIn(0.5f, 2.0f)
    wakePhrase = wakeWord.ifBlank { "Hey Cute" }
    wakeSensitivity = sensitivity.coerceIn(0.2f, 1.0f)
    preferOfflineSpeech = preferOffline
    wakeDelayMs = if (lowPowerWake) 1200L else 450L

    _state.value = _state.value.copy(preferOfflineStt = preferOffline)

    val wasWake = wakeModeEnabled
    wakeModeEnabled = wakeEnabled
    if (wakeEnabled && !wasWake && !_state.value.isListening && !_state.value.isSpeaking) {
      startWakeListeningInternal()
    } else if (!wakeEnabled && wasWake && _state.value.isWakeModeActive) {
      stopListening()
    }
  }

  fun openOfflineTtsDataInstall(): Result<String> {
    return runCatching {
      val installIntent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(installIntent)
      "Opening Android TTS Voice Data installer."
    }.recoverCatching {
      val settingsIntent = Intent("com.android.settings.TTS_SETTINGS").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(settingsIntent)
      "Opened Android Text-to-Speech settings."
    }
  }

  fun speak(text: String) {
    val clean = text
      .replace(Regex("[*_`#]+"), " ")
      .replace(Regex("\\s+"), " ")
      .trim()
    if (clean.isBlank()) return
    val engine = tts
    if (engine == null || !_state.value.ttsReady) {
      _state.value = _state.value.copy(
        ttsError = "Text-to-Speech engine is not ready or unavailable on this device."
      )
      return
    }

    if (_state.value.isWakeModeActive) {
      stopRecognizerOnly()
    }

    applyLocaleAndVoice(engine, clean)
    speechQueueSentences = splitIntoSpeakableSentences(clean).take(24)
    currentSentenceIndex = 0
    _state.value = _state.value.copy(
      lastSpokenText = clean,
      isPaused = false,
      isSpeaking = true,
      ttsError = null
    )
    AssistantRuntimeBus.setCaption(clean.take(110))
    speakCurrentSentence()
  }

  private fun speakCurrentSentence() {
    val engine = tts ?: return
    val sentence = speechQueueSentences.getOrNull(currentSentenceIndex) ?: return
    val params = Bundle().apply {
      putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "cute_utt_$currentSentenceIndex")
    }
    engine.speak(sentence, TextToSpeech.QUEUE_FLUSH, params, "cute_utt_$currentSentenceIndex")
  }

  fun pauseSpeaking() {
    if (!_state.value.isSpeaking) return
    _state.value = _state.value.copy(isPaused = true, isSpeaking = false)
    tts?.stop()
    AssistantRuntimeBus.setVoiceAmplitude(0f)
    AssistantRuntimeBus.setCoreState(AiCoreState.IDLE)
  }

  fun resumeSpeaking() {
    if (!_state.value.isPaused || speechQueueSentences.isEmpty()) return
    _state.value = _state.value.copy(isPaused = false, isSpeaking = true)
    speakCurrentSentence()
  }

  fun repeatLastAnswer() {
    val last = _state.value.lastSpokenText
    if (last.isNotBlank()) speak(last)
  }

  fun stopSpeaking() {
    speechQueueSentences = emptyList()
    currentSentenceIndex = 0
    _state.value = _state.value.copy(isSpeaking = false, isPaused = false)
    tts?.stop()
    AssistantRuntimeBus.setVoiceAmplitude(0f)
    if (AssistantRuntimeBus.coreState.value == AiCoreState.SPEAKING) {
      AssistantRuntimeBus.setCoreState(AiCoreState.IDLE)
    }
  }

  fun startDirectListening(
    onFinalQuery: (String) -> Unit,
    onWakeDetected: ((String) -> Unit)? = null
  ) {
    onFinalQueryCallback = onFinalQuery
    if (onWakeDetected != null) onWakeDetectedCallback = onWakeDetected

    if (!hasMicPermission()) {
      _state.value = _state.value.copy(lastError = "Microphone permission is required for voice input.")
      AssistantRuntimeBus.setCoreState(AiCoreState.ERROR)
      return
    }
    if (!SpeechRecognizer.isRecognitionAvailable(context)) {
      _state.value = _state.value.copy(
        sttAvailable = false,
        lastError = "Speech recognition service is unavailable on this device. Install Google Speech Services or an offline voice pack."
      )
      AssistantRuntimeBus.setCoreState(AiCoreState.ERROR)
      return
    }

    stopSpeaking()
    startRecognizer(isWakeMode = false)
  }

  fun startWakeWordMonitoring(
    onWakeDetected: (String) -> Unit,
    onFinalQuery: (String) -> Unit
  ) {
    onWakeDetectedCallback = onWakeDetected
    onFinalQueryCallback = onFinalQuery
    wakeModeEnabled = true
    startWakeListeningInternal()
  }

  private fun startWakeListeningInternal() {
    if (!wakeModeEnabled || !hasMicPermission() || !SpeechRecognizer.isRecognitionAvailable(context)) {
      return
    }
    if (_state.value.isSpeaking || _state.value.isListening) return
    startRecognizer(isWakeMode = true)
  }

  private fun startRecognizer(isWakeMode: Boolean) {
    mainHandler.post {
      try {
        speechRecognizer?.destroy()
        val recognizer = if (preferOfflineSpeech && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
          SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        ) {
          SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
        } else {
          SpeechRecognizer.createSpeechRecognizer(context)
        }
        speechRecognizer = recognizer

        recognizer.setRecognitionListener(object : RecognitionListener {
          override fun onReadyForSpeech(params: Bundle?) {
            _state.value = _state.value.copy(
              isListening = !isWakeMode,
              isWakeModeActive = isWakeMode,
              partialTranscript = "",
              lastError = null
            )
            AssistantRuntimeBus.setWakeListening(isWakeMode)
            if (!isWakeMode) {
              AssistantRuntimeBus.setCoreState(AiCoreState.LISTENING)
            }
          }

          override fun onBeginningOfSpeech() {
            if (!isWakeMode) AssistantRuntimeBus.setCoreState(AiCoreState.LISTENING)
          }

          override fun onRmsChanged(rmsdB: Float) {
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            AssistantRuntimeBus.setVoiceAmplitude(normalized)
          }

          override fun onBufferReceived(buffer: ByteArray?) = Unit

          override fun onEndOfSpeech() {
            AssistantRuntimeBus.setVoiceAmplitude(0.1f)
          }

          override fun onError(error: Int) {
            AssistantRuntimeBus.setVoiceAmplitude(0f)
            if (isWakeMode && wakeModeEnabled) {
              _state.value = _state.value.copy(isWakeModeActive = false, isListening = false)
              AssistantRuntimeBus.setWakeListening(false)
              if (hasMicPermission() && error != SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                mainHandler.postDelayed({ startWakeListeningInternal() }, wakeDelayMs)
              }
              return
            }

            val message = when (error) {
              SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Tap the mic and try speaking clearly."
              SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected. Try again when ready."
              SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                "Offline speech pack not installed for this language on Android. Download offline voice pack in Settings or type your message."
              SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                "Microphone permission denied."
              SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
              else -> "Speech recognition unavailable (code $error)."
            }
            _state.value = _state.value.copy(
              isListening = false,
              isWakeModeActive = false,
              lastError = message
            )
            AssistantRuntimeBus.setCoreState(AiCoreState.IDLE)
          }

          override fun onResults(results: Bundle?) {
            AssistantRuntimeBus.setVoiceAmplitude(0f)
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
            val transcript = matches.firstOrNull().orEmpty().trim()
            _state.value = _state.value.copy(
              isListening = false,
              isWakeModeActive = false,
              partialTranscript = transcript
            )
            AssistantRuntimeBus.setWakeListening(false)

            if (isWakeMode) {
              val remainder = extractAfterWakePhrase(transcript, wakePhrase, wakeSensitivity)
              if (remainder != null) {
                onWakeDetectedCallback?.invoke(remainder)
                AssistantRuntimeBus.emitWakeTriggered(remainder)
              } else if (wakeModeEnabled) {
                mainHandler.postDelayed({ startWakeListeningInternal() }, wakeDelayMs)
              }
            } else {
              if (transcript.isNotBlank()) {
                AssistantRuntimeBus.setCoreState(AiCoreState.PROCESSING)
                onFinalQueryCallback?.invoke(transcript)
              } else {
                AssistantRuntimeBus.setCoreState(AiCoreState.IDLE)
              }
            }
          }

          override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults
              ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
              ?.firstOrNull()
              .orEmpty()
            if (partial.isNotBlank()) {
              _state.value = _state.value.copy(partialTranscript = partial)
              if (!isWakeMode) {
                AssistantRuntimeBus.setCaption(partial)
              } else {
                val remainder = extractAfterWakePhrase(partial, wakePhrase, wakeSensitivity)
                if (remainder != null && remainder.isBlank()) {
                  AssistantRuntimeBus.setCoreState(AiCoreState.LISTENING)
                }
              }
            }
          }

          override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
          putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
          putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
          putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
          putExtra(RecognizerIntent.EXTRA_LANGUAGE, activeLanguage.localeTag)
          putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, preferOfflineSpeech)
        }
        recognizer.startListening(intent)
      } catch (t: Throwable) {
        _state.value = _state.value.copy(
          isListening = false,
          isWakeModeActive = false,
          lastError = "Unable to start speech recognizer: ${t.message}"
        )
        AssistantRuntimeBus.setCoreState(AiCoreState.ERROR)
      }
    }
  }

  fun stopListening() {
    stopRecognizerOnly()
    _state.value = _state.value.copy(isListening = false, isWakeModeActive = false)
    AssistantRuntimeBus.setWakeListening(false)
    AssistantRuntimeBus.setVoiceAmplitude(0f)
    if (AssistantRuntimeBus.coreState.value == AiCoreState.LISTENING) {
      AssistantRuntimeBus.setCoreState(AiCoreState.IDLE)
    }
  }

  private fun stopRecognizerOnly() {
    mainHandler.post {
      runCatching {
        speechRecognizer?.stopListening()
        speechRecognizer?.cancel()
        speechRecognizer?.destroy()
        speechRecognizer = null
      }
    }
  }

  fun stopAllAndRelease() {
    wakeModeEnabled = false
    stopListening()
    stopSpeaking()
  }

  fun releasePermanently() {
    stopAllAndRelease()
    mainHandler.post {
      runCatching { tts?.shutdown() }
      tts = null
    }
  }

  private fun hasMicPermission(): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
      PackageManager.PERMISSION_GRANTED

  private fun applyLocaleAndVoice(engine: TextToSpeech, text: String) {
    val containsDevanagari = text.any { it in '\u0900'..'\u097F' }
    val targetLocale = when {
      containsDevanagari || activeLanguage == VoiceLanguageOption.HINDI -> Locale("hi", "IN")
      activeLanguage == VoiceLanguageOption.ENGLISH_US -> Locale.US
      else -> Locale("en", "IN")
    }
    engine.language = targetLocale
    engine.setSpeechRate(activeRate)
    engine.setPitch(activePitch)

    if (activeVoiceName.isNotBlank()) {
      val chosen: Voice? = runCatching {
        engine.voices?.firstOrNull { it.name == activeVoiceName }
      }.getOrNull()
      if (chosen != null) {
        engine.voice = chosen
      }
    }
  }

  private fun splitIntoSpeakableSentences(text: String): List<String> {
    val raw = text.split(Regex("(?<=[.!?।])\\s+"))
      .map { it.trim().take(360) }
      .filter { it.isNotEmpty() }
    return if (raw.isEmpty()) listOf(text.take(360)) else raw
  }

  companion object {
    fun extractAfterWakePhrase(
      transcript: String,
      customWakePhrase: String = "Hey Cute",
      wakeSensitivity: Float = 0.7f
    ): String? {
      val normalized = transcript.lowercase(Locale.getDefault()).trim()
      if (normalized.isBlank()) return null

      val target = customWakePhrase.lowercase(Locale.getDefault()).trim()
      val candidates = linkedSetOf(
        "hey cute ai",
        "hello cute ai",
        "हे क्यूट एआई",
        "हेलो क्यूट एआई",
        target,
        "hey cute",
        "hey q",
        "hey kyut",
        "hey cutie",
        "हे क्यूट",
        "हे क्युट"
      )

      for (cand in candidates) {
        if (cand.isBlank()) continue
        val idx = normalized.indexOf(cand)
        if (idx >= 0) {
          return normalized.substring(idx + cand.length).trim(' ', ',', '.', '!', '?', '।')
        }
      }

      if (wakeSensitivity >= 0.6f) {
        val words = normalized.split(Regex("\\s+"))
        for (i in 0 until words.size - 1) {
          val pair = "${words[i]} ${words[i + 1]}"
          if (levenshtein(pair, target) <= if (wakeSensitivity > 0.8f) 2 else 1) {
            return words.drop(i + 2).joinToString(" ").trim()
          }
        }
      }
      return null
    }

    private fun levenshtein(a: String, b: String): Int {
      val dp = IntArray(b.length + 1) { it }
      for (i in 1..a.length) {
        var prev = dp[0]
        dp[0] = i
        for (j in 1..b.length) {
          val temp = dp[j]
          dp[j] = if (a[i - 1] == b[j - 1]) prev else 1 + minOf(prev, dp[j], dp[j - 1])
          prev = temp
        }
      }
      return abs(dp[b.length])
    }
  }
}
