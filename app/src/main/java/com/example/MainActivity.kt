package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.assistant.CuteVoiceInteractionService
import com.example.assistant.DefaultAssistantHelper
import com.example.model.AiCoreState
import com.example.navigation.CuteRoutes
import com.example.navigation.addSettingsGraphRoutes
import com.example.ui.components.EdgeLightingOverlay
import com.example.ui.components.VideoPlayerModal
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.CuteAiTheme
import com.example.ui.theme.CuteCrimson
import com.example.ui.theme.CuteDeepCrimson
import com.example.ui.theme.CuteEmerald
import com.example.ui.theme.CuteObsidian
import com.example.ui.theme.CuteRosePink
import com.example.viewmodel.AppTab
import com.example.viewmodel.CuteViewModel
import com.example.viewmodel.ExploreSection
import com.example.viewmodel.UiEvent

class MainActivity : ComponentActivity() {

  private val viewModel: CuteViewModel by viewModels()

  private val micPermissionLauncher = registerForActivityResult(
    ActivityResultContracts.RequestPermission()
  ) { granted ->
    if (granted) {
      viewModel.startListening()
    } else {
      Toast.makeText(this, "Microphone permission denied", Toast.LENGTH_SHORT).show()
    }
  }

  private val cameraPermissionLauncher = registerForActivityResult(
    ActivityResultContracts.RequestPermission()
  ) { granted ->
    if (granted) {
      viewModel.openCameraAction()
    } else {
      Toast.makeText(this, "Camera permission denied", Toast.LENGTH_SHORT).show()
    }
  }

  private val contactsPermissionLauncher = registerForActivityResult(
    ActivityResultContracts.RequestPermission()
  ) { granted ->
    if (granted) {
      viewModel.loadContacts("")
    } else {
      Toast.makeText(this, "Contacts permission denied", Toast.LENGTH_SHORT).show()
    }
  }

  private val notificationPermissionLauncher = registerForActivityResult(
    ActivityResultContracts.RequestPermission()
  ) { _ -> }

  private val defaultAssistantLauncher = registerForActivityResult(
    ActivityResultContracts.StartActivityForResult()
  ) {
    viewModel.refreshDefaultAssistantStatus()
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    handleIncomingIntent(intent)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) {
      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    setContent {
      val settings by viewModel.settings.collectAsStateWithLifecycle()
      val networkStatus by viewModel.networkStatus.collectAsStateWithLifecycle()
      val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
      val coreState by viewModel.coreState.collectAsStateWithLifecycle()
      val voiceAmplitude by viewModel.voiceAmplitude.collectAsStateWithLifecycle()
      val captionText by viewModel.captionText.collectAsStateWithLifecycle()
      val isFloatingVisible by viewModel.isFloatingVisible.collectAsStateWithLifecycle()
      val isServiceRunning by viewModel.isServiceRunning.collectAsStateWithLifecycle()
      val activeCompanion by viewModel.activeCompanion.collectAsStateWithLifecycle()
      val modelStates by viewModel.modelStates.collectAsStateWithLifecycle()
      val engineMetrics by viewModel.engineMetrics.collectAsStateWithLifecycle()
      val deviceCapabilities by viewModel.deviceCapabilities.collectAsStateWithLifecycle()
      val totalModelStorageBytes by viewModel.totalModelStorageBytes.collectAsStateWithLifecycle()
      val conversations by viewModel.conversations.collectAsStateWithLifecycle()
      val activeConvId by viewModel.activeConversationId.collectAsStateWithLifecycle()
      val messages by viewModel.activeMessages.collectAsStateWithLifecycle()
      val isSending by viewModel.isSendingMessage.collectAsStateWithLifecycle()
      val streamingResponse by viewModel.streamingResponse.collectAsStateWithLifecycle()
      val webResults by viewModel.webResults.collectAsStateWithLifecycle()
      val webSummary by viewModel.webSummary.collectAsStateWithLifecycle()
      val isSearchingWeb by viewModel.isSearchingWeb.collectAsStateWithLifecycle()
      val videoResults by viewModel.videoResults.collectAsStateWithLifecycle()
      val isSearchingVideos by viewModel.isSearchingVideos.collectAsStateWithLifecycle()
      val activeVideo by viewModel.activeVideo.collectAsStateWithLifecycle()
      val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
      val gmailConnected by viewModel.gmailConnected.collectAsStateWithLifecycle()
      val gmailEmail by viewModel.gmailEmail.collectAsStateWithLifecycle()
      val gmailMessages by viewModel.gmailMessages.collectAsStateWithLifecycle()
      val gmailLoading by viewModel.gmailLoading.collectAsStateWithLifecycle()
      val gmailError by viewModel.gmailError.collectAsStateWithLifecycle()
      val gmailSummary by viewModel.gmailSummary.collectAsStateWithLifecycle()
      val contacts by viewModel.contacts.collectAsStateWithLifecycle()
      val reminders by viewModel.reminders.collectAsStateWithLifecycle()

      val navController = rememberNavController()
      val navBackStackEntry by navController.currentBackStackEntryAsState()
      val currentRoute = navBackStackEntry?.destination?.route ?: CuteRoutes.HOME
      var exploreSection by rememberSaveable { mutableStateOf(ExploreSection.MODELS) }

      val activeTab = when {
        currentRoute == CuteRoutes.CHAT -> AppTab.CHAT
        currentRoute == CuteRoutes.EXPLORE -> AppTab.EXPLORE
        currentRoute == CuteRoutes.SETTINGS_HUB || currentRoute.startsWith("settings/") -> AppTab.SETTINGS
        else -> AppTab.HOME
      }

      val context = LocalContext.current

      val navigateToTopTab: (AppTab, ExploreSection?) -> Unit = { tab, sec ->
        if (sec != null) exploreSection = sec
        val targetRoute = when (tab) {
          AppTab.HOME -> CuteRoutes.HOME
          AppTab.CHAT -> CuteRoutes.CHAT
          AppTab.EXPLORE -> CuteRoutes.EXPLORE
          AppTab.SETTINGS -> CuteRoutes.SETTINGS_HUB
        }
        if (tab == AppTab.SETTINGS && currentRoute.startsWith("settings/")) {
          navController.popBackStack(CuteRoutes.SETTINGS_HUB, inclusive = false)
        } else {
          navController.navigate(targetRoute) {
            popUpTo(CuteRoutes.HOME) { saveState = (tab != AppTab.SETTINGS) }
            launchSingleTop = true
            restoreState = (tab != AppTab.SETTINGS)
          }
        }
      }

      LaunchedEffect(Unit) {
        viewModel.events.collect { ev ->
          when (ev) {
            is UiEvent.ShowToast -> Toast.makeText(context, ev.message, Toast.LENGTH_SHORT).show()
            UiEvent.RequestMicPermission -> micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            UiEvent.RequestCameraPermissionAndOpen -> cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            UiEvent.RequestContactsPermission -> contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
            is UiEvent.NavigateTo -> {
              if (!ev.route.isNullOrBlank()) {
                navController.navigate(ev.route) { launchSingleTop = true }
              } else {
                navigateToTopTab(ev.tab, ev.exploreSection)
              }
            }
          }
        }
      }

      val requestVoiceStart = {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
          viewModel.startListening()
        } else {
          micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
      }

      val openOverlaySettings = {
        val intent = Intent(
          Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
          Uri.parse("package:$packageName")
        )
        startActivity(intent)
      }

      val launchFloatingOrRequest = {
        if (Settings.canDrawOverlays(this)) {
          viewModel.activateFloatingBackgroundService(this)
          Toast.makeText(this, "Dynamic Island Floating Assistant active", Toast.LENGTH_SHORT).show()
        } else {
          Toast.makeText(this, "Please grant Display over other apps permission", Toast.LENGTH_LONG).show()
          openOverlaySettings()
        }
      }

      // Back button behavior: pop Settings sub-screens -> Settings Hub -> Home; on Home, launch Floating Dynamic Island & move to background if enabled
      BackHandler(enabled = currentRoute == CuteRoutes.HOME) {
        if (settings.keepRunningInBackground && settings.floatingAssistantEnabled) {
          viewModel.activateFloatingBackgroundService(this)
        }
        moveTaskToBack(true)
      }

      CuteAiTheme(
        themeMode = settings.themeMode,
        accentPreset = settings.accentPreset
      ) {
        Box(modifier = Modifier.fillMaxSize()) {
          Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
              CuteBottomNavigationBar(
                currentTab = activeTab,
                isListening = voiceState.isListening,
                coreState = coreState,
                onSelectTab = { tab -> navigateToTopTab(tab, null) },
                onCentralVoiceClick = {
                  if (voiceState.isListening) viewModel.stopListening() else requestVoiceStart()
                }
              )
            }
          ) { innerPadding ->
            NavHost(
              navController = navController,
              startDestination = CuteRoutes.HOME,
              modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(innerPadding)
            ) {
              composable(CuteRoutes.HOME) {
                HomeScreen(
                  settings = settings,
                  coreState = coreState,
                  voiceAmplitude = voiceAmplitude,
                  captionText = captionText,
                  networkStatus = networkStatus,
                  voiceState = voiceState,
                  activeCompanion = activeCompanion,
                  engineMetrics = engineMetrics,
                  isSendingMessage = isSending,
                  isFloatingVisible = isFloatingVisible,
                  isServiceRunning = isServiceRunning,
                  onSendMessage = { viewModel.sendUserMessage(it) },
                  onStartListening = requestVoiceStart,
                  onStopListening = { viewModel.stopListening() },
                  onPauseSpeaking = { viewModel.pauseSpeaking() },
                  onResumeSpeaking = { viewModel.resumeSpeaking() },
                  onRepeatAnswer = { viewModel.repeatLastAnswer() },
                  onStopSpeaking = { viewModel.stopSpeaking() },
                  onStopGenerating = { viewModel.stopGenerating() },
                  onToggleCoreCompanion = { viewModel.toggleCoreCompanionMode() },
                  onNavigate = navigateToTopTab,
                  onOpenCamera = { viewModel.openCameraAction() },
                  onQuickAlarm = { viewModel.setAlarm(7, 0, "CUTE AI Alarm") },
                  onStartFloating = launchFloatingOrRequest,
                  onCloseFloating = { viewModel.closeFloatingAssistant(this@MainActivity) },
                  onStopAssistant = { viewModel.stopAssistantCompletely(this@MainActivity) }
                )
              }

              composable(CuteRoutes.CHAT) {
                ChatScreen(
                  conversations = conversations,
                  activeConversationId = activeConvId,
                  messages = messages,
                  isSending = isSending,
                  streamingResponse = streamingResponse,
                  operatingMode = settings.operatingMode,
                  engineMetrics = engineMetrics,
                  voiceState = voiceState,
                  networkStatus = networkStatus,
                  activeProvider = settings.defaultProvider,
                  activeCompanion = activeCompanion,
                  onNewConversation = { viewModel.createNewConversation() },
                  onSelectConversation = { viewModel.selectConversation(it) },
                  onDeleteConversation = { viewModel.deleteConversation(it) },
                  onSendMessage = { viewModel.sendUserMessage(it) },
                  onStopGenerating = { viewModel.stopGenerating() },
                  onStartListening = requestVoiceStart,
                  onStopListening = { viewModel.stopListening() },
                  onSpeakText = { viewModel.voiceManager.speak(it) },
                  onPauseSpeaking = { viewModel.pauseSpeaking() },
                  onResumeSpeaking = { viewModel.resumeSpeaking() },
                  onRepeatAnswer = { viewModel.repeatLastAnswer() },
                  onStopSpeaking = { viewModel.stopSpeaking() },
                  onCopyText = { viewModel.copyText(it) },
                  onShareText = { viewModel.shareText(it) },
                  onOpenLink = { viewModel.openExternalUrl(it) },
                  onOpenModelStore = {
                    navController.navigate(CuteRoutes.SETTINGS_MODEL_STORE) { launchSingleTop = true }
                  }
                )
              }

              composable(CuteRoutes.EXPLORE) {
                ExploreScreen(
                  activeSection = exploreSection,
                  onSelectSection = { exploreSection = it },
                  settings = settings,
                  networkStatus = networkStatus,
                  activeCompanion = activeCompanion,
                  modelStates = modelStates,
                  engineMetrics = engineMetrics,
                  deviceCapabilities = deviceCapabilities,
                  totalModelStorageBytes = totalModelStorageBytes,
                  webResults = webResults,
                  webSummary = webSummary,
                  isSearchingWeb = isSearchingWeb,
                  videoResults = videoResults,
                  isSearchingVideos = isSearchingVideos,
                  searchHistory = searchHistory,
                  gmailConnected = gmailConnected,
                  gmailEmail = gmailEmail,
                  gmailMessages = gmailMessages,
                  gmailLoading = gmailLoading,
                  gmailError = gmailError,
                  gmailSummary = gmailSummary,
                  contacts = contacts,
                  reminders = reminders,
                  onSetOperatingMode = { viewModel.setOperatingMode(it) },
                  onDownloadModel = { viewModel.downloadLocalModel(it) },
                  onPauseModelDownload = { viewModel.pauseLocalModelDownload(it) },
                  onCancelModelDownload = { viewModel.cancelLocalModelDownload(it) },
                  onLoadModel = { viewModel.loadLocalModel(it) },
                  onUnloadModel = { viewModel.unloadLocalModel() },
                  onDeleteModel = { viewModel.deleteLocalModel(it) },
                  onSetDefaultModel = { viewModel.setDefaultLocalModel(it) },
                  onRunWebSearch = { viewModel.runWebSearch(it) },
                  onRunVideoSearch = { viewModel.runVideoSearch(it) },
                  onPlayVideo = { viewModel.openVideoPlayer(it) },
                  onOpenExternalUrl = { viewModel.openExternalUrl(it) },
                  onClearSearchHistory = { viewModel.clearConversationHistory() },
                  onSelectCompanion = { viewModel.selectCompanion(it) },
                  onUpdateCompanionCustomization = { sc, bg, anim -> viewModel.updateCompanionCustomization(sc, bg, anim) },
                  onConnectGmail = { viewModel.connectGmail(it) },
                  onRefreshGmail = { viewModel.refreshGmailInbox(it) },
                  onSummarizeEmail = { viewModel.summarizeEmailWithAi(it) },
                  onCreateDraft = { to, subj, body -> viewModel.createGmailDraft(to, subj, body) },
                  onSendEmail = { to, subj, body, tid -> viewModel.sendGmailMessage(to, subj, body, tid) },
                  onArchiveEmail = { viewModel.archiveGmailMessage(it) },
                  onDisconnectGmail = { viewModel.disconnectGmail() },
                  onLaunchApp = { viewModel.launchApp(it) },
                  onOpenSystemSettings = { viewModel.openSystemSettings(it) },
                  onSetAlarm = { h, m, lbl -> viewModel.setAlarm(h, m, lbl) },
                  onOpenCamera = { viewModel.openCameraAction() },
                  onOpenGallery = { viewModel.openGalleryAction() },
                  onToggleFlashlight = { viewModel.toggleFlashlightAction(it) },
                  onAdjustVolume = { viewModel.adjustVolumeAction(it) },
                  onControlMedia = { viewModel.controlMediaAction(it) },
                  onLoadContacts = { viewModel.loadContacts(it) },
                  onDialContact = { viewModel.dialContact(it) },
                  onAddReminder = { t, d -> viewModel.addOfflineReminder(t, d) },
                  onToggleReminder = { id, c -> viewModel.toggleReminder(id, c) },
                  onDeleteReminder = { viewModel.deleteReminder(it) },
                  onStartVoiceInput = requestVoiceStart
                )
              }

              addSettingsGraphRoutes(
                navController = navController,
                viewModel = viewModel,
                hostContext = this@MainActivity,
                onSetDefaultAssistantClick = {
                  val roleIntent = DefaultAssistantHelper.createRequestRoleOrSettingsIntent(this@MainActivity)
                  runCatching { defaultAssistantLauncher.launch(roleIntent) }
                    .onFailure { viewModel.openSystemAssistantSettings() }
                },
                onOpenOverlayPermission = openOverlaySettings,
                onLaunchFloatingNow = launchFloatingOrRequest,
                onRequestMicPermission = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                onRequestCameraPermission = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                onRequestContactsPermission = { contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS) },
                onRequestNotificationPermission = {
                  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  }
                },
                onNavigateExploreSection = { section -> navigateToTopTab(AppTab.EXPLORE, section) },
                onNavigateChat = { navigateToTopTab(AppTab.CHAT, null) }
              )
            }
          }

          activeVideo?.let { vid ->
            VideoPlayerModal(
              video = vid,
              onDismiss = { viewModel.closeVideoPlayer() },
              onOpenExternal = { url -> viewModel.openExternalUrl(url) }
            )
          }

          EdgeLightingOverlay(
            enabled = settings.edgeLightingEnabled,
            coreState = coreState,
            brightness = settings.edgeLightingBrightness,
            speedMultiplier = settings.edgeLightingSpeed,
            voiceAmplitude = voiceAmplitude,
            animationsEnabled = settings.animationsEnabled
          )
        }
      }
    }
  }

  override fun onResume() {
    super.onResume()
    viewModel.refreshDefaultAssistantStatus()
    viewModel.refreshModelTelemetry()
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    handleIncomingIntent(intent)
  }

  private fun handleIncomingIntent(intent: Intent?) {
    if (intent == null) return
    val data = intent.data
    if (data != null && data.scheme == "com.aistudio.cuteai.vrmxkp" && data.path == "/oauth2redirect") {
      viewModel.handleOAuthRedirect(data)
      return
    }
    val isAssistLaunch = intent.action == Intent.ACTION_ASSIST ||
      intent.action == Intent.ACTION_VOICE_COMMAND ||
      intent.getBooleanExtra(CuteVoiceInteractionService.EXTRA_START_VOICE, false)
    if (isAssistLaunch) {
      if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
        viewModel.startListening()
      } else {
        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
      }
    }
  }
}

@Composable
fun CuteBottomNavigationBar(
  currentTab: AppTab,
  isListening: Boolean,
  coreState: AiCoreState,
  onSelectTab: (AppTab) -> Unit,
  onCentralVoiceClick: () -> Unit
) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .navigationBarsPadding(),
    contentAlignment = Alignment.BottomCenter
  ) {
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
      color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
      shadowElevation = 14.dp,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(68.dp)
          .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
      ) {
        NavTabItem(
          label = "Home",
          selectedIcon = Icons.Rounded.Home,
          unselectedIcon = Icons.Outlined.Home,
          selected = currentTab == AppTab.HOME,
          testTag = "nav_home",
          onClick = { onSelectTab(AppTab.HOME) }
        )
        NavTabItem(
          label = "Chat",
          selectedIcon = Icons.Rounded.ChatBubble,
          unselectedIcon = Icons.Outlined.ChatBubbleOutline,
          selected = currentTab == AppTab.CHAT,
          testTag = "nav_chat",
          onClick = { onSelectTab(AppTab.CHAT) }
        )

        Spacer(modifier = Modifier.width(68.dp))

        NavTabItem(
          label = "Explore",
          selectedIcon = Icons.Rounded.Explore,
          unselectedIcon = Icons.Outlined.Explore,
          selected = currentTab == AppTab.EXPLORE,
          testTag = "nav_explore",
          onClick = { onSelectTab(AppTab.EXPLORE) }
        )
        NavTabItem(
          label = "Settings",
          selectedIcon = Icons.Rounded.Settings,
          unselectedIcon = Icons.Outlined.Settings,
          selected = currentTab == AppTab.SETTINGS,
          testTag = "nav_settings",
          onClick = { onSelectTab(AppTab.SETTINGS) }
        )
      }
    }

    Surface(
      modifier = Modifier
        .offset(y = (-18).dp)
        .size(66.dp)
        .shadow(14.dp, CircleShape, ambientColor = CuteCrimson, spotColor = CuteRosePink)
        .testTag("nav_central_voice"),
      shape = CircleShape,
      border = BorderStroke(
        width = 2.5.dp,
        brush = Brush.linearGradient(
          colors = if (isListening) listOf(CuteEmerald, Color.White, CuteEmerald)
          else listOf(CuteRosePink, CuteCrimson, Color(0xFFFF85A2))
        )
      ),
      color = CuteObsidian,
      onClick = onCentralVoiceClick
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.radialGradient(
              colors = if (isListening) {
                listOf(CuteEmerald.copy(alpha = 0.7f), CuteObsidian)
              } else {
                listOf(CuteDeepCrimson, CuteObsidian)
              }
            )
          ),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
          contentDescription = stringResource(R.string.cd_voice_assistant),
          tint = Color.White,
          modifier = Modifier.size(28.dp)
        )
      }
    }
  }
}

@Composable
private fun NavTabItem(
  label: String,
  selectedIcon: ImageVector,
  unselectedIcon: ImageVector,
  selected: Boolean,
  testTag: String,
  onClick: () -> Unit
) {
  Column(
    modifier = Modifier
      .testTag(testTag)
      .clickable(onClick = onClick)
      .padding(horizontal = 10.dp, vertical = 6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center
  ) {
    if (selected) {
      Box(
        modifier = Modifier
          .width(20.dp)
          .height(3.dp)
          .background(CuteCrimson, RoundedCornerShape(2.dp))
      )
      Spacer(Modifier.height(4.dp))
    } else {
      Spacer(Modifier.height(7.dp))
    }
    Icon(
      imageVector = if (selected) selectedIcon else unselectedIcon,
      contentDescription = label,
      tint = if (selected) CuteCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(22.dp)
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
      color = if (selected) CuteCrimson else MaterialTheme.colorScheme.onSurfaceVariant
    )
  }
}
