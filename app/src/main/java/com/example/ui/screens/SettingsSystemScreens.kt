package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.assistant.DefaultAssistantStatus
import com.example.model.AccentPreset
import com.example.model.AnimeCompanion
import com.example.model.AssistantSettings
import com.example.model.BackgroundStyle
import com.example.model.DeviceCapabilities
import com.example.model.FloatingPosition
import com.example.model.LocalEngineMetrics
import com.example.model.LocalModelItemState
import com.example.model.LocalModelStatus
import com.example.model.ThemeMode
import com.example.model.VoiceLanguageOption
import com.example.ui.theme.CuteCrimson
import com.example.ui.theme.CuteEmerald
import com.example.voice.VoiceUiState

@Composable
fun VoiceLanguageDetailScreen(
  settings: AssistantSettings,
  voiceState: VoiceUiState,
  onUpdateVoice: (VoiceLanguageOption, String, Float, Float, Boolean, Boolean, String, Float) -> Unit,
  onBack: () -> Unit
) {
  SettingsSubScreenScaffold(
    title = "Voice & Language Settings",
    subtitle = "English, Hindi, Hinglish speech output & speed",
    onBack = onBack
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      contentPadding = PaddingValues(bottom = 24.dp)
    ) {
      item {
        SectionCard("Recognition & Response Language") {
          Text("Language Mode (EN / Hindi / Hinglish)", style = MaterialTheme.typography.labelLarge)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(VoiceLanguageOption.entries) { opt ->
              FilterChip(
                selected = settings.voiceLanguage == opt,
                onClick = {
                  onUpdateVoice(
                    opt, settings.selectedVoiceName, settings.speechRate, settings.speechPitch,
                    settings.autoSpeakResponses, settings.wakeWordEnabled, settings.wakeWordPhrase, settings.wakeWordSensitivity
                  )
                },
                label = { Text(opt.label) }
              )
            }
          }

          if (voiceState.voiceMeta.isNotEmpty()) {
            Text("TTS Voice Selection (Offline & Online)", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              item {
                FilterChip(
                  selected = settings.selectedVoiceName.isBlank(),
                  onClick = {
                    onUpdateVoice(
                      settings.voiceLanguage, "", settings.speechRate, settings.speechPitch,
                      settings.autoSpeakResponses, settings.wakeWordEnabled, settings.wakeWordPhrase, settings.wakeWordSensitivity
                    )
                  },
                  label = { Text("System Default") }
                )
              }
              items(voiceState.voiceMeta.take(16)) { vInfo ->
                FilterChip(
                  selected = settings.selectedVoiceName == vInfo.name,
                  onClick = {
                    onUpdateVoice(
                      settings.voiceLanguage, vInfo.name, settings.speechRate, settings.speechPitch,
                      settings.autoSpeakResponses, settings.wakeWordEnabled, settings.wakeWordPhrase, settings.wakeWordSensitivity
                    )
                  },
                  label = { Text(vInfo.label) }
                )
              }
            }
          }

          Text("Speaking Speed: ${"%.2f".format(settings.speechRate)}x", style = MaterialTheme.typography.labelLarge)
          Slider(
            value = settings.speechRate,
            onValueChange = {
              onUpdateVoice(
                settings.voiceLanguage, settings.selectedVoiceName, it, settings.speechPitch,
                settings.autoSpeakResponses, settings.wakeWordEnabled, settings.wakeWordPhrase, settings.wakeWordSensitivity
              )
            },
            valueRange = 0.6f..1.8f
          )

          Text("Voice Pitch: ${"%.2f".format(settings.speechPitch)}x", style = MaterialTheme.typography.labelLarge)
          Slider(
            value = settings.speechPitch,
            onValueChange = {
              onUpdateVoice(
                settings.voiceLanguage, settings.selectedVoiceName, settings.speechRate, it,
                settings.autoSpeakResponses, settings.wakeWordEnabled, settings.wakeWordPhrase, settings.wakeWordSensitivity
              )
            },
            valueRange = 0.6f..1.6f
          )

          ToggleRow(
            title = "Automatic Spoken Responses",
            subtitle = "Speak answers aloud for both voice and typed queries",
            checked = settings.autoSpeakResponses,
            onCheckedChange = {
              onUpdateVoice(
                settings.voiceLanguage, settings.selectedVoiceName, settings.speechRate, settings.speechPitch,
                it, settings.wakeWordEnabled, settings.wakeWordPhrase, settings.wakeWordSensitivity
              )
            }
          )
        }
      }
    }
  }
}

@Composable
fun OfflineVoiceDetailScreen(
  settings: AssistantSettings,
  voiceState: VoiceUiState,
  onTogglePreferOfflineStt: (Boolean) -> Unit,
  onOpenOfflineVoicePacks: () -> Unit,
  onBack: () -> Unit
) {
  SettingsSubScreenScaffold(
    title = "Offline Voice Recognition",
    subtitle = "On-device speech-to-text & Hindi/English TTS packs",
    onBack = onBack
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      contentPadding = PaddingValues(bottom = 24.dp)
    ) {
      item {
        SectionCard("On-Device Speech Recognition (STT)") {
          ToggleRow(
            title = "Always Prefer Offline Voice Recognition",
            subtitle = "Uses Android's on-device speech engine whenever installed (Offline mode already enables this automatically)",
            checked = settings.preferOfflineStt,
            testTag = "prefer_offline_stt_switch",
            onCheckedChange = onTogglePreferOfflineStt
          )
          Text(
            text = "Device On-Device STT Support: ${if (voiceState.onDeviceSttSupported) "Available (Android 13+ On-Device)" else "Uses RecognizerIntent Offline Pack Flag"}",
            style = MaterialTheme.typography.bodyMedium,
            color = if (voiceState.onDeviceSttSupported) CuteEmerald else MaterialTheme.colorScheme.onSurfaceVariant
          )
          Text(
            text = "System Speech Recognizer: ${if (voiceState.sttAvailable) "Available" else "Not available"}",
            style = MaterialTheme.typography.labelSmall,
            color = if (voiceState.sttAvailable) CuteEmerald else MaterialTheme.colorScheme.error
          )
        }
      }

      item {
        SectionCard("Offline Voice Packs (Hindi & English TTS)") {
          Text(
            text = "Hindi TTS Pack Status: ${if (voiceState.hindiTtsReady) "Ready on device" else "Not installed yet"}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (voiceState.hindiTtsReady) CuteEmerald else CuteCrimson
          )
          Text(
            text = "Note: If your phone lacks an offline speech recognition pack for Hindi or English, offline voice transcription may require installing Google Offline Speech Recognition packs in Android TTS/Speech settings.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Button(
            onClick = onOpenOfflineVoicePacks,
            modifier = Modifier.fillMaxWidth().testTag("install_offline_voice_pack_btn")
          ) {
            Text("Install / Manage Android Offline Voice Packs")
          }
        }
      }
    }
  }
}

@Composable
fun DefaultAssistantDetailScreen(
  defaultAssistantStatus: DefaultAssistantStatus,
  onSetDefaultAssistantClick: () -> Unit,
  onOpenSystemAssistantSettings: () -> Unit,
  onBack: () -> Unit
) {
  SettingsSubScreenScaffold(
    title = "Default Digital Assistant",
    subtitle = "Launch CUTE AI from Android Home / Power gesture",
    onBack = onBack
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      contentPadding = PaddingValues(bottom = 24.dp)
    ) {
      item {
        DefaultAssistantSetupCard(
          status = defaultAssistantStatus,
          onSetDefaultAssistantClick = onSetDefaultAssistantClick,
          onOpenSystemAssistantSettings = onOpenSystemAssistantSettings
        )
      }
      item {
        SectionCard("How Android Integration Works") {
          Text(
            text = "• Registers CUTE AI as a VoiceInteractionService & ASSIST target.\n" +
              "• Supports pressing & holding Power or swiping from bottom corners (varies by OEM).\n" +
              "• Supports Voice Assist from lockscreen and routes queries through Online, Automatic, or 100% Offline Local AI.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    }
  }
}

@Composable
fun BackgroundAssistantDetailScreen(
  settings: AssistantSettings,
  isFloatingVisible: Boolean,
  isServiceRunning: Boolean,
  onUpdateFloating: (Boolean, Float, FloatingPosition, Boolean, Boolean) -> Unit,
  onOpenOverlayPermission: () -> Unit,
  onLaunchFloatingNow: () -> Unit,
  onCloseFloating: () -> Unit,
  onOpenBatterySettings: () -> Unit,
  onStopAssistant: () -> Unit,
  onBack: () -> Unit
) {
  val context = LocalContext.current
  val hasOverlay = Settings.canDrawOverlays(context)

  SettingsSubScreenScaffold(
    title = "Background Assistant",
    subtitle = "Dynamic Island floating capsule, foreground service & battery",
    onBack = onBack
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      contentPadding = PaddingValues(bottom = 24.dp)
    ) {
      item {
        SectionCard("Dynamic Island Floating Overlay") {
          Text(
            text = "Overlay Permission: ${if (hasOverlay) "Granted" else "Required"} · Service: ${if (isServiceRunning) "Running" else "Stopped"} · Island: ${if (isFloatingVisible) "Visible" else "Hidden"}",
            style = MaterialTheme.typography.bodyMedium,
            color = if (hasOverlay) CuteEmerald else CuteCrimson
          )
          if (!hasOverlay) {
            Button(onClick = onOpenOverlayPermission, modifier = Modifier.fillMaxWidth()) {
              Text("Grant Display Over Other Apps Permission")
            }
          }
          ToggleRow(
            title = "Enable Floating Dynamic Island",
            subtitle = "Show floating assistant capsule near punch-hole when minimized",
            checked = settings.floatingAssistantEnabled,
            onCheckedChange = {
              onUpdateFloating(it, settings.floatingSizeScale, settings.floatingPosition, settings.keepRunningInBackground, settings.lowPowerWakeMode)
            }
          )
          Text("Floating Size: ${(settings.floatingSizeScale * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
          Slider(
            value = settings.floatingSizeScale,
            onValueChange = {
              onUpdateFloating(settings.floatingAssistantEnabled, it, settings.floatingPosition, settings.keepRunningInBackground, settings.lowPowerWakeMode)
            },
            valueRange = 0.8f..1.3f
          )
          Text("Position", style = MaterialTheme.typography.labelLarge)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(FloatingPosition.entries) { pos ->
              FilterChip(
                selected = settings.floatingPosition == pos,
                onClick = {
                  onUpdateFloating(settings.floatingAssistantEnabled, settings.floatingSizeScale, pos, settings.keepRunningInBackground, settings.lowPowerWakeMode)
                },
                label = { Text(pos.label) }
              )
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onLaunchFloatingNow, modifier = Modifier.weight(1f)) { Text("Launch Floating") }
            OutlinedButton(onClick = onCloseFloating, modifier = Modifier.weight(1f)) { Text("Close Floating") }
          }
        }
      }

      item {
        SectionCard("Background Service & Battery") {
          ToggleRow(
            title = "Keep Running in Background",
            subtitle = "Starts Foreground Service & Dynamic Island when minimizing Home",
            checked = settings.keepRunningInBackground,
            onCheckedChange = {
              onUpdateFloating(settings.floatingAssistantEnabled, settings.floatingSizeScale, settings.floatingPosition, it, settings.lowPowerWakeMode)
            }
          )
          OutlinedButton(onClick = onOpenBatterySettings, modifier = Modifier.fillMaxWidth()) {
            Text("Open Android Battery Optimization Settings")
          }
          Button(
            onClick = onStopAssistant,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth().testTag("settings_stop_assistant")
          ) {
            Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Stop Background Service & Release Mic")
          }
        }
      }
    }
  }
}

@Composable
fun WakeWordDetailScreen(
  settings: AssistantSettings,
  onUpdateVoice: (VoiceLanguageOption, String, Float, Float, Boolean, Boolean, String, Float) -> Unit,
  onUpdateFloating: (Boolean, Float, FloatingPosition, Boolean, Boolean) -> Unit,
  onRequestMicPermission: () -> Unit,
  onBack: () -> Unit
) {
  val context = LocalContext.current
  val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
  var wakeInput by remember(settings.wakeWordPhrase) { mutableStateOf(settings.wakeWordPhrase) }

  SettingsSubScreenScaffold(
    title = "Wake Word Settings",
    subtitle = "Hands-free \"Hey Cute AI\" / \"Hello Cute AI\" activation",
    onBack = onBack
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      contentPadding = PaddingValues(bottom = 24.dp)
    ) {
      item {
        SectionCard("Hands-Free Wake Word") {
          ToggleRow(
            title = "\"Hey Cute AI\" Voice Activation",
            subtitle = if (hasMic) "Listens for wake phrase while enabled" else "Requires Microphone permission",
            checked = settings.wakeWordEnabled,
            onCheckedChange = { enabled ->
              if (enabled && !hasMic) onRequestMicPermission()
              onUpdateVoice(
                settings.voiceLanguage, settings.selectedVoiceName, settings.speechRate, settings.speechPitch,
                settings.autoSpeakResponses, enabled, settings.wakeWordPhrase, settings.wakeWordSensitivity
              )
            }
          )

          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = wakeInput,
              onValueChange = { wakeInput = it },
              label = { Text("Wake Phrase") },
              singleLine = true,
              modifier = Modifier.weight(1f)
            )
            Button(onClick = {
              onUpdateVoice(
                settings.voiceLanguage, settings.selectedVoiceName, settings.speechRate, settings.speechPitch,
                settings.autoSpeakResponses, settings.wakeWordEnabled, wakeInput.ifBlank { "Hey Cute" }, settings.wakeWordSensitivity
              )
            }) { Text("Save") }
          }

          Text("Wake-Word Sensitivity: ${(settings.wakeWordSensitivity * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
          Slider(
            value = settings.wakeWordSensitivity,
            onValueChange = {
              onUpdateVoice(
                settings.voiceLanguage, settings.selectedVoiceName, settings.speechRate, settings.speechPitch,
                settings.autoSpeakResponses, settings.wakeWordEnabled, settings.wakeWordPhrase, it
              )
            },
            valueRange = 0.3f..1.0f
          )

          ToggleRow(
            title = "Low-Power Wake Polling",
            subtitle = "Reduces background wake-loop frequency to save battery",
            checked = settings.lowPowerWakeMode,
            onCheckedChange = {
              onUpdateFloating(settings.floatingAssistantEnabled, settings.floatingSizeScale, settings.floatingPosition, settings.keepRunningInBackground, it)
            }
          )
        }
      }
    }
  }
}

@Composable
fun PerformanceRamDetailScreen(
  settings: AssistantSettings,
  engineMetrics: LocalEngineMetrics,
  deviceCapabilities: DeviceCapabilities,
  onUpdateInferenceConfig: (Int, Int, Boolean) -> Unit,
  onUnloadLocalModel: () -> Unit,
  onBack: () -> Unit
) {
  SettingsSubScreenScaffold(
    title = "AI Performance & RAM Usage",
    subtitle = "Memory telemetry, CPU threads & context window tuning",
    onBack = onBack
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      contentPadding = PaddingValues(bottom = 24.dp)
    ) {
      item {
        SectionCard("Live Device & Engine Telemetry") {
          Text(
            text = "Device RAM: ${"%.1f".format(deviceCapabilities.availableRamGb)} GB available / ${"%.1f".format(deviceCapabilities.totalRamGb)} GB total",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
          )
          Text(
            text = "CPU Cores: ${deviceCapabilities.cpuCores} · ABIs: ${deviceCapabilities.abiSummary}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Text(
            text = "Loaded Model: ${engineMetrics.loadedModelName ?: "None"} · Estimated RAM: ~${engineMetrics.estimatedRamMb} MB · Speed: ${"%.1f".format(engineMetrics.tokensPerSecond)} tok/s",
            style = MaterialTheme.typography.bodyMedium,
            color = if (engineMetrics.loadedModelId != null) CuteEmerald else MaterialTheme.colorScheme.onSurfaceVariant
          )
          Text(
            text = "Backend: ${engineMetrics.backendDetail}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          if (engineMetrics.loadedModelId != null) {
            OutlinedButton(onClick = onUnloadLocalModel, modifier = Modifier.fillMaxWidth()) {
              Text("Unload Loaded Model to Free ~${engineMetrics.estimatedRamMb} MB RAM")
            }
          }
        }
      }

      item {
        SectionCard("Local Inference Tuning") {
          Text("Context Length (${settings.localContextLength} tokens)", style = MaterialTheme.typography.labelLarge)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(listOf(1024, 2048, 3072, 4096)) { ctx ->
              FilterChip(
                selected = settings.localContextLength == ctx,
                onClick = { onUpdateInferenceConfig(ctx, settings.localThreads, settings.autoLocalFallback) },
                label = { Text("$ctx") }
              )
            }
          }
          Text("CPU Threads (${settings.localThreads} / ${deviceCapabilities.cpuCores} cores)", style = MaterialTheme.typography.labelLarge)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(listOf(2, 4, 6, 8).filter { it <= deviceCapabilities.cpuCores.coerceAtLeast(2) }) { thr ->
              FilterChip(
                selected = settings.localThreads == thr,
                onClick = { onUpdateInferenceConfig(settings.localContextLength, thr, settings.autoLocalFallback) },
                label = { Text("$thr Threads") }
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun StorageManagementDetailScreen(
  modelStates: List<LocalModelItemState>,
  deviceCapabilities: DeviceCapabilities,
  totalModelStorageBytes: Long,
  onDeleteLocalModel: (String) -> Unit,
  onClearHistory: () -> Unit,
  onClearAllData: () -> Unit,
  onBack: () -> Unit
) {
  var showConfirmClearAll by remember { mutableStateOf(false) }
  var pendingDeleteModel by remember { mutableStateOf<LocalModelItemState?>(null) }
  val installedModels = modelStates.filter {
    it.status == LocalModelStatus.DOWNLOADED || it.status == LocalModelStatus.LOADED || it.status == LocalModelStatus.PAUSED
  }

  SettingsSubScreenScaffold(
    title = "Storage Management",
    subtitle = "Manage GGUF model files, caches & local data",
    onBack = onBack
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      contentPadding = PaddingValues(bottom = 24.dp)
    ) {
      item {
        SectionCard("Device Storage Overview") {
          Text(
            text = "Device Free Space: ${"%.2f".format(deviceCapabilities.freeStorageGb)} GB",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
          )
          Text(
            text = "CUTE AI Local Models Used: ${formatBytesHuman(totalModelStorageBytes)}",
            style = MaterialTheme.typography.bodyMedium,
            color = CuteCrimson
          )
        }
      }

      item {
        SectionCard("Downloaded & Partial Model Files") {
          if (installedModels.isEmpty()) {
            Text(
              text = "No GGUF model files are stored on disk.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          } else {
            installedModels.forEach { item ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(item.spec.name, style = MaterialTheme.typography.labelLarge)
                  Text(
                    text = "${formatBytesHuman(item.downloadedBytes)} · ${item.status.name}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                IconButton(onClick = { pendingDeleteModel = item }) {
                  Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete model file", tint = MaterialTheme.colorScheme.error)
                }
              }
            }
          }
        }
      }

      item {
        SectionCard("Reset & Cleanup") {
          OutlinedButton(onClick = onClearHistory, modifier = Modifier.fillMaxWidth()) {
            Text("Clear Conversation & Search History")
          }
          Button(
            onClick = { showConfirmClearAll = true },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth()
          ) {
            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Clear All Local Data & Keystore Vault")
          }
        }
      }
    }
  }

  pendingDeleteModel?.let { target ->
    AlertDialog(
      onDismissRequest = { pendingDeleteModel = null },
      title = { Text("Delete ${target.spec.name}?") },
      text = { Text("This deletes the local file and frees ${formatBytesHuman(target.downloadedBytes)}.") },
      confirmButton = {
        Button(
          onClick = {
            onDeleteLocalModel(target.spec.id)
            pendingDeleteModel = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
        ) { Text("Delete") }
      },
      dismissButton = {
        TextButton(onClick = { pendingDeleteModel = null }) { Text("Cancel") }
      }
    )
  }

  if (showConfirmClearAll) {
    AlertDialog(
      onDismissRequest = { showConfirmClearAll = false },
      title = { Text("Clear All Local Data?") },
      text = { Text("This removes local chats, search history, reminders, settings, and Keystore-encrypted API keys/tokens.") },
      confirmButton = {
        Button(
          onClick = {
            onClearAllData()
            showConfirmClearAll = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
        ) { Text("Delete All") }
      },
      dismissButton = {
        TextButton(onClick = { showConfirmClearAll = false }) { Text("Cancel") }
      }
    )
  }
}

@Composable
fun PrivacyPermissionsDetailScreen(
  gmailConnected: Boolean,
  gmailEmail: String,
  onOpenGmailTab: () -> Unit,
  onOpenOverlayPermission: () -> Unit,
  onRequestMicPermission: () -> Unit,
  onRequestCameraPermission: () -> Unit,
  onRequestContactsPermission: () -> Unit,
  onRequestNotificationPermission: () -> Unit,
  onBack: () -> Unit
) {
  val context = LocalContext.current
  val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
  val camGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
  val contactsGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
  val overlayGranted = Settings.canDrawOverlays(context)
  val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
  } else true

  SettingsSubScreenScaffold(
    title = "Privacy & Permissions",
    subtitle = "Hardware permissions, Gmail OAuth & local security",
    onBack = onBack
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      contentPadding = PaddingValues(bottom = 24.dp)
    ) {
      item {
        SectionCard("Android System Permissions") {
          PermissionStatusRow("Microphone (Voice & Wake Word)", micGranted, onRequestMicPermission)
          PermissionStatusRow("Camera (Photo & Flashlight intents)", camGranted, onRequestCameraPermission)
          PermissionStatusRow("Contacts (Confirmed calling)", contactsGranted, onRequestContactsPermission)
          PermissionStatusRow("Display Over Other Apps (Dynamic Island)", overlayGranted, onOpenOverlayPermission)
          PermissionStatusRow("Notifications (Background Service)", notifGranted, onRequestNotificationPermission)
        }
      }

      item {
        SectionCard("Connected Accounts & Security") {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Gmail OAuth 2.0", style = MaterialTheme.typography.labelLarge)
              Text(
                text = if (gmailConnected) gmailEmail.ifBlank { "Connected" } else "Not connected",
                style = MaterialTheme.typography.labelSmall,
                color = if (gmailConnected) CuteEmerald else MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            OutlinedButton(onClick = onOpenGmailTab) { Text("Manage") }
          }
          Text(
            text = "All API keys and tokens are encrypted locally via Android Keystore (AES-256-GCM). Offline Local AI runs completely inside your device without external servers.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    }
  }
}

@Composable
fun AppearanceDetailScreen(
  settings: AssistantSettings,
  onUpdateAppearance: (ThemeMode, AccentPreset, BackgroundStyle, Boolean, Float, Float, Boolean) -> Unit,
  onBack: () -> Unit
) {
  SettingsSubScreenScaffold(
    title = "Appearance & Edge Lighting",
    subtitle = "Theme, accent palette & glowing perimeter",
    onBack = onBack
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      contentPadding = PaddingValues(bottom = 24.dp)
    ) {
      item {
        SectionCard("Theme, Accent & Animations") {
          Text("Theme Mode", style = MaterialTheme.typography.labelLarge)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeMode.entries.forEach { mode ->
              FilterChip(
                selected = settings.themeMode == mode,
                onClick = {
                  onUpdateAppearance(
                    mode, settings.accentPreset, settings.backgroundStyle,
                    settings.edgeLightingEnabled, settings.edgeLightingBrightness, settings.edgeLightingSpeed, settings.animationsEnabled
                  )
                },
                label = { Text(mode.label) }
              )
            }
          }

          Text("Accent Color", style = MaterialTheme.typography.labelLarge)
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AccentPreset.entries.forEach { preset ->
              val selected = settings.accentPreset == preset
              Box(
                modifier = Modifier
                  .size(40.dp)
                  .clip(CircleShape)
                  .background(Color(preset.primaryHex))
                  .clickable {
                    onUpdateAppearance(
                      settings.themeMode, preset, settings.backgroundStyle,
                      settings.edgeLightingEnabled, settings.edgeLightingBrightness, settings.edgeLightingSpeed, settings.animationsEnabled
                    )
                  },
                contentAlignment = Alignment.Center
              ) {
                if (selected) Icon(Icons.Rounded.Check, contentDescription = preset.label, tint = Color.White, modifier = Modifier.size(18.dp))
              }
            }
          }

          Text("Background Style", style = MaterialTheme.typography.labelLarge)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(BackgroundStyle.entries) { bg ->
              FilterChip(
                selected = settings.backgroundStyle == bg,
                onClick = {
                  onUpdateAppearance(
                    settings.themeMode, settings.accentPreset, bg,
                    settings.edgeLightingEnabled, settings.edgeLightingBrightness, settings.edgeLightingSpeed, settings.animationsEnabled
                  )
                },
                label = { Text(bg.label) }
              )
            }
          }

          ToggleRow(
            title = "Dynamic Edge Lighting",
            subtitle = "Glowing pink, green, red & white perimeter around the screen",
            checked = settings.edgeLightingEnabled,
            onCheckedChange = {
              onUpdateAppearance(
                settings.themeMode, settings.accentPreset, settings.backgroundStyle,
                it, settings.edgeLightingBrightness, settings.edgeLightingSpeed, settings.animationsEnabled
              )
            }
          )

          Text("Edge Brightness: ${(settings.edgeLightingBrightness * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
          Slider(
            value = settings.edgeLightingBrightness,
            onValueChange = {
              onUpdateAppearance(
                settings.themeMode, settings.accentPreset, settings.backgroundStyle,
                settings.edgeLightingEnabled, it, settings.edgeLightingSpeed, settings.animationsEnabled
              )
            },
            valueRange = 0.2f..1.0f
          )

          Text("Edge Animation Speed: ${"%.1f".format(settings.edgeLightingSpeed)}x", style = MaterialTheme.typography.labelLarge)
          Slider(
            value = settings.edgeLightingSpeed,
            onValueChange = {
              onUpdateAppearance(
                settings.themeMode, settings.accentPreset, settings.backgroundStyle,
                settings.edgeLightingEnabled, settings.edgeLightingBrightness, it, settings.animationsEnabled
              )
            },
            valueRange = 0.4f..2.0f
          )

          ToggleRow(
            title = "Core & Companion Animations",
            subtitle = "Smooth glowing pulses and animated anime character expressions",
            checked = settings.animationsEnabled,
            onCheckedChange = {
              onUpdateAppearance(
                settings.themeMode, settings.accentPreset, settings.backgroundStyle,
                settings.edgeLightingEnabled, settings.edgeLightingBrightness, settings.edgeLightingSpeed, it
              )
            }
          )
        }
      }
    }
  }
}

@Composable
fun AnimeCompanionDetailScreen(
  activeCompanion: AnimeCompanion,
  onOpenAnimeLibrary: () -> Unit,
  onBack: () -> Unit
) {
  SettingsSubScreenScaffold(
    title = "Anime Companions",
    subtitle = "Customize your animated assistant companion",
    onBack = onBack
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      contentPadding = PaddingValues(bottom = 24.dp)
    ) {
      item {
        SectionCard("Active Companion") {
          Text(activeCompanion.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text("Category: ${activeCompanion.category.label}", style = MaterialTheme.typography.bodyMedium)
          Text(activeCompanion.personality, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Button(onClick = onOpenAnimeLibrary, modifier = Modifier.fillMaxWidth()) {
            Text("Browse All 32 Animated Anime Companions")
          }
        }
      }
    }
  }
}

@Composable
private fun PermissionStatusRow(label: String, granted: Boolean, onRequest: () -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(label, style = MaterialTheme.typography.labelLarge)
      Text(
        text = if (granted) "Granted" else "Not granted",
        style = MaterialTheme.typography.labelSmall,
        color = if (granted) CuteEmerald else CuteCrimson
      )
    }
    if (!granted) {
      OutlinedButton(onClick = onRequest) { Text("Grant") }
    }
  }
}
