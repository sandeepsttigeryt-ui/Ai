package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.CuteAiApplication
import com.example.assistant.DefaultAssistantHelper
import com.example.assistant.DefaultAssistantStatus
import com.example.data.AnimeCatalog
import com.example.data.LocalModelCatalog
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ConversationEntity
import com.example.data.local.LocalReminderEntity
import com.example.data.local.MemoryEntryEntity
import com.example.data.local.SearchHistoryEntity
import com.example.model.AccentPreset
import com.example.model.AiCoreState
import com.example.model.AiProviderConfig
import com.example.model.AiProviderType
import com.example.model.AnimeCompanion
import com.example.model.AssistantSettings
import com.example.model.BackgroundStyle
import com.example.model.ConnectionStatus
import com.example.model.DeviceCapabilities
import com.example.model.FloatingPosition
import com.example.model.LocalEngineMetrics
import com.example.model.LocalModelItemState
import com.example.model.LocalModelStatus
import com.example.model.NetworkStatus
import com.example.model.OperatingMode
import com.example.model.PreferredResponseStyle
import com.example.model.ThemeMode
import com.example.model.VoiceLanguageOption
import com.example.network.GmailMessageItem
import com.example.network.VideoSearchResult
import com.example.network.WebSearchResult
import com.example.phone.ContactEntry
import com.example.phone.MediaAction
import com.example.phone.ParsedAssistantIntent
import com.example.phone.VolumeAction
import com.example.service.AssistantRuntimeBus
import com.example.service.CuteAssistantService
import com.example.voice.VoiceUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

enum class AppTab(val label: String) {
  HOME("Home"),
  CHAT("Chat"),
  EXPLORE("Explore"),
  SETTINGS("Settings")
}

enum class ExploreSection(val label: String) {
  MODELS("AI Models"),
  WEB("Web Search"),
  VIDEO("Videos"),
  ANIME("Anime"),
  GMAIL("Gmail"),
  PHONE("Phone & Offline")
}

sealed class UiEvent {
  data class ShowToast(val message: String) : UiEvent()
  data object RequestMicPermission : UiEvent()
  data object RequestCameraPermissionAndOpen : UiEvent()
  data object RequestContactsPermission : UiEvent()
  data class NavigateTo(
    val tab: AppTab,
    val exploreSection: ExploreSection? = null,
    val route: String? = null
  ) : UiEvent()
}

class CuteViewModel(application: Application) : AndroidViewModel(application) {

  private val app = application as CuteAiApplication
  private val vault = app.vault
  private val settingsStore = app.settingsStore
  private val localRepo = app.localRepository
  private val networkMonitor = app.networkMonitor
  private val aiRepo = app.aiRepository
  private val searchVideoRepo = app.searchAndVideoRepository
  private val gmailRepo = app.gmailRepository
  private val phoneActions = app.phoneActions
  val voiceManager = app.voiceManager
  private val localModelRepo = app.localModelRepository
  private val localLlmEngine = app.localLlmEngine

  val settings: StateFlow<AssistantSettings> = settingsStore.settingsFlow
    .stateIn(viewModelScope, SharingStarted.Eagerly, AssistantSettings())

  val providers: StateFlow<List<AiProviderConfig>> = settingsStore.providersFlow
    .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

  val networkStatus: StateFlow<NetworkStatus> = networkMonitor.status
  val voiceState: StateFlow<VoiceUiState> = voiceManager.state
  val coreState: StateFlow<AiCoreState> = AssistantRuntimeBus.coreState
  val voiceAmplitude: StateFlow<Float> = AssistantRuntimeBus.voiceAmplitude
  val captionText: StateFlow<String> = AssistantRuntimeBus.captionText
  val isFloatingVisible: StateFlow<Boolean> = AssistantRuntimeBus.isFloatingVisible
  val isServiceRunning: StateFlow<Boolean> = AssistantRuntimeBus.isServiceRunning

  val modelStates: StateFlow<List<LocalModelItemState>> = localModelRepo.modelStates
  val engineMetrics: StateFlow<LocalEngineMetrics> = localLlmEngine.metrics

  private val _deviceCapabilities = MutableStateFlow(localModelRepo.readDeviceCapabilities())
  val deviceCapabilities: StateFlow<DeviceCapabilities> = _deviceCapabilities.asStateFlow()

  private val _totalModelStorageBytes = MutableStateFlow(localModelRepo.totalStorageUsedBytes())
  val totalModelStorageBytes: StateFlow<Long> = _totalModelStorageBytes.asStateFlow()

  private val _defaultAssistantStatus = MutableStateFlow(DefaultAssistantHelper.inspectStatus(application))
  val defaultAssistantStatus: StateFlow<DefaultAssistantStatus> = _defaultAssistantStatus.asStateFlow()

  val conversations: StateFlow<List<ConversationEntity>> = localRepo.conversations
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val _activeConversationId = MutableStateFlow<Long?>(null)
  val activeConversationId: StateFlow<Long?> = _activeConversationId.asStateFlow()

  @Suppress("OPT_IN_USAGE")
  val activeMessages: StateFlow<List<ChatMessageEntity>> = _activeConversationId
    .flatMapLatest { id ->
      if (id == null) flowOf(emptyList()) else localRepo.messagesFor(id)
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val memories: StateFlow<List<MemoryEntryEntity>> = localRepo.memories
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val searchHistory: StateFlow<List<SearchHistoryEntity>> = localRepo.searchHistory
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val reminders: StateFlow<List<LocalReminderEntity>> = localRepo.reminders
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val _isSendingMessage = MutableStateFlow(false)
  val isSendingMessage: StateFlow<Boolean> = _isSendingMessage.asStateFlow()

  private val _streamingResponse = MutableStateFlow("")
  val streamingResponse: StateFlow<String> = _streamingResponse.asStateFlow()

  private var activeSendJob: Job? = null

  private val _webResults = MutableStateFlow<List<WebSearchResult>>(emptyList())
  val webResults: StateFlow<List<WebSearchResult>> = _webResults.asStateFlow()

  private val _webSummary = MutableStateFlow("")
  val webSummary: StateFlow<String> = _webSummary.asStateFlow()

  private val _isSearchingWeb = MutableStateFlow(false)
  val isSearchingWeb: StateFlow<Boolean> = _isSearchingWeb.asStateFlow()

  private val _videoResults = MutableStateFlow<List<VideoSearchResult>>(emptyList())
  val videoResults: StateFlow<List<VideoSearchResult>> = _videoResults.asStateFlow()

  private val _isSearchingVideos = MutableStateFlow(false)
  val isSearchingVideos: StateFlow<Boolean> = _isSearchingVideos.asStateFlow()

  private val _activeVideo = MutableStateFlow<VideoSearchResult?>(null)
  val activeVideo: StateFlow<VideoSearchResult?> = _activeVideo.asStateFlow()

  private val _gmailConnected = MutableStateFlow(gmailRepo.isConnected())
  val gmailConnected: StateFlow<Boolean> = _gmailConnected.asStateFlow()

  private val _gmailEmail = MutableStateFlow(gmailRepo.connectedEmail())
  val gmailEmail: StateFlow<String> = _gmailEmail.asStateFlow()

  private val _gmailMessages = MutableStateFlow<List<GmailMessageItem>>(emptyList())
  val gmailMessages: StateFlow<List<GmailMessageItem>> = _gmailMessages.asStateFlow()

  private val _gmailLoading = MutableStateFlow(false)
  val gmailLoading: StateFlow<Boolean> = _gmailLoading.asStateFlow()

  private val _gmailError = MutableStateFlow<String?>(null)
  val gmailError: StateFlow<String?> = _gmailError.asStateFlow()

  private val _gmailSummary = MutableStateFlow<String?>(null)
  val gmailSummary: StateFlow<String?> = _gmailSummary.asStateFlow()

  private val _contacts = MutableStateFlow<List<ContactEntry>>(emptyList())
  val contacts: StateFlow<List<ContactEntry>> = _contacts.asStateFlow()

  private val _testingProvider = MutableStateFlow<AiProviderType?>(null)
  val testingProvider: StateFlow<AiProviderType?> = _testingProvider.asStateFlow()

  private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 16)
  val events = _events.asSharedFlow()

  val activeCompanion: StateFlow<AnimeCompanion> = settings
    .combine(MutableStateFlow(Unit)) { s, _ -> AnimeCatalog.findById(s.selectedCompanionId) }
    .stateIn(viewModelScope, SharingStarted.Eagerly, AnimeCatalog.companions.first())

  init {
    viewModelScope.launch {
      combine(settings, networkStatus) { s, net -> s to net }.collect { (s, net) ->
        val comp = AnimeCatalog.findById(s.selectedCompanionId)
        val useOfflineStt = s.preferOfflineStt || s.operatingMode == OperatingMode.OFFLINE || !net.isOnline
        voiceManager.updateVoiceConfig(
          language = s.voiceLanguage,
          voiceName = s.selectedVoiceName,
          rate = s.speechRate,
          pitch = s.speechPitch,
          wakeEnabled = s.wakeWordEnabled,
          wakeWord = s.wakeWordPhrase,
          sensitivity = s.wakeWordSensitivity,
          preferOffline = useOfflineStt,
          lowPowerWake = s.lowPowerWakeMode
        )
        if (s.wakeWordEnabled) {
          voiceManager.startWakeWordMonitoring(
            onWakeDetected = { remainder -> handleWakePhraseTriggered(remainder) },
            onFinalQuery = { spoken -> sendUserMessage(spoken, fromVoice = true) }
          )
        }
        if (AssistantRuntimeBus.captionText.value == "Hello! How can I help you today?") {
          AssistantRuntimeBus.setCaption(comp.greeting)
        }
      }
    }

    viewModelScope.launch {
      engineMetrics.collect { metrics ->
        localModelRepo.refreshInventory(loadedModelId = metrics.loadedModelId)
        refreshModelTelemetry()
      }
    }

    viewModelScope.launch {
      modelStates.collect {
        _totalModelStorageBytes.value = localModelRepo.totalStorageUsedBytes()
        _deviceCapabilities.value = localModelRepo.readDeviceCapabilities()
      }
    }

    viewModelScope.launch {
      conversations.collect { list ->
        if (_activeConversationId.value == null && list.isNotEmpty()) {
          _activeConversationId.value = list.first().id
        }
      }
    }

    viewModelScope.launch {
      AssistantRuntimeBus.stopAllRequests.collect {
        localLlmEngine.stopGeneration()
        voiceManager.stopAllAndRelease()
        settingsStore.updateSettings { it.copy(wakeWordEnabled = false) }
        AssistantRuntimeBus.setCoreState(AiCoreState.SLEEPING)
      }
    }
  }

  private fun handleWakePhraseTriggered(commandRemainder: String) {
    AssistantRuntimeBus.setCoreState(AiCoreState.LISTENING)
    if (commandRemainder.isNotBlank()) {
      AssistantRuntimeBus.setCaption("Hey Cute: $commandRemainder")
      sendUserMessage(commandRemainder, fromVoice = true)
    } else {
      val wakeReply = "Hello! How can I help you?"
      AssistantRuntimeBus.setCaption(wakeReply)
      voiceManager.speak(wakeReply)
    }
  }

  fun startListening() {
    voiceManager.startDirectListening(
      onFinalQuery = { spoken -> sendUserMessage(spoken, fromVoice = true) },
      onWakeDetected = { remainder -> handleWakePhraseTriggered(remainder) }
    )
  }

  fun stopListening() = voiceManager.stopListening()
  fun pauseSpeaking() = voiceManager.pauseSpeaking()
  fun resumeSpeaking() = voiceManager.resumeSpeaking()
  fun repeatLastAnswer() = voiceManager.repeatLastAnswer()
  fun stopSpeaking() = voiceManager.stopSpeaking()

  fun stopGenerating() {
    viewModelScope.launch {
      localLlmEngine.stopGeneration()
      voiceManager.stopSpeaking()
      activeSendJob?.cancel()
      activeSendJob = null
      _streamingResponse.value = ""
      _isSendingMessage.value = false
      AssistantRuntimeBus.setCoreState(AiCoreState.IDLE)
    }
  }

  fun sendUserMessage(rawText: String, fromVoice: Boolean = false) {
    val text = rawText.trim()
    if (text.isBlank() || _isSendingMessage.value) return

    activeSendJob = viewModelScope.launch {
      _isSendingMessage.value = true
      _streamingResponse.value = ""
      val convId = _activeConversationId.value ?: localRepo.createConversation(text.take(40)).also {
        _activeConversationId.value = it
      }
      val isFirstMessage = localRepo.messagesSnapshot(convId).isEmpty()
      localRepo.appendMessage(
        conversationId = convId,
        role = "user",
        content = text,
        newTitleIfFirst = if (isFirstMessage) text.take(40) else null
      )

      val s = settings.value
      if (s.memoryEnabled) {
        localRepo.maybeExtractMemoryFromTurn(text, convId)
      }

      AssistantRuntimeBus.setCoreState(AiCoreState.THINKING)
      AssistantRuntimeBus.setCaption("Thinking about: $text")

      // 1. Direct Offline/Online Phone Commands (English, Hindi & Hinglish)
      when (val parsed = phoneActions.parseVoiceOrTextIntent(text)) {
        is ParsedAssistantIntent.OpenCamera -> {
          val res = phoneActions.openCamera()
          val reply = res.getOrElse {
            _events.tryEmit(UiEvent.RequestCameraPermissionAndOpen)
            "Requesting Camera permission so I can open your camera safely."
          }
          finishAssistantReply(convId, reply, "Phone Control (Offline)")
          return@launch
        }
        is ParsedAssistantIntent.OpenGallery -> {
          val reply = phoneActions.openGallery().getOrElse { it.message ?: "Unable to open gallery." }
          finishAssistantReply(convId, reply, "Phone Control (Offline)")
          return@launch
        }
        is ParsedAssistantIntent.ToggleFlashlight -> {
          val reply = phoneActions.toggleFlashlight(parsed.enable)
            .getOrElse { "Flashlight control failed: ${it.message ?: "Hardware unavailable"}" }
          finishAssistantReply(convId, reply, "Hardware Torch (Offline)")
          return@launch
        }
        is ParsedAssistantIntent.AdjustVolume -> {
          val reply = phoneActions.adjustVolume(parsed.action, parsed.percent)
            .getOrElse { "Volume control failed: ${it.message}" }
          finishAssistantReply(convId, reply, "Audio Control (Offline)")
          return@launch
        }
        is ParsedAssistantIntent.ControlMedia -> {
          val reply = phoneActions.controlMediaPlayback(parsed.action)
            .getOrElse { "Media control failed: ${it.message}" }
          finishAssistantReply(convId, reply, "Media Control (Offline)")
          return@launch
        }
        is ParsedAssistantIntent.TellTime -> {
          finishAssistantReply(convId, phoneActions.getFormattedTime(), "Device Clock (Offline)")
          return@launch
        }
        is ParsedAssistantIntent.TellDate -> {
          finishAssistantReply(convId, phoneActions.getFormattedDate(), "Device Calendar (Offline)")
          return@launch
        }
        is ParsedAssistantIntent.AddReminder -> {
          localRepo.addReminder(parsed.title, "Offline Reminder")
          finishAssistantReply(
            convId,
            "Saved offline reminder: \"${parsed.title}\". You can view it under Explore > Phone & Offline.",
            "Local Reminders (Offline)"
          )
          return@launch
        }
        is ParsedAssistantIntent.OpenSettings -> {
          val reply = phoneActions.openSystemSettings(parsed.section).getOrElse { it.message ?: "Could not open settings." }
          finishAssistantReply(convId, reply, "Phone Control (Offline)")
          return@launch
        }
        is ParsedAssistantIntent.SetAlarm -> {
          val reply = phoneActions.setAlarm(parsed.hour, parsed.minute, parsed.label)
            .getOrElse { it.message ?: "Unable to open Clock alarm." }
          finishAssistantReply(convId, reply, "Clock Alarm (Offline)")
          return@launch
        }
        is ParsedAssistantIntent.OpenApp -> {
          val reply = phoneActions.openAppByName(parsed.appName)
            .getOrElse { it.message ?: "App not found." }
          finishAssistantReply(convId, reply, "App Launcher (Offline)")
          return@launch
        }
        is ParsedAssistantIntent.OpenWebsite -> {
          val reply = phoneActions.openWebsite(parsed.url)
            .getOrElse { it.message ?: "Could not open website." }
          finishAssistantReply(convId, reply, "Web Browser")
          return@launch
        }
        is ParsedAssistantIntent.CallContact -> {
          val contactsRes = phoneActions.searchContacts(parsed.query)
          val reply = contactsRes.fold(
            onSuccess = { matches ->
              if (matches.isEmpty()) {
                "I couldn't find a contact matching \"${parsed.query}\"."
              } else {
                val first = matches.first()
                phoneActions.launchDialerWithConfirmation(first.phoneNumber)
                "Opening the dialer for ${first.name} (${first.phoneNumber}) so you can confirm the call."
              }
            },
            onFailure = {
              _events.tryEmit(UiEvent.RequestContactsPermission)
              "Contacts permission is needed to look up ${parsed.query}. Please grant permission or open Explore > Phone."
            }
          )
          finishAssistantReply(convId, reply, "Phone Control (Offline)")
          return@launch
        }
        is ParsedAssistantIntent.VideoSearch -> {
          if (!networkMonitor.isCurrentlyOnline() || s.operatingMode == OperatingMode.OFFLINE) {
            finishAssistantReply(
              convId,
              "Live video search requires Online or Automatic mode with an active internet connection.",
              "Offline"
            )
            return@launch
          }
          AssistantRuntimeBus.setCoreState(AiCoreState.SEARCHING)
          val vids = searchVideoRepo.searchVideos(parsed.query).getOrDefault(emptyList())
          _videoResults.value = vids
          localRepo.recordSearch(parsed.query, "${vids.size} videos found", "video")
          val reply = if (vids.isEmpty()) {
            "I searched online for \"${parsed.query}\" videos but couldn't find matching results right now."
          } else {
            val top = vids.take(3).joinToString("\n") { "• ${it.title} (${it.channel})" }
            _events.tryEmit(UiEvent.NavigateTo(AppTab.EXPLORE, ExploreSection.VIDEO))
            "I found ${vids.size} videos for \"${parsed.query}\":\n$top\nOpening Video Search so you can watch them."
          }
          finishAssistantReply(convId, reply, "Video Search")
          return@launch
        }
        is ParsedAssistantIntent.WebSearch -> {
          if (!networkMonitor.isCurrentlyOnline() || s.operatingMode == OperatingMode.OFFLINE) {
            finishAssistantReply(
              convId,
              "Live web search requires an internet connection. Switch to Automatic or Online mode when connected.",
              "Offline"
            )
            return@launch
          }
          AssistantRuntimeBus.setCoreState(AiCoreState.SEARCHING)
          val results = searchVideoRepo.searchWeb(parsed.query).getOrDefault(emptyList())
          _webResults.value = results
          val linksJson = encodeSourceLinks(results.take(4))
          val reply = if (results.isEmpty()) {
            "No live search results were returned for \"${parsed.query}\"."
          } else {
            val summary = summarizeWebResultsWithOptionalAi(parsed.query, results)
            _webSummary.value = summary
            localRepo.recordSearch(parsed.query, summary.take(180), "web")
            summary
          }
          finishAssistantReply(convId, reply, "Web Search", linksJson)
          return@launch
        }
        ParsedAssistantIntent.None -> Unit
      }

      // 2. Gather context & local memory
      val comp = AnimeCatalog.findById(s.selectedCompanionId)
      val history = localRepo.messagesSnapshot(convId).dropLast(1)
      val memorySnippets = if (s.memoryEnabled) {
        localRepo.retrieveRelevantMemory(text, convId)
      } else emptyList()

      val isOnline = networkMonitor.isCurrentlyOnline()
      val activeConfig = providers.value.firstOrNull { it.providerType == s.defaultProvider }
        ?: AiProviderConfig(s.defaultProvider)
      val apiKey = vault.getProviderApiKey(s.defaultProvider).orEmpty()

      // 3. Operating Mode Routing: Offline / Online / Automatic
      when (s.operatingMode) {
        OperatingMode.OFFLINE -> {
          handleLocalInferenceTurn(convId, s, comp, memorySnippets, history, text)
        }

        OperatingMode.ONLINE -> {
          if (!isOnline) {
            finishAssistantReply(
              convId,
              "You are in Online-Only mode and currently offline. Switch to Automatic or Offline mode in Settings or Explore > AI Models to use your local on-device AI.",
              "Offline",
              isError = true
            )
            return@launch
          }
          if (apiKey.isBlank()) {
            finishAssistantReply(
              convId,
              "No API key is configured for ${s.defaultProvider.displayName}. Add a key under Settings > AI Providers, or switch to Automatic / Offline mode for local GGUF inference.",
              "Setup Needed",
              isError = true
            )
            return@launch
          }
          runOnlineTurn(convId, s, activeConfig, apiKey, comp, memorySnippets, history, text, allowFallback = false)
        }

        OperatingMode.AUTOMATIC -> {
          if (isOnline && apiKey.isNotBlank() && activeConfig.enabled) {
            runOnlineTurn(convId, s, activeConfig, apiKey, comp, memorySnippets, history, text, allowFallback = s.autoLocalFallback)
          } else {
            // Offline or no cloud key -> automatic on-device local AI
            if (s.autoLocalFallback) {
              handleLocalInferenceTurn(convId, s, comp, memorySnippets, history, text, autoFallbackNotice = !isOnline || apiKey.isBlank())
            } else {
              val reason = if (!isOnline) "Device is offline" else "No cloud API key configured"
              finishAssistantReply(
                convId,
                "$reason and Automatic Local AI Fallback is disabled. Enable fallback or download a local model in Explore > AI Models.",
                "Routing Notice",
                isError = true
              )
            }
          }
        }
      }
    }
  }

  private suspend fun runOnlineTurn(
    convId: Long,
    s: AssistantSettings,
    activeConfig: AiProviderConfig,
    apiKey: String,
    comp: AnimeCompanion,
    memorySnippets: List<String>,
    history: List<ChatMessageEntity>,
    text: String,
    allowFallback: Boolean
  ) {
    val aiResult = aiRepo.generateReply(
      config = activeConfig,
      apiKey = apiKey,
      companionName = comp.name,
      companionPersonality = comp.personality,
      history = history,
      userPrompt = text,
      responseStyle = s.preferredResponseStyle,
      memorySnippets = memorySnippets
    )

    aiResult.fold(
      onSuccess = { reply ->
        settingsStore.updateProviderStatus(s.defaultProvider, ConnectionStatus.CONNECTED, null)
        finishAssistantReply(convId, reply, "${s.defaultProvider.displayName} (${activeConfig.selectedModel})")
      },
      onFailure = { err ->
        val errMsg = err.message ?: "Unknown AI provider error."
        settingsStore.updateProviderStatus(s.defaultProvider, ConnectionStatus.ERROR, errMsg)
        if (allowFallback && findBestAvailableLocalModel(s.defaultLocalModelId) != null) {
          AssistantRuntimeBus.setCaption("Online failed — switching to local CUTE AI brain…")
          handleLocalInferenceTurn(convId, s, comp, memorySnippets, history, text, autoFallbackNotice = true)
        } else {
          finishAssistantReply(
            convId,
            "Provider error (${s.defaultProvider.displayName}): $errMsg",
            s.defaultProvider.displayName,
            isError = true
          )
        }
      }
    )
  }

  private suspend fun handleLocalInferenceTurn(
    convId: Long,
    s: AssistantSettings,
    comp: AnimeCompanion,
    memorySnippets: List<String>,
    history: List<ChatMessageEntity>,
    text: String,
    autoFallbackNotice: Boolean = false
  ) {
    val targetModelId = ensureLocalModelLoaded(s)
    if (targetModelId == null) {
      val msg = "No downloaded on-device AI model found. Open Settings > AI Model Store (or Explore > AI Models) to download Gemma, Qwen, Phi, or SmolLM for 100% offline conversations. " +
        "Offline phone actions (camera, flashlight, alarms, volume, reminders, opening apps) still work right now!"
      finishAssistantReply(convId, msg, "Local Model Needed", isError = true)
      return
    }

    val modelSpec = LocalModelCatalog.findById(targetModelId)
    val modelTitle = modelSpec?.name ?: "Local GGUF"
    AssistantRuntimeBus.setCaption("Generating offline with $modelTitle…")

    val res = localLlmEngine.generateResponse(
      companionName = comp.name,
      companionPersonality = comp.personality,
      responseStyle = s.preferredResponseStyle,
      memorySnippets = memorySnippets,
      history = history,
      userPrompt = text,
      maxTokens = 512,
      temperature = 0.7f,
      onPartialText = { partial ->
        _streamingResponse.value = partial
        if (partial.isNotBlank()) {
          AssistantRuntimeBus.setCaption(partial.takeLast(110))
        }
      }
    )

    _streamingResponse.value = ""
    res.fold(
      onSuccess = { reply ->
        val providerTag = if (autoFallbackNotice) {
          "Local AI (Auto) · $modelTitle"
        } else {
          "Local AI · $modelTitle"
        }
        finishAssistantReply(convId, reply, providerTag)
      },
      onFailure = { err ->
        finishAssistantReply(
          convId,
          "Local AI error ($modelTitle): ${err.message ?: "Unable to run inference on this device."}",
          "Local AI Error",
          isError = true
        )
      }
    )
  }

  private fun findBestAvailableLocalModel(preferredId: String): String? {
    val loadedId = engineMetrics.value.loadedModelId
    if (loadedId != null && localModelRepo.getDownloadedFile(loadedId) != null) return loadedId
    if (localModelRepo.getDownloadedFile(preferredId) != null) return preferredId
    return LocalModelCatalog.models.firstOrNull { localModelRepo.getDownloadedFile(it.id) != null }?.id
  }

  private suspend fun ensureLocalModelLoaded(s: AssistantSettings): String? {
    val currentLoaded = engineMetrics.value.loadedModelId
    if (currentLoaded != null && localLlmEngine.isModelLoaded()) {
      return currentLoaded
    }
    val candidateId = findBestAvailableLocalModel(s.defaultLocalModelId) ?: return null
    val spec = LocalModelCatalog.findById(candidateId) ?: return null
    val file = localModelRepo.getDownloadedFile(candidateId) ?: return null

    localModelRepo.refreshInventory(loadingModelId = candidateId)
    AssistantRuntimeBus.setCaption("Loading ${spec.name} into memory…")
    val loadRes = localLlmEngine.loadModel(
      spec = spec,
      modelFile = file,
      contextLength = s.localContextLength,
      threads = s.localThreads
    )
    localModelRepo.refreshInventory(loadedModelId = engineMetrics.value.loadedModelId)
    return if (loadRes.isSuccess) candidateId else null
  }

  private suspend fun finishAssistantReply(
    conversationId: Long,
    reply: String,
    providerLabel: String,
    sourceLinksJson: String = "",
    isError: Boolean = false
  ) {
    localRepo.appendMessage(
      conversationId = conversationId,
      role = "assistant",
      content = reply,
      providerName = providerLabel,
      sourceLinksJson = sourceLinksJson
    )
    _streamingResponse.value = ""
    _isSendingMessage.value = false
    AssistantRuntimeBus.setCaption(reply.take(120))

    if (isError) {
      AssistantRuntimeBus.setCoreState(AiCoreState.ERROR)
    }

    if (settings.value.autoSpeakResponses) {
      voiceManager.speak(reply)
    } else if (!isError) {
      AssistantRuntimeBus.setCoreState(AiCoreState.IDLE)
    }
  }

  private suspend fun summarizeWebResultsWithOptionalAi(
    query: String,
    results: List<WebSearchResult>
  ): String {
    val s = settings.value
    val key = vault.getProviderApiKey(s.defaultProvider).orEmpty()
    val config = providers.value.firstOrNull { it.providerType == s.defaultProvider }
    val contextText = results.take(5).joinToString("\n") { "- ${it.title} (${it.source}): ${it.snippet}" }
    val comp = AnimeCatalog.findById(s.selectedCompanionId)

    if (key.isNotBlank() && config != null && config.enabled) {
      val aiSummary = aiRepo.generateReply(
        config = config,
        apiKey = key,
        companionName = comp.name,
        companionPersonality = comp.personality,
        history = emptyList(),
        userPrompt = "Summarize these live web search results for \"$query\" clearly in 3-4 sentences:\n$contextText",
        responseStyle = s.preferredResponseStyle
      )
      if (aiSummary.isSuccess) return aiSummary.getOrThrow()
    } else if (localLlmEngine.isModelLoaded()) {
      val localSummary = localLlmEngine.generateResponse(
        companionName = comp.name,
        companionPersonality = comp.personality,
        responseStyle = s.preferredResponseStyle,
        memorySnippets = emptyList(),
        history = emptyList(),
        userPrompt = "Summarize these search snippets for \"$query\" in 3 sentences:\n$contextText",
        onPartialText = {}
      )
      if (localSummary.isSuccess) return localSummary.getOrThrow()
    }

    return buildString {
      append("Here is what I found online for \"$query\":\n\n")
      results.take(4).forEach { r ->
        append("• ${r.title}: ${r.snippet.take(140)}\n")
      }
    }.trim()
  }

  private fun encodeSourceLinks(items: List<WebSearchResult>): String {
    val arr = JSONArray()
    items.forEach {
      arr.put(JSONObject().put("title", it.title).put("url", it.url).put("source", it.source))
    }
    return arr.toString()
  }

  // Model Store & Model Manager Actions
  fun downloadLocalModel(modelId: String) {
    localModelRepo.startOrResumeDownload(modelId)
    _events.tryEmit(UiEvent.ShowToast("Started downloading ${LocalModelCatalog.findById(modelId)?.name ?: modelId}"))
  }

  fun pauseLocalModelDownload(modelId: String) {
    localModelRepo.pauseDownload(modelId)
  }

  fun cancelLocalModelDownload(modelId: String) {
    localModelRepo.cancelDownload(modelId)
  }

  fun loadLocalModel(modelId: String) {
    val spec = LocalModelCatalog.findById(modelId) ?: return
    val file = localModelRepo.getDownloadedFile(modelId)
    if (file == null) {
      _events.tryEmit(UiEvent.ShowToast("Download ${spec.name} before loading it."))
      return
    }
    viewModelScope.launch {
      localModelRepo.refreshInventory(loadingModelId = modelId)
      val s = settings.value
      localLlmEngine.loadModel(
        spec = spec,
        modelFile = file,
        contextLength = s.localContextLength,
        threads = s.localThreads
      ).fold(
        onSuccess = {
          settingsStore.updateSettings { it.copy(defaultLocalModelId = modelId) }
          localModelRepo.refreshInventory(loadedModelId = modelId)
          _events.tryEmit(UiEvent.ShowToast("Loaded ${spec.name} into local AI engine"))
        },
        onFailure = { err ->
          localModelRepo.refreshInventory(loadedModelId = engineMetrics.value.loadedModelId)
          _events.tryEmit(UiEvent.ShowToast(err.message ?: "Failed to load ${spec.name}"))
        }
      )
    }
  }

  fun unloadLocalModel() {
    viewModelScope.launch {
      localLlmEngine.unloadModel()
      localModelRepo.refreshInventory(loadedModelId = null)
      _events.tryEmit(UiEvent.ShowToast("Unloaded local AI model to free RAM"))
    }
  }

  fun deleteLocalModel(modelId: String) {
    viewModelScope.launch {
      if (engineMetrics.value.loadedModelId == modelId) {
        localLlmEngine.unloadModel()
      }
      localModelRepo.deleteModel(modelId)
      localModelRepo.refreshInventory(loadedModelId = engineMetrics.value.loadedModelId)
      _events.tryEmit(UiEvent.ShowToast("Deleted local model file"))
    }
  }

  fun setDefaultLocalModel(modelId: String) {
    viewModelScope.launch {
      settingsStore.updateSettings { it.copy(defaultLocalModelId = modelId) }
      _events.tryEmit(UiEvent.ShowToast("Default local model set to ${LocalModelCatalog.findById(modelId)?.name ?: modelId}"))
    }
  }

  fun setOperatingMode(mode: OperatingMode) {
    viewModelScope.launch {
      settingsStore.updateSettings { it.copy(operatingMode = mode) }
      _events.tryEmit(UiEvent.ShowToast("AI Mode: ${mode.label}"))
    }
  }

  fun updateLocalInferenceSettings(contextLength: Int, threads: Int, autoFallback: Boolean) {
    viewModelScope.launch {
      settingsStore.updateSettings {
        it.copy(
          localContextLength = contextLength.coerceIn(512, 4096),
          localThreads = threads.coerceIn(1, 8),
          autoLocalFallback = autoFallback
        )
      }
    }
  }

  fun updateMemorySettings(enabled: Boolean, style: PreferredResponseStyle) {
    viewModelScope.launch {
      settingsStore.updateSettings {
        it.copy(memoryEnabled = enabled, preferredResponseStyle = style)
      }
    }
  }

  fun addManualMemory(category: String, content: String) {
    if (content.isBlank()) return
    viewModelScope.launch {
      localRepo.addMemory(category, content)
      _events.tryEmit(UiEvent.ShowToast("Saved to local memory"))
    }
  }

  fun deleteMemory(id: Long) {
    viewModelScope.launch { localRepo.deleteMemory(id) }
  }

  fun clearAllMemories() {
    viewModelScope.launch {
      localRepo.clearMemories()
      _events.tryEmit(UiEvent.ShowToast("Local conversation memory cleared"))
    }
  }

  fun refreshModelTelemetry() {
    _deviceCapabilities.value = localModelRepo.readDeviceCapabilities()
    _totalModelStorageBytes.value = localModelRepo.totalStorageUsedBytes()
  }

  fun refreshDefaultAssistantStatus() {
    _defaultAssistantStatus.value = DefaultAssistantHelper.inspectStatus(app)
  }

  fun openSystemAssistantSettings() {
    DefaultAssistantHelper.openSystemAssistantSettings(app).onFailure {
      _events.tryEmit(UiEvent.ShowToast(it.message ?: "Unable to open system assistant settings"))
    }
  }

  fun openOfflineVoicePackInstall() {
    voiceManager.openOfflineTtsDataInstall().onFailure {
      _events.tryEmit(UiEvent.ShowToast(it.message ?: "Unable to open TTS settings"))
    }
  }

  // Conversation management
  fun createNewConversation() {
    viewModelScope.launch {
      val id = localRepo.createConversation("New Conversation")
      _activeConversationId.value = id
    }
  }

  fun selectConversation(id: Long) {
    _activeConversationId.value = id
  }

  fun deleteConversation(id: Long) {
    viewModelScope.launch {
      localRepo.deleteConversation(id)
      if (_activeConversationId.value == id) {
        _activeConversationId.value = conversations.value.firstOrNull { it.id != id }?.id
      }
    }
  }

  fun copyText(text: String) {
    phoneActions.copyText("CUTE AI", text)
    _events.tryEmit(UiEvent.ShowToast("Copied to clipboard"))
  }

  fun shareText(text: String) = phoneActions.shareText(text)

  // Web & Video Search
  fun runWebSearch(query: String) {
    if (query.isBlank()) return
    if (!networkMonitor.isCurrentlyOnline()) {
      _events.tryEmit(UiEvent.ShowToast("Web search requires an internet connection."))
      return
    }
    viewModelScope.launch {
      _isSearchingWeb.value = true
      AssistantRuntimeBus.setCoreState(AiCoreState.SEARCHING)
      val result = searchVideoRepo.searchWeb(query)
      result.fold(
        onSuccess = { list ->
          _webResults.value = list
          val summary = if (list.isEmpty()) "No web results found for \"$query\"."
          else summarizeWebResultsWithOptionalAi(query, list)
          _webSummary.value = summary
          localRepo.recordSearch(query, summary.take(180), "web")
          if (settings.value.autoSpeakResponses && list.isNotEmpty()) {
            voiceManager.speak(summary)
          } else {
            AssistantRuntimeBus.setCoreState(AiCoreState.IDLE)
          }
        },
        onFailure = { err ->
          _webSummary.value = "Search failed: ${err.message}"
          AssistantRuntimeBus.setCoreState(AiCoreState.ERROR)
        }
      )
      _isSearchingWeb.value = false
    }
  }

  fun runVideoSearch(query: String) {
    if (query.isBlank()) return
    if (!networkMonitor.isCurrentlyOnline()) {
      _events.tryEmit(UiEvent.ShowToast("Video search requires an internet connection."))
      return
    }
    viewModelScope.launch {
      _isSearchingVideos.value = true
      AssistantRuntimeBus.setCoreState(AiCoreState.SEARCHING)
      val result = searchVideoRepo.searchVideos(query)
      result.fold(
        onSuccess = { list ->
          _videoResults.value = list
          localRepo.recordSearch(query, "${list.size} videos found", "video")
          AssistantRuntimeBus.setCoreState(AiCoreState.IDLE)
        },
        onFailure = { err ->
          _events.tryEmit(UiEvent.ShowToast("Video search failed: ${err.message}"))
          AssistantRuntimeBus.setCoreState(AiCoreState.ERROR)
        }
      )
      _isSearchingVideos.value = false
    }
  }

  fun openVideoPlayer(video: VideoSearchResult) {
    _activeVideo.value = video
    AssistantRuntimeBus.setCoreState(AiCoreState.PLAYING_MEDIA)
  }

  fun closeVideoPlayer() {
    _activeVideo.value = null
    AssistantRuntimeBus.setCoreState(AiCoreState.IDLE)
  }

  fun openExternalUrl(url: String) {
    phoneActions.openWebsite(url).onFailure {
      _events.tryEmit(UiEvent.ShowToast(it.message ?: "Unable to open link"))
    }
  }

  // Gmail OAuth & Actions
  fun connectGmail(clientId: String) {
    viewModelScope.launch {
      settingsStore.updateSettings { it.copy(gmailClientId = clientId.trim()) }
      gmailRepo.launchOAuthConsent(clientId).onFailure { err ->
        _gmailError.value = err.message
        _events.tryEmit(UiEvent.ShowToast(err.message ?: "Gmail OAuth setup error"))
      }
    }
  }

  fun handleOAuthRedirect(uri: Uri) {
    viewModelScope.launch {
      _gmailLoading.value = true
      gmailRepo.handleOAuthRedirect(uri, settings.value.gmailClientId).fold(
        onSuccess = { email ->
          _gmailConnected.value = true
          _gmailEmail.value = email
          _gmailError.value = null
          _events.tryEmit(UiEvent.ShowToast("Gmail connected: $email"))
          refreshGmailInbox("")
        },
        onFailure = { err ->
          _gmailError.value = err.message
          _events.tryEmit(UiEvent.ShowToast("Gmail connection failed: ${err.message}"))
        }
      )
      _gmailLoading.value = false
    }
  }

  fun refreshGmailInbox(query: String = "") {
    if (!networkMonitor.isCurrentlyOnline()) {
      _gmailError.value = "Offline: Connect to the internet to sync Gmail."
      return
    }
    viewModelScope.launch {
      _gmailLoading.value = true
      _gmailError.value = null
      gmailRepo.fetchInbox(settings.value.gmailClientId, query).fold(
        onSuccess = { list -> _gmailMessages.value = list },
        onFailure = { err -> _gmailError.value = err.message }
      )
      _gmailLoading.value = false
    }
  }

  fun summarizeEmailWithAi(email: GmailMessageItem) {
    viewModelScope.launch {
      val s = settings.value
      val key = vault.getProviderApiKey(s.defaultProvider).orEmpty()
      val config = providers.value.firstOrNull { it.providerType == s.defaultProvider }
      if (key.isBlank() || config == null) {
        _gmailSummary.value = "Summary (${email.subject}): ${email.snippet} (Add an AI provider API key in Settings for full AI summarization.)"
        return@launch
      }
      _gmailLoading.value = true
      val comp = AnimeCatalog.findById(s.selectedCompanionId)
      aiRepo.generateReply(
        config = config,
        apiKey = key,
        companionName = comp.name,
        companionPersonality = comp.personality,
        history = emptyList(),
        userPrompt = "Summarize this email concisely with key action items:\nFrom: ${email.from}\nSubject: ${email.subject}\nBody:\n${email.bodyText.take(3000)}",
        responseStyle = s.preferredResponseStyle
      ).fold(
        onSuccess = { summary ->
          _gmailSummary.value = summary
          if (s.autoSpeakResponses) voiceManager.speak(summary)
        },
        onFailure = { err ->
          _gmailSummary.value = "Could not summarize: ${err.message}"
        }
      )
      _gmailLoading.value = false
    }
  }

  fun createGmailDraft(to: String, subject: String, body: String) {
    viewModelScope.launch {
      gmailRepo.createDraft(settings.value.gmailClientId, to, subject, body).fold(
        onSuccess = { _events.tryEmit(UiEvent.ShowToast(it)) },
        onFailure = { _events.tryEmit(UiEvent.ShowToast(it.message ?: "Draft failed")) }
      )
    }
  }

  fun sendGmailMessage(to: String, subject: String, body: String, threadId: String? = null) {
    viewModelScope.launch {
      gmailRepo.sendMessage(settings.value.gmailClientId, to, subject, body, threadId).fold(
        onSuccess = {
          _events.tryEmit(UiEvent.ShowToast(it))
          refreshGmailInbox()
        },
        onFailure = { _events.tryEmit(UiEvent.ShowToast(it.message ?: "Send failed")) }
      )
    }
  }

  fun archiveGmailMessage(messageId: String) {
    viewModelScope.launch {
      gmailRepo.archiveMessage(settings.value.gmailClientId, messageId).fold(
        onSuccess = {
          _gmailMessages.value = _gmailMessages.value.filterNot { it.id == messageId }
          _events.tryEmit(UiEvent.ShowToast("Email archived"))
        },
        onFailure = { _events.tryEmit(UiEvent.ShowToast(it.message ?: "Archive failed")) }
      )
    }
  }

  fun disconnectGmail() {
    viewModelScope.launch {
      gmailRepo.disconnect()
      _gmailConnected.value = false
      _gmailEmail.value = ""
      _gmailMessages.value = emptyList()
      _gmailSummary.value = null
      _events.tryEmit(UiEvent.ShowToast("Gmail disconnected"))
    }
  }

  // Phone Actions & Offline Reminders
  fun launchApp(name: String) {
    phoneActions.openAppByName(name).fold(
      onSuccess = { _events.tryEmit(UiEvent.ShowToast(it)) },
      onFailure = { _events.tryEmit(UiEvent.ShowToast(it.message ?: "Unable to open app")) }
    )
  }

  fun openSystemSettings(section: String) {
    phoneActions.openSystemSettings(section).onFailure {
      _events.tryEmit(UiEvent.ShowToast(it.message ?: "Unable to open settings"))
    }
  }

  fun setAlarm(hour: Int, minute: Int, label: String) {
    phoneActions.setAlarm(hour, minute, label).fold(
      onSuccess = { _events.tryEmit(UiEvent.ShowToast(it)) },
      onFailure = { _events.tryEmit(UiEvent.ShowToast(it.message ?: "Unable to set alarm")) }
    )
  }

  fun openCameraAction() {
    phoneActions.openCamera().onFailure {
      _events.tryEmit(UiEvent.RequestCameraPermissionAndOpen)
    }
  }

  fun openGalleryAction() {
    phoneActions.openGallery().onFailure {
      _events.tryEmit(UiEvent.ShowToast(it.message ?: "Unable to open gallery"))
    }
  }

  fun toggleFlashlightAction(enable: Boolean) {
    phoneActions.toggleFlashlight(enable).fold(
      onSuccess = { _events.tryEmit(UiEvent.ShowToast(it)) },
      onFailure = { _events.tryEmit(UiEvent.ShowToast(it.message ?: "Flashlight unavailable")) }
    )
  }

  fun adjustVolumeAction(action: VolumeAction, percent: Int = 50) {
    phoneActions.adjustVolume(action, percent).fold(
      onSuccess = { _events.tryEmit(UiEvent.ShowToast(it)) },
      onFailure = { _events.tryEmit(UiEvent.ShowToast(it.message ?: "Volume error")) }
    )
  }

  fun controlMediaAction(action: MediaAction) {
    phoneActions.controlMediaPlayback(action).fold(
      onSuccess = { _events.tryEmit(UiEvent.ShowToast(it)) },
      onFailure = { _events.tryEmit(UiEvent.ShowToast(it.message ?: "Media error")) }
    )
  }

  fun loadContacts(query: String = "") {
    phoneActions.searchContacts(query).fold(
      onSuccess = { _contacts.value = it },
      onFailure = { _events.tryEmit(UiEvent.RequestContactsPermission) }
    )
  }

  fun dialContact(number: String) {
    phoneActions.launchDialerWithConfirmation(number).onFailure {
      _events.tryEmit(UiEvent.ShowToast(it.message ?: "Unable to open dialer"))
    }
  }

  fun addOfflineReminder(title: String, dueLabel: String) {
    if (title.isBlank()) return
    viewModelScope.launch { localRepo.addReminder(title.trim(), dueLabel.ifBlank { "Today" }) }
  }

  fun toggleReminder(id: Long, completed: Boolean) {
    viewModelScope.launch { localRepo.toggleReminder(id, completed) }
  }

  fun deleteReminder(id: Long) {
    viewModelScope.launch { localRepo.deleteReminder(id) }
  }

  // AI Provider Management
  fun saveProviderConfig(
    provider: AiProviderType,
    apiKeyInput: String?,
    enabled: Boolean,
    baseUrl: String,
    model: String,
    maxTokens: Int,
    temperature: Float
  ) {
    viewModelScope.launch {
      if (apiKeyInput != null && apiKeyInput.isNotBlank()) {
        vault.saveProviderApiKey(provider, apiKeyInput)
      }
      val hasKey = vault.hasProviderApiKey(provider)
      settingsStore.saveProviderConfig(
        provider = provider,
        enabled = enabled,
        baseUrl = baseUrl,
        model = model,
        maxTokens = maxTokens,
        temperature = temperature,
        status = if (hasKey) ConnectionStatus.CONNECTED else ConnectionStatus.UNCONFIGURED,
        error = null
      )
      _events.tryEmit(UiEvent.ShowToast("${provider.displayName} saved securely in Android Keystore"))
    }
  }

  fun removeProviderKey(provider: AiProviderType) {
    viewModelScope.launch {
      vault.removeProviderApiKey(provider)
      settingsStore.updateProviderStatus(provider, ConnectionStatus.UNCONFIGURED, null)
      _events.tryEmit(UiEvent.ShowToast("Removed API key for ${provider.displayName}"))
    }
  }

  fun testProviderConnection(config: AiProviderConfig, unsavedKey: String?) {
    if (!networkMonitor.isCurrentlyOnline()) {
      _events.tryEmit(UiEvent.ShowToast("Cannot test online connection while offline."))
      return
    }
    viewModelScope.launch {
      _testingProvider.value = config.providerType
      settingsStore.updateProviderStatus(config.providerType, ConnectionStatus.TESTING, null)
      val keyToUse = unsavedKey?.trim()?.takeIf { it.isNotBlank() }
        ?: vault.getProviderApiKey(config.providerType).orEmpty()

      aiRepo.testConnection(config, keyToUse).fold(
        onSuccess = {
          if (unsavedKey != null && unsavedKey.isNotBlank()) {
            vault.saveProviderApiKey(config.providerType, unsavedKey)
          }
          settingsStore.updateProviderStatus(config.providerType, ConnectionStatus.CONNECTED, null)
          _events.tryEmit(UiEvent.ShowToast("${config.providerType.displayName} connected!"))
        },
        onFailure = { err ->
          settingsStore.updateProviderStatus(config.providerType, ConnectionStatus.ERROR, err.message)
          _events.tryEmit(UiEvent.ShowToast("Connection failed: ${err.message}"))
        }
      )
      _testingProvider.value = null
    }
  }

  fun setDefaultProvider(provider: AiProviderType) {
    viewModelScope.launch {
      settingsStore.updateSettings { it.copy(defaultProvider = provider) }
    }
  }

  // Settings & Companion updates
  fun toggleCoreCompanionMode() {
    viewModelScope.launch {
      settingsStore.updateSettings { it.copy(coreShowCompanion = !it.coreShowCompanion) }
    }
  }

  fun selectCompanion(id: String) {
    viewModelScope.launch {
      val comp = AnimeCatalog.findById(id)
      settingsStore.updateSettings {
        it.copy(selectedCompanionId = id, speechPitch = comp.suggestedPitch)
      }
      AssistantRuntimeBus.setCaption(comp.greeting)
      _events.tryEmit(UiEvent.ShowToast("Active companion: ${comp.name}"))
    }
  }

  fun updateCompanionCustomization(scale: Float, bgEffect: String, animStyle: String) {
    viewModelScope.launch {
      settingsStore.updateSettings {
        it.copy(
          companionScale = scale,
          companionBackgroundEffect = bgEffect,
          companionAnimStyleOverride = animStyle
        )
      }
    }
  }

  fun updateAppearance(
    themeMode: ThemeMode = settings.value.themeMode,
    accent: AccentPreset = settings.value.accentPreset,
    bgStyle: BackgroundStyle = settings.value.backgroundStyle,
    edgeEnabled: Boolean = settings.value.edgeLightingEnabled,
    edgeBrightness: Float = settings.value.edgeLightingBrightness,
    edgeSpeed: Float = settings.value.edgeLightingSpeed,
    animationsEnabled: Boolean = settings.value.animationsEnabled
  ) {
    viewModelScope.launch {
      settingsStore.updateSettings {
        it.copy(
          themeMode = themeMode,
          accentPreset = accent,
          backgroundStyle = bgStyle,
          edgeLightingEnabled = edgeEnabled,
          edgeLightingBrightness = edgeBrightness,
          edgeLightingSpeed = edgeSpeed,
          animationsEnabled = animationsEnabled
        )
      }
    }
  }

  fun updateVoiceSettings(
    language: VoiceLanguageOption = settings.value.voiceLanguage,
    voiceName: String = settings.value.selectedVoiceName,
    rate: Float = settings.value.speechRate,
    pitch: Float = settings.value.speechPitch,
    autoSpeak: Boolean = settings.value.autoSpeakResponses,
    wakeEnabled: Boolean = settings.value.wakeWordEnabled,
    wakePhrase: String = settings.value.wakeWordPhrase,
    wakeSensitivity: Float = settings.value.wakeWordSensitivity
  ) {
    viewModelScope.launch {
      settingsStore.updateSettings {
        it.copy(
          voiceLanguage = language,
          selectedVoiceName = voiceName,
          speechRate = rate,
          speechPitch = pitch,
          autoSpeakResponses = autoSpeak,
          wakeWordEnabled = wakeEnabled,
          wakeWordPhrase = wakePhrase,
          wakeWordSensitivity = wakeSensitivity
        )
      }
    }
  }

  fun updateOfflineVoicePreference(preferOffline: Boolean) {
    viewModelScope.launch {
      settingsStore.updateSettings { it.copy(preferOfflineStt = preferOffline) }
    }
  }

  fun updateFloatingSettings(
    enabled: Boolean = settings.value.floatingAssistantEnabled,
    scale: Float = settings.value.floatingSizeScale,
    position: FloatingPosition = settings.value.floatingPosition,
    keepInBackground: Boolean = settings.value.keepRunningInBackground,
    lowPowerWake: Boolean = settings.value.lowPowerWakeMode
  ) {
    viewModelScope.launch {
      settingsStore.updateSettings {
        it.copy(
          floatingAssistantEnabled = enabled,
          floatingSizeScale = scale,
          floatingPosition = position,
          keepRunningInBackground = keepInBackground,
          lowPowerWakeMode = lowPowerWake
        )
      }
    }
  }

  // Service & Lifecycle controls
  fun activateFloatingBackgroundService(context: Context) {
    val s = settings.value
    if (!s.keepRunningInBackground && !s.floatingAssistantEnabled) return
    val showOverlay = s.floatingAssistantEnabled && Settings.canDrawOverlays(context)
    CuteAssistantService.start(
      context = context,
      showFloating = showOverlay,
      withMic = s.wakeWordEnabled,
      scale = s.floatingSizeScale,
      position = s.floatingPosition
    )
  }

  fun closeFloatingAssistant(context: Context) {
    CuteAssistantService.closeFloating(context)
    viewModelScope.launch {
      settingsStore.updateSettings { it.copy(edgeLightingEnabled = false) }
    }
    _events.tryEmit(UiEvent.ShowToast("Floating interface and edge lighting stopped"))
  }

  fun stopAssistantCompletely(context: Context) {
    localLlmEngine.let { viewModelScope.launch { it.stopGeneration() } }
    voiceManager.stopAllAndRelease()
    CuteAssistantService.stopAssistant(context)
    viewModelScope.launch {
      settingsStore.updateSettings { it.copy(wakeWordEnabled = false, edgeLightingEnabled = false) }
    }
    AssistantRuntimeBus.setCoreState(AiCoreState.SLEEPING)
    _events.tryEmit(UiEvent.ShowToast("CUTE AI service & microphone monitoring stopped"))
  }

  fun clearConversationHistory() {
    viewModelScope.launch {
      localRepo.clearAllLocalData()
      _activeConversationId.value = null
      _events.tryEmit(UiEvent.ShowToast("Local conversation and search history cleared"))
    }
  }

  fun clearAllLocalData(context: Context) {
    viewModelScope.launch {
      stopAssistantCompletely(context)
      localLlmEngine.unloadModel()
      localRepo.clearAllLocalData()
      vault.clearAll()
      settingsStore.clearAllSettings()
      _gmailConnected.value = false
      _gmailEmail.value = ""
      _gmailMessages.value = emptyList()
      _activeConversationId.value = null
      _events.tryEmit(UiEvent.ShowToast("All local CUTE AI data cleared"))
    }
  }
}
