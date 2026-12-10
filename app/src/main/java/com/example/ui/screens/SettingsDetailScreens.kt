package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LocalModelCatalog
import com.example.data.local.ConversationEntity
import com.example.data.local.MemoryEntryEntity
import com.example.model.AiProviderConfig
import com.example.model.AiProviderType
import com.example.model.AssistantSettings
import com.example.model.ConnectionStatus
import com.example.model.DeviceCapabilities
import com.example.model.LocalEngineMetrics
import com.example.model.LocalModelItemState
import com.example.model.LocalModelStatus
import com.example.model.NetworkStatus
import com.example.model.OperatingMode
import com.example.model.PreferredResponseStyle
import com.example.ui.theme.CuteCrimson
import com.example.ui.theme.CuteEmerald

@Composable
fun SettingsSubScreenScaffold(
  title: String,
  subtitle: String,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit
) {
  BackHandler(onBack = onBack)

  Column(
    modifier = modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Spacer(Modifier.height(6.dp))
    Row(
      modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      IconButton(
        onClick = onBack,
        modifier = Modifier.size(48.dp).testTag("settings_back_button")
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = "Back to Settings"
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
    Spacer(Modifier.height(8.dp))
    Column(
      modifier = Modifier.weight(1f).fillMaxWidth().widthIn(max = 600.dp),
      content = content
    )
  }
}

@Composable
internal fun SectionCard(
  title: String,
  content: @Composable ColumnScope.() -> Unit
) {
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      content = {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        content()
      }
    )
  }
}

@Composable
internal fun ToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  testTag: String? = null,
  onCheckedChange: (Boolean) -> Unit
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
      Text(title, style = MaterialTheme.typography.labelLarge)
      Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
    )
  }
}

@Composable
fun ActiveAiModelDetailScreen(
  settings: AssistantSettings,
  providers: List<AiProviderConfig>,
  modelStates: List<LocalModelItemState>,
  engineMetrics: LocalEngineMetrics,
  networkStatus: NetworkStatus,
  onSetOperatingMode: (OperatingMode) -> Unit,
  onSetDefaultProvider: (AiProviderType) -> Unit,
  onLoadLocalModel: (String) -> Unit,
  onUnloadLocalModel: () -> Unit,
  onSetDefaultLocalModel: (String) -> Unit,
  onOpenModelStore: () -> Unit,
  onBack: () -> Unit
) {
  val installedLocal = modelStates.filter {
    it.status == LocalModelStatus.DOWNLOADED || it.status == LocalModelStatus.LOADED || it.status == LocalModelStatus.LOADING
  }

  SettingsSubScreenScaffold(
    title = "Active AI Model",
    subtitle = "Switch between Cloud AI models and On-Device GGUF brains",
    onBack = onBack
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      contentPadding = PaddingValues(bottom = 24.dp)
    ) {
      item {
        SectionCard("Current Active Routing") {
          Text(
            text = "Mode: ${settings.operatingMode.label}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = CuteCrimson
          )
          Text(
            text = "Loaded Local Model: ${engineMetrics.loadedModelName ?: "None loaded"}",
            style = MaterialTheme.typography.bodyMedium,
            color = if (engineMetrics.loadedModelId != null) CuteEmerald else MaterialTheme.colorScheme.onSurfaceVariant
          )
          Text(
            text = "Primary Cloud Model: ${settings.defaultProvider.displayName}",
            style = MaterialTheme.typography.bodyMedium
          )
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(OperatingMode.entries) { mode ->
              FilterChip(
                selected = settings.operatingMode == mode,
                onClick = { onSetOperatingMode(mode) },
                label = { Text(mode.shortLabel) }
              )
            }
          }
        }
      }

      item {
        SectionCard("Local On-Device GGUF Models") {
          if (installedLocal.isEmpty()) {
            Text(
              text = "No local GGUF model downloaded yet. Download Gemma, Qwen, Phi, or SmolLM in the CUTE AI Model Store.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(onClick = onOpenModelStore, modifier = Modifier.fillMaxWidth()) {
              Text("Open CUTE AI Model Store")
            }
          } else {
            installedLocal.forEach { item ->
              val isLoaded = item.status == LocalModelStatus.LOADED
              val isDefault = settings.defaultLocalModelId == item.spec.id
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(item.spec.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                  Text(
                    text = "${if (isLoaded) "Active in RAM" else "Ready"} · ${if (isDefault) "Default Local" else item.spec.family}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isLoaded) CuteEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  if (isLoaded) {
                    OutlinedButton(onClick = onUnloadLocalModel) { Text("Unload") }
                  } else {
                    Button(onClick = { onLoadLocalModel(item.spec.id) }) { Text("Load") }
                  }
                  if (!isDefault) {
                    TextButton(onClick = { onSetDefaultLocalModel(item.spec.id) }) { Text("Default") }
                  }
                }
              }
            }
          }
        }
      }

      item {
        SectionCard("Cloud AI Providers (${if (networkStatus.isOnline) "Online" else "Offline"})") {
          providers.forEach { cfg ->
            val isDefault = settings.defaultProvider == cfg.providerType
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(cfg.providerType.displayName, style = MaterialTheme.typography.labelLarge)
                Text(
                  text = "${cfg.selectedModel} · ${if (cfg.hasApiKey) "Key Saved" else "No Key"}",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (cfg.hasApiKey) CuteEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              if (isDefault) {
                TextButton(onClick = {}, enabled = false) { Text("Primary") }
              } else {
                OutlinedButton(onClick = { onSetDefaultProvider(cfg.providerType) }) { Text("Select") }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun OfflineAiModeDetailScreen(
  settings: AssistantSettings,
  modelStates: List<LocalModelItemState>,
  engineMetrics: LocalEngineMetrics,
  onSetOperatingMode: (OperatingMode) -> Unit,
  onLoadLocalModel: (String) -> Unit,
  onOpenModelStore: () -> Unit,
  onBack: () -> Unit
) {
  val installedModels = modelStates.filter {
    it.status == LocalModelStatus.DOWNLOADED || it.status == LocalModelStatus.LOADED || it.status == LocalModelStatus.LOADING
  }
  val isOfflineMode = settings.operatingMode == OperatingMode.OFFLINE

  SettingsSubScreenScaffold(
    title = "Offline AI Mode",
    subtitle = "100% private on-device local inference without internet",
    onBack = onBack
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      contentPadding = PaddingValues(bottom = 24.dp)
    ) {
      item {
        SectionCard("Offline Local Brain Status") {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
              imageVector = if (isOfflineMode) Icons.Rounded.CheckCircle else Icons.Rounded.CloudOff,
              contentDescription = null,
              tint = if (isOfflineMode) CuteEmerald else CuteCrimson
            )
            Text(
              text = if (isOfflineMode) "Offline AI Mode is ACTIVE" else "Offline AI Mode is on Standby",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = if (isOfflineMode) CuteEmerald else MaterialTheme.colorScheme.onSurface
            )
          }
          Text(
            text = "When Offline AI Mode is enabled, CUTE AI never sends prompts to cloud APIs and runs answers locally using your downloaded GGUF models (English, Hindi & Hinglish) plus offline device actions.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Button(
            onClick = {
              onSetOperatingMode(if (isOfflineMode) OperatingMode.AUTOMATIC else OperatingMode.OFFLINE)
            },
            modifier = Modifier.fillMaxWidth().testTag("toggle_offline_mode_btn")
          ) {
            Text(if (isOfflineMode) "Switch Back to Automatic Mode" else "Activate Offline AI Mode Now")
          }
        }
      }

      item {
        SectionCard("Offline Readiness Checklist") {
          val modelReady = installedModels.isNotEmpty()
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
              imageVector = if (modelReady) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
              contentDescription = null,
              tint = if (modelReady) CuteEmerald else CuteCrimson
            )
            Text(
              text = if (modelReady) {
                "${installedModels.size} local GGUF model(s) ready · Active: ${engineMetrics.loadedModelName ?: LocalModelCatalog.findById(settings.defaultLocalModelId)?.name ?: "Auto-load on prompt"}"
              } else {
                "No local GGUF model installed yet. Download one in the Model Store to enable full offline Q&A."
              },
              style = MaterialTheme.typography.bodyMedium
            )
          }
          if (engineMetrics.loadedModelId == null && installedModels.isNotEmpty()) {
            val preferred = installedModels.firstOrNull { it.spec.id == settings.defaultLocalModelId } ?: installedModels.first()
            Button(
              onClick = { onLoadLocalModel(preferred.spec.id) },
              modifier = Modifier.fillMaxWidth()
            ) {
              Icon(Icons.Rounded.Memory, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Pre-load ${preferred.spec.name} into RAM")
            }
          }
          OutlinedButton(onClick = onOpenModelStore, modifier = Modifier.fillMaxWidth()) {
            Text("Open CUTE AI Model Store")
          }
        }
      }
    }
  }
}

@Composable
fun OnlineAiModeDetailScreen(
  settings: AssistantSettings,
  providers: List<AiProviderConfig>,
  testingProvider: AiProviderType?,
  networkStatus: NetworkStatus,
  onSetOperatingMode: (OperatingMode) -> Unit,
  onSaveProvider: (AiProviderType, String?, Boolean, String, String, Int, Float) -> Unit,
  onRemoveProviderKey: (AiProviderType) -> Unit,
  onTestProvider: (AiProviderConfig, String?) -> Unit,
  onSetDefaultProvider: (AiProviderType) -> Unit,
  onBack: () -> Unit
) {
  var editingProvider by remember { mutableStateOf<AiProviderConfig?>(null) }
  val isOnlineMode = settings.operatingMode == OperatingMode.ONLINE

  SettingsSubScreenScaffold(
    title = "Online AI Mode",
    subtitle = "Cloud AI providers, API keys & endpoint configuration",
    onBack = onBack
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      contentPadding = PaddingValues(bottom = 24.dp)
    ) {
      item {
        SectionCard("Online Cloud Routing") {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = if (networkStatus.isOnline) CuteEmerald else CuteCrimson)
            Text(
              text = "Network: ${networkStatus.transportLabel} · Primary: ${settings.defaultProvider.displayName}",
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold
            )
          }
          Button(
            onClick = {
              onSetOperatingMode(if (isOnlineMode) OperatingMode.AUTOMATIC else OperatingMode.ONLINE)
            },
            modifier = Modifier.fillMaxWidth().testTag("toggle_online_mode_btn")
          ) {
            Text(if (isOnlineMode) "Online-Only Mode Active (Switch to Auto)" else "Use Online-Only Cloud Mode")
          }
        }
      }

      item {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
          ) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = CuteCrimson, modifier = Modifier.size(20.dp))
            Text(text = stringResource(R.string.keystore_security_notice), style = MaterialTheme.typography.bodyMedium)
          }
        }
      }

      items(providers, key = { it.providerType.id }) { config ->
        val isDefault = settings.defaultProvider == config.providerType
        val isTesting = testingProvider == config.providerType
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(
            width = if (isDefault) 2.dp else 1.dp,
            color = if (isDefault) CuteCrimson else MaterialTheme.colorScheme.outlineVariant
          )
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(config.providerType.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                  text = "Model: ${config.selectedModel} · Key: ${config.maskedKey.ifBlank { "Not set" }}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              val statusColor = when (config.status) {
                ConnectionStatus.CONNECTED -> CuteEmerald
                ConnectionStatus.ERROR -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onSurfaceVariant
              }
              Text(
                text = if (isTesting) "Testing…" else config.status.label,
                style = MaterialTheme.typography.labelSmall,
                color = statusColor,
                fontWeight = FontWeight.Bold
              )
            }

            if (!config.lastError.isNullOrBlank()) {
              Text(config.lastError, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Button(
                onClick = { editingProvider = config },
                modifier = Modifier.testTag("configure_provider_${config.providerType.id}")
              ) { Text("Configure") }

              OutlinedButton(
                onClick = { onTestProvider(config, null) },
                enabled = config.hasApiKey && !isTesting,
                modifier = Modifier.testTag("test_provider_${config.providerType.id}")
              ) {
                if (isTesting) {
                  CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                } else {
                  Text("Test")
                }
              }

              if (!isDefault) {
                TextButton(onClick = { onSetDefaultProvider(config.providerType) }) { Text("Set Default") }
              } else {
                TextButton(onClick = {}, enabled = false) {
                  Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(2.dp))
                  Text("Default")
                }
              }
            }
          }
        }
      }
    }
  }

  editingProvider?.let { config ->
    ProviderEditorDialog(
      config = config,
      onDismiss = { editingProvider = null },
      onSave = { key, enabled, url, model, tokens, temp ->
        onSaveProvider(config.providerType, key, enabled, url, model, tokens, temp)
        editingProvider = null
      },
      onTest = { key, enabled, url, model, tokens, temp ->
        onTestProvider(
          config.copy(enabled = enabled, baseUrl = url, selectedModel = model, maxTokens = tokens, temperature = temp),
          key
        )
      },
      onRemoveKey = {
        onRemoveProviderKey(config.providerType)
        editingProvider = null
      }
    )
  }
}

@Composable
fun AutoSwitchingDetailScreen(
  settings: AssistantSettings,
  networkStatus: NetworkStatus,
  engineMetrics: LocalEngineMetrics,
  onSetOperatingMode: (OperatingMode) -> Unit,
  onUpdateInferenceConfig: (Int, Int, Boolean) -> Unit,
  onBack: () -> Unit
) {
  val isAuto = settings.operatingMode == OperatingMode.AUTOMATIC
  SettingsSubScreenScaffold(
    title = "Automatic AI Switching",
    subtitle = "Smart Online ↔ Local Offline AI routing",
    onBack = onBack
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      contentPadding = PaddingValues(bottom = 24.dp)
    ) {
      item {
        SectionCard("Automatic Switching Engine") {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = CuteCrimson)
            Text(
              text = if (isAuto) "Automatic Mode is ACTIVE" else "Current Mode: ${settings.operatingMode.label}",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
          }
          Text(
            text = "1. Live connection + configured API key -> uses ${settings.defaultProvider.displayName}.\n" +
              "2. Offline, Airplane mode, or API unavailable -> automatically routes to your on-device GGUF model (${engineMetrics.loadedModelName ?: LocalModelCatalog.findById(settings.defaultLocalModelId)?.name ?: "Local AI"}).\n" +
              "3. Conversation history and memory persist seamlessly across switches.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          if (!isAuto) {
            Button(
              onClick = { onSetOperatingMode(OperatingMode.AUTOMATIC) },
              modifier = Modifier.fillMaxWidth().testTag("enable_auto_mode_btn")
            ) {
              Text("Enable Automatic AI Switching")
            }
          }
        }
      }

      item {
        SectionCard("Fallback Controls") {
          ToggleRow(
            title = "Automatic Local AI Fallback",
            subtitle = "Automatically fall back to local GGUF inference when offline or cloud request fails",
            checked = settings.autoLocalFallback,
            onCheckedChange = {
              onUpdateInferenceConfig(settings.localContextLength, settings.localThreads, it)
            }
          )
          Text(
            text = "Current Network State: ${networkStatus.transportLabel}",
            style = MaterialTheme.typography.labelLarge,
            color = if (networkStatus.isOnline) CuteEmerald else CuteCrimson
          )
        }
      }
    }
  }
}

@Composable
fun ConversationMemoryDetailScreen(
  settings: AssistantSettings,
  memories: List<MemoryEntryEntity>,
  conversations: List<ConversationEntity>,
  onUpdateMemorySettings: (Boolean, PreferredResponseStyle) -> Unit,
  onAddMemory: (String, String) -> Unit,
  onDeleteMemory: (Long) -> Unit,
  onClearMemories: () -> Unit,
  onSelectConversationAndOpenChat: (Long) -> Unit,
  onDeleteConversation: (Long) -> Unit,
  onClearHistory: () -> Unit,
  onBack: () -> Unit
) {
  SettingsSubScreenScaffold(
    title = "Conversation History & Memory",
    subtitle = "On-device context memory, style & saved chats",
    onBack = onBack
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      contentPadding = PaddingValues(bottom = 24.dp)
    ) {
      item {
        ConversationMemorySection(
          settings = settings,
          memories = memories,
          onUpdateMemorySettings = onUpdateMemorySettings,
          onAddMemory = onAddMemory,
          onDeleteMemory = onDeleteMemory,
          onClearMemories = onClearMemories
        )
      }

      item {
        SectionCard("Saved Conversations (${conversations.size})") {
          if (conversations.isEmpty()) {
            Text(
              text = "No saved conversations yet.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          } else {
            conversations.take(20).forEach { conv ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                TextButton(
                  onClick = { onSelectConversationAndOpenChat(conv.id) },
                  modifier = Modifier.weight(1f)
                ) {
                  Text(
                    text = conv.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                  )
                }
                IconButton(onClick = { onDeleteConversation(conv.id) }) {
                  Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete conversation", tint = MaterialTheme.colorScheme.error)
                }
              }
            }
            OutlinedButton(onClick = onClearHistory, modifier = Modifier.fillMaxWidth()) {
              Text("Clear All Conversation & Search History")
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ProviderEditorDialog(
  config: AiProviderConfig,
  onDismiss: () -> Unit,
  onSave: (key: String?, enabled: Boolean, url: String, model: String, tokens: Int, temp: Float) -> Unit,
  onTest: (key: String?, enabled: Boolean, url: String, model: String, tokens: Int, temp: Float) -> Unit,
  onRemoveKey: () -> Unit
) {
  var apiKeyInput by remember { mutableStateOf("") }
  var enabled by remember { mutableStateOf(config.enabled) }
  var baseUrl by remember { mutableStateOf(config.baseUrl) }
  var model by remember { mutableStateOf(config.selectedModel) }
  var maxTokens by remember { mutableIntStateOf(config.maxTokens) }
  var temperature by remember { mutableFloatStateOf(config.temperature) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Configure ${config.providerType.displayName}") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ToggleRow("Enable Provider", "Allow using this provider for replies", enabled) { enabled = it }
        OutlinedTextField(
          value = apiKeyInput,
          onValueChange = { apiKeyInput = it },
          label = { Text(if (config.hasApiKey) "Replace API Key (${config.maskedKey})" else "API Key") },
          visualTransformation = PasswordVisualTransformation(),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("provider_api_key_input")
        )
        OutlinedTextField(
          value = baseUrl,
          onValueChange = { baseUrl = it },
          label = { Text("API Base URL") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = model,
          onValueChange = { model = it },
          label = { Text("Model ID") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(config.providerType.availableModels) { m ->
            FilterChip(selected = model == m, onClick = { model = m }, label = { Text(m) })
          }
        }
        Text("Max Response Tokens: $maxTokens", style = MaterialTheme.typography.labelSmall)
        Slider(
          value = maxTokens.toFloat(),
          onValueChange = { maxTokens = it.toInt() },
          valueRange = 150f..2048f
        )
        Text("Temperature: ${"%.2f".format(temperature)}", style = MaterialTheme.typography.labelSmall)
        Slider(
          value = temperature,
          onValueChange = { temperature = it },
          valueRange = 0f..1.2f
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(apiKeyInput.takeIf { it.isNotBlank() }, enabled, baseUrl, model, maxTokens, temperature) },
        modifier = Modifier.testTag("save_provider_button")
      ) { Text("Save") }
    },
    dismissButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedButton(onClick = {
          onTest(apiKeyInput.takeIf { it.isNotBlank() }, enabled, baseUrl, model, maxTokens, temperature)
        }) { Text("Test") }
        if (config.hasApiKey) {
          TextButton(onClick = onRemoveKey) { Text("Remove Key", color = MaterialTheme.colorScheme.error) }
        }
        TextButton(onClick = onDismiss) { Text("Close") }
      }
    }
  )
}
