package com.example.navigation

import android.content.Context
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.example.ui.screens.ActiveAiModelDetailScreen
import com.example.ui.screens.AnimeCompanionDetailScreen
import com.example.ui.screens.AppearanceDetailScreen
import com.example.ui.screens.AutoSwitchingDetailScreen
import com.example.ui.screens.BackgroundAssistantDetailScreen
import com.example.ui.screens.ConversationMemoryDetailScreen
import com.example.ui.screens.CuteModelStoreTab
import com.example.ui.screens.DefaultAssistantDetailScreen
import com.example.ui.screens.LocalModelManagerSection
import com.example.ui.screens.OfflineAiModeDetailScreen
import com.example.ui.screens.OfflineVoiceDetailScreen
import com.example.ui.screens.OnlineAiModeDetailScreen
import com.example.ui.screens.PerformanceRamDetailScreen
import com.example.ui.screens.PrivacyPermissionsDetailScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SettingsSubScreenScaffold
import com.example.ui.screens.StorageManagementDetailScreen
import com.example.ui.screens.VoiceLanguageDetailScreen
import com.example.ui.screens.WakeWordDetailScreen
import com.example.viewmodel.CuteViewModel
import com.example.viewmodel.ExploreSection

fun NavGraphBuilder.addSettingsGraphRoutes(
  navController: NavHostController,
  viewModel: CuteViewModel,
  hostContext: Context,
  onSetDefaultAssistantClick: () -> Unit,
  onOpenOverlayPermission: () -> Unit,
  onLaunchFloatingNow: () -> Unit,
  onRequestMicPermission: () -> Unit,
  onRequestCameraPermission: () -> Unit,
  onRequestContactsPermission: () -> Unit,
  onRequestNotificationPermission: () -> Unit,
  onNavigateExploreSection: (ExploreSection) -> Unit,
  onNavigateChat: () -> Unit
) {
  val popToSettingsHub: () -> Unit = {
    if (!navController.popBackStack()) {
      navController.navigate(CuteRoutes.SETTINGS_HUB) { launchSingleTop = true }
    }
  }

  composable(CuteRoutes.SETTINGS_HUB) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val providers by viewModel.providers.collectAsStateWithLifecycle()
    val networkStatus by viewModel.networkStatus.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val activeCompanion by viewModel.activeCompanion.collectAsStateWithLifecycle()
    val modelStates by viewModel.modelStates.collectAsStateWithLifecycle()
    val engineMetrics by viewModel.engineMetrics.collectAsStateWithLifecycle()
    val deviceCapabilities by viewModel.deviceCapabilities.collectAsStateWithLifecycle()
    val totalModelStorageBytes by viewModel.totalModelStorageBytes.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val defaultAssistantStatus by viewModel.defaultAssistantStatus.collectAsStateWithLifecycle()
    val isFloatingVisible by viewModel.isFloatingVisible.collectAsStateWithLifecycle()

    SettingsScreen(
      settings = settings,
      providers = providers,
      networkStatus = networkStatus,
      voiceState = voiceState,
      activeCompanion = activeCompanion,
      modelStates = modelStates,
      engineMetrics = engineMetrics,
      deviceCapabilities = deviceCapabilities,
      totalModelStorageBytes = totalModelStorageBytes,
      memories = memories,
      conversationsCount = conversations.size,
      defaultAssistantStatus = defaultAssistantStatus,
      isFloatingVisible = isFloatingVisible,
      onNavigateToSection = { section ->
        navController.navigate(section.route) {
          launchSingleTop = true
        }
      }
    )
  }

  composable(CuteRoutes.SETTINGS_MODEL_STORE) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val networkStatus by viewModel.networkStatus.collectAsStateWithLifecycle()
    val modelStates by viewModel.modelStates.collectAsStateWithLifecycle()
    val engineMetrics by viewModel.engineMetrics.collectAsStateWithLifecycle()
    val deviceCapabilities by viewModel.deviceCapabilities.collectAsStateWithLifecycle()
    val totalStorageBytes by viewModel.totalModelStorageBytes.collectAsStateWithLifecycle()

    SettingsSubScreenScaffold(
      title = "Cute AI Model Store",
      subtitle = "Download Gemma, Qwen, Phi & SmolLM individually",
      onBack = popToSettingsHub
    ) {
      CuteModelStoreTab(
        settings = settings,
        networkStatus = networkStatus,
        modelStates = modelStates,
        engineMetrics = engineMetrics,
        deviceCapabilities = deviceCapabilities,
        totalStorageBytes = totalStorageBytes,
        onSetOperatingMode = { viewModel.setOperatingMode(it) },
        onDownloadModel = { viewModel.downloadLocalModel(it) },
        onPauseDownload = { viewModel.pauseLocalModelDownload(it) },
        onCancelDownload = { viewModel.cancelLocalModelDownload(it) },
        onLoadModel = { viewModel.loadLocalModel(it) },
        onUnloadModel = { viewModel.unloadLocalModel() },
        onDeleteModel = { viewModel.deleteLocalModel(it) },
        onSetDefaultModel = { viewModel.setDefaultLocalModel(it) }
      )
    }
  }

  composable(CuteRoutes.SETTINGS_MODEL_MANAGER) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val modelStates by viewModel.modelStates.collectAsStateWithLifecycle()
    val engineMetrics by viewModel.engineMetrics.collectAsStateWithLifecycle()
    val deviceCapabilities by viewModel.deviceCapabilities.collectAsStateWithLifecycle()
    val totalStorageBytes by viewModel.totalModelStorageBytes.collectAsStateWithLifecycle()

    SettingsSubScreenScaffold(
      title = "Local AI Model Manager",
      subtitle = "Manage installed GGUF models & fallback",
      onBack = popToSettingsHub
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
      ) {
        item {
          LocalModelManagerSection(
            settings = settings,
            modelStates = modelStates,
            engineMetrics = engineMetrics,
            deviceCapabilities = deviceCapabilities,
            totalStorageBytes = totalStorageBytes,
            onSetOperatingMode = { viewModel.setOperatingMode(it) },
            onUpdateInferenceConfig = { ctx, thr, fb -> viewModel.updateLocalInferenceSettings(ctx, thr, fb) },
            onLoadModel = { viewModel.loadLocalModel(it) },
            onUnloadModel = { viewModel.unloadLocalModel() },
            onDeleteModel = { viewModel.deleteLocalModel(it) },
            onSetDefaultModel = { viewModel.setDefaultLocalModel(it) },
            onOpenModelStore = {
              navController.navigate(CuteRoutes.SETTINGS_MODEL_STORE) { launchSingleTop = true }
            }
          )
        }
      }
    }
  }

  composable(CuteRoutes.SETTINGS_ACTIVE_MODEL) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val providers by viewModel.providers.collectAsStateWithLifecycle()
    val modelStates by viewModel.modelStates.collectAsStateWithLifecycle()
    val engineMetrics by viewModel.engineMetrics.collectAsStateWithLifecycle()
    val networkStatus by viewModel.networkStatus.collectAsStateWithLifecycle()

    ActiveAiModelDetailScreen(
      settings = settings,
      providers = providers,
      modelStates = modelStates,
      engineMetrics = engineMetrics,
      networkStatus = networkStatus,
      onSetOperatingMode = { viewModel.setOperatingMode(it) },
      onSetDefaultProvider = { viewModel.setDefaultProvider(it) },
      onLoadLocalModel = { viewModel.loadLocalModel(it) },
      onUnloadLocalModel = { viewModel.unloadLocalModel() },
      onSetDefaultLocalModel = { viewModel.setDefaultLocalModel(it) },
      onOpenModelStore = {
        navController.navigate(CuteRoutes.SETTINGS_MODEL_STORE) { launchSingleTop = true }
      },
      onBack = popToSettingsHub
    )
  }

  composable(CuteRoutes.SETTINGS_OFFLINE_MODE) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val modelStates by viewModel.modelStates.collectAsStateWithLifecycle()
    val engineMetrics by viewModel.engineMetrics.collectAsStateWithLifecycle()

    OfflineAiModeDetailScreen(
      settings = settings,
      modelStates = modelStates,
      engineMetrics = engineMetrics,
      onSetOperatingMode = { viewModel.setOperatingMode(it) },
      onLoadLocalModel = { viewModel.loadLocalModel(it) },
      onOpenModelStore = {
        navController.navigate(CuteRoutes.SETTINGS_MODEL_STORE) { launchSingleTop = true }
      },
      onBack = popToSettingsHub
    )
  }

  composable(CuteRoutes.SETTINGS_ONLINE_MODE) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val providers by viewModel.providers.collectAsStateWithLifecycle()
    val testingProvider by viewModel.testingProvider.collectAsStateWithLifecycle()
    val networkStatus by viewModel.networkStatus.collectAsStateWithLifecycle()

    OnlineAiModeDetailScreen(
      settings = settings,
      providers = providers,
      testingProvider = testingProvider,
      networkStatus = networkStatus,
      onSetOperatingMode = { viewModel.setOperatingMode(it) },
      onSaveProvider = { type, key, en, url, model, tok, temp ->
        viewModel.saveProviderConfig(type, key, en, url, model, tok, temp)
      },
      onRemoveProviderKey = { viewModel.removeProviderKey(it) },
      onTestProvider = { cfg, key -> viewModel.testProviderConnection(cfg, key) },
      onSetDefaultProvider = { viewModel.setDefaultProvider(it) },
      onBack = popToSettingsHub
    )
  }

  composable(CuteRoutes.SETTINGS_AUTO_SWITCHING) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val networkStatus by viewModel.networkStatus.collectAsStateWithLifecycle()
    val engineMetrics by viewModel.engineMetrics.collectAsStateWithLifecycle()

    AutoSwitchingDetailScreen(
      settings = settings,
      networkStatus = networkStatus,
      engineMetrics = engineMetrics,
      onSetOperatingMode = { viewModel.setOperatingMode(it) },
      onUpdateInferenceConfig = { ctx, thr, fb -> viewModel.updateLocalInferenceSettings(ctx, thr, fb) },
      onBack = popToSettingsHub
    )
  }

  composable(CuteRoutes.SETTINGS_MEMORY_HISTORY) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()

    ConversationMemoryDetailScreen(
      settings = settings,
      memories = memories,
      conversations = conversations,
      onUpdateMemorySettings = { en, st -> viewModel.updateMemorySettings(en, st) },
      onAddMemory = { cat, txt -> viewModel.addManualMemory(cat, txt) },
      onDeleteMemory = { viewModel.deleteMemory(it) },
      onClearMemories = { viewModel.clearAllMemories() },
      onSelectConversationAndOpenChat = { id ->
        viewModel.selectConversation(id)
        onNavigateChat()
      },
      onDeleteConversation = { viewModel.deleteConversation(it) },
      onClearHistory = { viewModel.clearConversationHistory() },
      onBack = popToSettingsHub
    )
  }

  composable(CuteRoutes.SETTINGS_VOICE_LANGUAGE) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()

    VoiceLanguageDetailScreen(
      settings = settings,
      voiceState = voiceState,
      onUpdateVoice = { lang, vName, rate, pitch, autoSpeak, wakeOn, phrase, sens ->
        viewModel.updateVoiceSettings(lang, vName, rate, pitch, autoSpeak, wakeOn, phrase, sens)
      },
      onBack = popToSettingsHub
    )
  }

  composable(CuteRoutes.SETTINGS_OFFLINE_VOICE) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()

    OfflineVoiceDetailScreen(
      settings = settings,
      voiceState = voiceState,
      onTogglePreferOfflineStt = { viewModel.updateOfflineVoicePreference(it) },
      onOpenOfflineVoicePacks = { viewModel.openOfflineVoicePackInstall() },
      onBack = popToSettingsHub
    )
  }

  composable(CuteRoutes.SETTINGS_DEFAULT_ASSISTANT) {
    val defaultAssistantStatus by viewModel.defaultAssistantStatus.collectAsStateWithLifecycle()

    DefaultAssistantDetailScreen(
      defaultAssistantStatus = defaultAssistantStatus,
      onSetDefaultAssistantClick = onSetDefaultAssistantClick,
      onOpenSystemAssistantSettings = { viewModel.openSystemAssistantSettings() },
      onBack = popToSettingsHub
    )
  }

  composable(CuteRoutes.SETTINGS_BACKGROUND_ASSISTANT) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isFloatingVisible by viewModel.isFloatingVisible.collectAsStateWithLifecycle()
    val isServiceRunning by viewModel.isServiceRunning.collectAsStateWithLifecycle()

    BackgroundAssistantDetailScreen(
      settings = settings,
      isFloatingVisible = isFloatingVisible,
      isServiceRunning = isServiceRunning,
      onUpdateFloating = { en, sc, pos, bg, lp ->
        viewModel.updateFloatingSettings(en, sc, pos, bg, lp)
      },
      onOpenOverlayPermission = onOpenOverlayPermission,
      onLaunchFloatingNow = onLaunchFloatingNow,
      onCloseFloating = { viewModel.closeFloatingAssistant(hostContext) },
      onOpenBatterySettings = { viewModel.openSystemSettings("battery") },
      onStopAssistant = { viewModel.stopAssistantCompletely(hostContext) },
      onBack = popToSettingsHub
    )
  }

  composable(CuteRoutes.SETTINGS_WAKE_WORD) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    WakeWordDetailScreen(
      settings = settings,
      onUpdateVoice = { lang, vName, rate, pitch, autoSpeak, wakeOn, phrase, sens ->
        viewModel.updateVoiceSettings(lang, vName, rate, pitch, autoSpeak, wakeOn, phrase, sens)
      },
      onUpdateFloating = { en, sc, pos, bg, lp ->
        viewModel.updateFloatingSettings(en, sc, pos, bg, lp)
      },
      onRequestMicPermission = onRequestMicPermission,
      onBack = popToSettingsHub
    )
  }

  composable(CuteRoutes.SETTINGS_PERFORMANCE_RAM) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val engineMetrics by viewModel.engineMetrics.collectAsStateWithLifecycle()
    val deviceCapabilities by viewModel.deviceCapabilities.collectAsStateWithLifecycle()

    PerformanceRamDetailScreen(
      settings = settings,
      engineMetrics = engineMetrics,
      deviceCapabilities = deviceCapabilities,
      onUpdateInferenceConfig = { ctx, thr, fb -> viewModel.updateLocalInferenceSettings(ctx, thr, fb) },
      onUnloadLocalModel = { viewModel.unloadLocalModel() },
      onBack = popToSettingsHub
    )
  }

  composable(CuteRoutes.SETTINGS_STORAGE) {
    val modelStates by viewModel.modelStates.collectAsStateWithLifecycle()
    val deviceCapabilities by viewModel.deviceCapabilities.collectAsStateWithLifecycle()
    val totalStorageBytes by viewModel.totalModelStorageBytes.collectAsStateWithLifecycle()

    StorageManagementDetailScreen(
      modelStates = modelStates,
      deviceCapabilities = deviceCapabilities,
      totalModelStorageBytes = totalStorageBytes,
      onDeleteLocalModel = { viewModel.deleteLocalModel(it) },
      onClearHistory = { viewModel.clearConversationHistory() },
      onClearAllData = { viewModel.clearAllLocalData(hostContext) },
      onBack = popToSettingsHub
    )
  }

  composable(CuteRoutes.SETTINGS_PRIVACY_PERMISSIONS) {
    val gmailConnected by viewModel.gmailConnected.collectAsStateWithLifecycle()
    val gmailEmail by viewModel.gmailEmail.collectAsStateWithLifecycle()

    PrivacyPermissionsDetailScreen(
      gmailConnected = gmailConnected,
      gmailEmail = gmailEmail,
      onOpenGmailTab = { onNavigateExploreSection(ExploreSection.GMAIL) },
      onOpenOverlayPermission = onOpenOverlayPermission,
      onRequestMicPermission = onRequestMicPermission,
      onRequestCameraPermission = onRequestCameraPermission,
      onRequestContactsPermission = onRequestContactsPermission,
      onRequestNotificationPermission = onRequestNotificationPermission,
      onBack = popToSettingsHub
    )
  }

  composable(CuteRoutes.SETTINGS_APPEARANCE) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    AppearanceDetailScreen(
      settings = settings,
      onUpdateAppearance = { t, a, b, ee, eb, es, anim ->
        viewModel.updateAppearance(t, a, b, ee, eb, es, anim)
      },
      onBack = popToSettingsHub
    )
  }

  composable(CuteRoutes.SETTINGS_ANIME_COMPANIONS) {
    val activeCompanion by viewModel.activeCompanion.collectAsStateWithLifecycle()

    AnimeCompanionDetailScreen(
      activeCompanion = activeCompanion,
      onOpenAnimeLibrary = { onNavigateExploreSection(ExploreSection.ANIME) },
      onBack = popToSettingsHub
    )
  }
}
