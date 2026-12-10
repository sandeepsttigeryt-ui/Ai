package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.assistant.DefaultAssistantStatus
import com.example.data.LocalModelCatalog
import com.example.data.local.MemoryEntryEntity
import com.example.model.AiProviderConfig
import com.example.model.AnimeCompanion
import com.example.model.AssistantSettings
import com.example.model.DeviceCapabilities
import com.example.model.LocalEngineMetrics
import com.example.model.LocalModelItemState
import com.example.model.LocalModelStatus
import com.example.model.NetworkStatus
import com.example.model.OperatingMode
import com.example.navigation.SettingsGroup
import com.example.navigation.SettingsSection
import com.example.ui.theme.CuteCrimson
import com.example.ui.theme.CuteEmerald
import com.example.voice.VoiceUiState

@Composable
fun SettingsScreen(
  settings: AssistantSettings,
  providers: List<AiProviderConfig>,
  networkStatus: NetworkStatus,
  voiceState: VoiceUiState,
  activeCompanion: AnimeCompanion,
  modelStates: List<LocalModelItemState>,
  engineMetrics: LocalEngineMetrics,
  deviceCapabilities: DeviceCapabilities,
  totalModelStorageBytes: Long,
  memories: List<MemoryEntryEntity>,
  conversationsCount: Int,
  defaultAssistantStatus: DefaultAssistantStatus,
  isFloatingVisible: Boolean,
  onNavigateToSection: (SettingsSection) -> Unit,
  modifier: Modifier = Modifier
) {
  val installedModelsCount = modelStates.count {
    it.status == LocalModelStatus.DOWNLOADED || it.status == LocalModelStatus.LOADED || it.status == LocalModelStatus.LOADING
  }
  val defaultLocalName = LocalModelCatalog.findById(settings.defaultLocalModelId)?.name
    ?: settings.defaultLocalModelId
  val activeCloudProvider = providers.firstOrNull { it.providerType == settings.defaultProvider }
  val activeBrainSummary = when (settings.operatingMode) {
    OperatingMode.OFFLINE -> engineMetrics.loadedModelName ?: "Local: $defaultLocalName"
    OperatingMode.ONLINE -> "${settings.defaultProvider.displayName} (${activeCloudProvider?.selectedModel ?: settings.defaultProvider.defaultModel})"
    OperatingMode.AUTOMATIC -> if (networkStatus.isOnline && activeCloudProvider?.hasApiKey == true) {
      "Cloud (${settings.defaultProvider.displayName}) + Local Fallback"
    } else {
      engineMetrics.loadedModelName ?: "Auto Local ($defaultLocalName)"
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Spacer(Modifier.height(8.dp))

    Row(
      modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column {
        Text(
          text = "CUTE AI Settings",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold
        )
        Text(
          text = "Models, Offline Brain, Voice, Assistant & System Controls",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
      Surface(
        shape = CircleShape,
        color = if (networkStatus.isOnline) CuteEmerald.copy(alpha = 0.14f) else CuteCrimson.copy(alpha = 0.14f)
      ) {
        Text(
          text = settings.operatingMode.shortLabel,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = if (networkStatus.isOnline) CuteEmerald else CuteCrimson,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
      }
    }

    Spacer(Modifier.height(10.dp))

    LazyColumn(
      modifier = Modifier.weight(1f).fillMaxWidth().widthIn(max = 600.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      contentPadding = PaddingValues(bottom = 28.dp)
    ) {
      // Live AI Status Summary Card
      item {
        Surface(
          shape = RoundedCornerShape(24.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, CuteCrimson.copy(alpha = 0.35f)),
          shadowElevation = 3.dp,
          modifier = Modifier.fillMaxWidth().testTag("settings_summary_card")
        ) {
          Column(
            modifier = Modifier
              .background(
                Brush.linearGradient(
                  colors = listOf(
                    CuteCrimson.copy(alpha = 0.08f),
                    CuteEmerald.copy(alpha = 0.05f)
                  )
                )
              )
              .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CuteCrimson, modifier = Modifier.size(20.dp))
              Text(
                text = "Assistant Core Overview",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
              )
            }
            Text(
              text = "Routing Mode: ${settings.operatingMode.label}",
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold
            )
            Text(
              text = "Active Brain: $activeBrainSummary",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
              text = "Local Models: $installedModelsCount/4 installed (${formatBytesHuman(totalModelStorageBytes)}) · " +
                "Default Assistant: ${if (defaultAssistantStatus.isCuteDefault) "CUTE AI Active" else "Not Set"}",
              style = MaterialTheme.typography.labelSmall,
              color = if (installedModelsCount > 0) CuteEmerald else CuteCrimson
            )
          }
        }
      }

      // All 4 structured Settings Groups covering all 15+ working destinations
      SettingsGroup.entries.forEach { group ->
        val groupSections = SettingsSection.byGroup(group)
        item(key = group.name) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = group.title,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = CuteCrimson,
              modifier = Modifier.padding(horizontal = 4.dp)
            )
            Surface(
              shape = RoundedCornerShape(22.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column {
                groupSections.forEachIndexed { index, section ->
                  val subtitle = buildSectionSubtitle(
                    section = section,
                    settings = settings,
                    activeBrainSummary = activeBrainSummary,
                    installedModelsCount = installedModelsCount,
                    defaultLocalName = defaultLocalName,
                    voiceState = voiceState,
                    activeCompanion = activeCompanion,
                    engineMetrics = engineMetrics,
                    deviceCapabilities = deviceCapabilities,
                    totalModelStorageBytes = totalModelStorageBytes,
                    memoriesCount = memories.size,
                    conversationsCount = conversationsCount,
                    defaultAssistantStatus = defaultAssistantStatus,
                    isFloatingVisible = isFloatingVisible
                  )
                  val highlightAccent = when (section) {
                    SettingsSection.AI_MODEL_STORE -> installedModelsCount > 0
                    SettingsSection.OFFLINE_AI_MODE -> settings.operatingMode == OperatingMode.OFFLINE
                    SettingsSection.ONLINE_AI_MODE -> settings.operatingMode == OperatingMode.ONLINE
                    SettingsSection.AUTOMATIC_AI_SWITCHING -> settings.operatingMode == OperatingMode.AUTOMATIC
                    SettingsSection.DEFAULT_ASSISTANT -> defaultAssistantStatus.isCuteDefault
                    SettingsSection.WAKE_WORD -> settings.wakeWordEnabled
                    else -> false
                  }

                  SettingsHubRow(
                    section = section,
                    subtitle = subtitle,
                    highlighted = highlightAccent,
                    onClick = { onNavigateToSection(section) }
                  )
                  if (index < groupSections.lastIndex) {
                    HorizontalDivider(
                      modifier = Modifier.padding(horizontal = 16.dp),
                      color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SettingsHubRow(
  section: SettingsSection,
  subtitle: String,
  highlighted: Boolean,
  onClick: () -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("settings_item_${section.key}")
      .clickable(onClick = onClick)
      .padding(horizontal = 14.dp, vertical = 13.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    Box(
      modifier = Modifier
        .size(40.dp)
        .clip(CircleShape)
        .background(
          if (highlighted) CuteEmerald.copy(alpha = 0.14f)
          else CuteCrimson.copy(alpha = 0.10f)
        ),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = section.icon,
        contentDescription = null,
        tint = if (highlighted) CuteEmerald else CuteCrimson,
        modifier = Modifier.size(21.dp)
      )
    }

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = section.title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = if (highlighted) CuteEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
      )
    }

    Icon(
      imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
      contentDescription = "Open ${section.title}",
      tint = MaterialTheme.colorScheme.onSurfaceVariant
    )
  }
}

private fun buildSectionSubtitle(
  section: SettingsSection,
  settings: AssistantSettings,
  activeBrainSummary: String,
  installedModelsCount: Int,
  defaultLocalName: String,
  voiceState: VoiceUiState,
  activeCompanion: AnimeCompanion,
  engineMetrics: LocalEngineMetrics,
  deviceCapabilities: DeviceCapabilities,
  totalModelStorageBytes: Long,
  memoriesCount: Int,
  conversationsCount: Int,
  defaultAssistantStatus: DefaultAssistantStatus,
  isFloatingVisible: Boolean
): String = when (section) {
  SettingsSection.AI_MODEL_STORE ->
    "Download Gemma, Qwen, Phi & SmolLM ($installedModelsCount/4 installed)"
  SettingsSection.LOCAL_MODEL_MANAGER ->
    "Loaded: ${engineMetrics.loadedModelName ?: "None"} · Default: $defaultLocalName"
  SettingsSection.ACTIVE_AI_MODEL ->
    activeBrainSummary
  SettingsSection.OFFLINE_AI_MODE ->
    if (settings.operatingMode == OperatingMode.OFFLINE) "Active · 100% on-device local AI"
    else "Run on-device GGUF AI without internet"
  SettingsSection.ONLINE_AI_MODE ->
    if (settings.operatingMode == OperatingMode.ONLINE) "Active · ${settings.defaultProvider.displayName}"
    else "Cloud AI providers: Gemini, OpenAI, Groq, OpenRouter"
  SettingsSection.AUTOMATIC_AI_SWITCHING ->
    if (settings.operatingMode == OperatingMode.AUTOMATIC) {
      "Active · Auto Local Fallback ${if (settings.autoLocalFallback) "ON" else "OFF"}"
    } else "Switch Online ↔ Offline seamlessly"
  SettingsSection.CONVERSATION_MEMORY ->
    "$conversationsCount chats · $memoriesCount saved memories · ${settings.preferredResponseStyle.label}"
  SettingsSection.VOICE_LANGUAGE ->
    "${settings.voiceLanguage.label} · Speed ${"%.1f".format(settings.speechRate)}x · Auto-Speak ${if (settings.autoSpeakResponses) "ON" else "OFF"}"
  SettingsSection.OFFLINE_VOICE ->
    "${if (settings.preferOfflineStt) "Prefer Offline STT" else "Auto STT"} · Hindi TTS: ${if (voiceState.hindiTtsReady) "Ready" else "Setup Needed"}"
  SettingsSection.DEFAULT_ASSISTANT ->
    if (defaultAssistantStatus.isCuteDefault) "CUTE AI is your Default Digital Assistant"
    else "Tap to set CUTE AI as Android Default Assistant"
  SettingsSection.BACKGROUND_ASSISTANT ->
    "Dynamic Island: ${if (isFloatingVisible) "Visible" else if (settings.floatingAssistantEnabled) "Enabled" else "Off"} · Background: ${if (settings.keepRunningInBackground) "ON" else "OFF"}"
  SettingsSection.WAKE_WORD ->
    "${if (settings.wakeWordEnabled) "Active (\"${settings.wakeWordPhrase}\")" else "Off"} · Sensitivity ${(settings.wakeWordSensitivity * 100).toInt()}%"
  SettingsSection.PERFORMANCE_RAM ->
    "${"%.1f".format(deviceCapabilities.availableRamGb)}/${"%.1f".format(deviceCapabilities.totalRamGb)} GB RAM · ${settings.localContextLength} ctx · ${settings.localThreads} threads"
  SettingsSection.STORAGE_MANAGEMENT ->
    "Models: ${formatBytesHuman(totalModelStorageBytes)} · ${"%.1f".format(deviceCapabilities.freeStorageGb)} GB free"
  SettingsSection.PRIVACY_PERMISSIONS ->
    "Mic, Camera, Contacts, Overlay, Gmail OAuth & Vault"
  SettingsSection.APPEARANCE ->
    "${settings.themeMode.label} · ${settings.accentPreset.label} · Edge Glow ${if (settings.edgeLightingEnabled) "ON" else "OFF"}"
  SettingsSection.ANIME_COMPANIONS ->
    "Active: ${activeCompanion.name} (${activeCompanion.category.label})"
}
