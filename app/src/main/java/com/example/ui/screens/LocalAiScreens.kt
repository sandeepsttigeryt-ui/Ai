package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assistant
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.assistant.DefaultAssistantStatus
import com.example.data.local.MemoryEntryEntity
import com.example.model.AssistantSettings
import com.example.model.DeviceCapabilities
import com.example.model.LocalEngineMetrics
import com.example.model.LocalModelItemState
import com.example.model.LocalModelStatus
import com.example.model.NetworkStatus
import com.example.model.OperatingMode
import com.example.model.PreferredResponseStyle
import com.example.ui.theme.CuteCrimson
import com.example.ui.theme.CuteEmerald

fun formatBytesHuman(bytes: Long): String {
  if (bytes <= 0L) return "0 MB"
  val mb = bytes / (1024f * 1024f)
  return if (mb >= 1024f) {
    "%.2f GB".format(mb / 1024f)
  } else {
    "%.0f MB".format(mb)
  }
}

@Composable
fun CuteModelStoreTab(
  settings: AssistantSettings,
  networkStatus: NetworkStatus,
  modelStates: List<LocalModelItemState>,
  engineMetrics: LocalEngineMetrics,
  deviceCapabilities: DeviceCapabilities,
  totalStorageBytes: Long,
  onSetOperatingMode: (OperatingMode) -> Unit,
  onDownloadModel: (String) -> Unit,
  onPauseDownload: (String) -> Unit,
  onCancelDownload: (String) -> Unit,
  onLoadModel: (String) -> Unit,
  onUnloadModel: () -> Unit,
  onDeleteModel: (String) -> Unit,
  onSetDefaultModel: (String) -> Unit
) {
  var pendingDeleteId by remember { mutableStateOf<String?>(null) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    contentPadding = PaddingValues(bottom = 24.dp)
  ) {
    // Store Header & Operating Mode Selector
    item {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text(
                text = "CUTE AI MODEL STORE",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = CuteCrimson
              )
              Text(
                text = "Download real on-device GGUF models for 100% offline AI",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }

          // Operating Mode Chips
          Text("Assistant Routing Mode", style = MaterialTheme.typography.labelLarge)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(OperatingMode.entries) { mode ->
              FilterChip(
                selected = settings.operatingMode == mode,
                onClick = { onSetOperatingMode(mode) },
                label = { Text(mode.label) },
                modifier = Modifier.testTag("mode_chip_${mode.name.lowercase()}")
              )
            }
          }

          // Device & Engine Telemetry Strip
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "Device: ${"%.1f".format(deviceCapabilities.totalRamGb)} GB RAM (${"%.1f".format(deviceCapabilities.availableRamGb)} GB free) · " +
                  "${"%.1f".format(deviceCapabilities.freeStorageGb)} GB storage free · ${deviceCapabilities.cpuCores} CPU cores",
                style = MaterialTheme.typography.labelSmall
              )
              Text(
                text = "Engine: ${engineMetrics.loadedModelName ?: "No local model loaded"} · " +
                  "Storage Used: ${formatBytesHuman(totalStorageBytes)}" +
                  if (engineMetrics.loadedModelId != null) {
                    " · ~${engineMetrics.estimatedRamMb} MB RAM · ${"%.1f".format(engineMetrics.tokensPerSecond)} tok/s"
                  } else "",
                style = MaterialTheme.typography.labelSmall,
                color = if (engineMetrics.loadedModelId != null) CuteEmerald else MaterialTheme.colorScheme.onSurfaceVariant
              )
              if (!deviceCapabilities.is64BitSupported) {
                Text(
                  text = "Warning: 32-bit ABI detected (${deviceCapabilities.abiSummary}). Native GGUF inference requires 64-bit arm64-v8a or x86_64.",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.error
                )
              }
            }
          }

          if (engineMetrics.loadedModelId != null) {
            OutlinedButton(
              onClick = onUnloadModel,
              modifier = Modifier.fillMaxWidth().testTag("unload_active_model_btn")
            ) {
              Text("Unload ${engineMetrics.loadedModelName} (Free RAM)")
            }
          }
        }
      }
    }

    // 4 Individual Downloadable Model Cards
    items(modelStates, key = { it.spec.id }) { item ->
      val isDefault = settings.defaultLocalModelId == item.spec.id
      val isLoaded = item.status == LocalModelStatus.LOADED
      val isDownloaded = item.status == LocalModelStatus.DOWNLOADED || isLoaded || item.status == LocalModelStatus.LOADING

      Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
          width = if (isLoaded) 2.dp else 1.dp,
          color = when {
            isLoaded -> CuteEmerald
            isDefault -> CuteCrimson
            else -> MaterialTheme.colorScheme.outlineVariant
          }
        ),
        modifier = Modifier.fillMaxWidth().testTag("model_card_${item.spec.id}")
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Text(item.spec.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (isDefault) {
                  Surface(shape = RoundedCornerShape(8.dp), color = CuteCrimson.copy(alpha = 0.14f)) {
                    Text(
                      text = "Default",
                      style = MaterialTheme.typography.labelSmall,
                      color = CuteCrimson,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                  }
                }
              }
              Text(
                text = "${item.spec.family} · ${item.spec.quantization} · ${formatBytesHuman(item.spec.expectedSizeBytes)} · ${item.spec.licenseName}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }

            Text(
              text = when (item.status) {
                LocalModelStatus.LOADED -> "Loaded"
                LocalModelStatus.LOADING -> "Loading…"
                LocalModelStatus.DOWNLOADED -> "Installed"
                LocalModelStatus.DOWNLOADING -> "${(item.progressFraction * 100).toInt()}%"
                LocalModelStatus.PAUSED -> "Paused"
                LocalModelStatus.VERIFYING -> "Verifying"
                LocalModelStatus.ERROR -> "Error"
                LocalModelStatus.NOT_DOWNLOADED -> "Available"
              },
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = when (item.status) {
                LocalModelStatus.LOADED -> CuteEmerald
                LocalModelStatus.DOWNLOADED -> CuteCrimson
                LocalModelStatus.ERROR -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onSurfaceVariant
              }
            )
          }

          Text(item.spec.description, style = MaterialTheme.typography.bodyMedium)

          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(item.spec.strengths) { tag ->
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
              ) {
                Text(
                  text = tag,
                  style = MaterialTheme.typography.labelSmall,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
              }
            }
          }

          Text(
            text = item.compatibilityReason,
            style = MaterialTheme.typography.labelSmall,
            color = if (item.isCompatibleWithDevice) CuteEmerald else MaterialTheme.colorScheme.error
          )

          if (item.status == LocalModelStatus.DOWNLOADING || item.status == LocalModelStatus.PAUSED) {
            LinearProgressIndicator(
              progress = { item.progressFraction.coerceIn(0f, 1f) },
              modifier = Modifier.fillMaxWidth()
            )
            Text(
              text = "${formatBytesHuman(item.downloadedBytes)} / ${formatBytesHuman(item.totalBytes)} (${(item.progressFraction * 100).toInt()}%)",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }

          if (!item.errorMessage.isNullOrBlank()) {
            Text(
              text = item.errorMessage,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.error
            )
          }

          // Action Row
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            when (item.status) {
              LocalModelStatus.NOT_DOWNLOADED, LocalModelStatus.ERROR -> {
                Button(
                  onClick = { onDownloadModel(item.spec.id) },
                  enabled = networkStatus.isOnline && deviceCapabilities.is64BitSupported,
                  modifier = Modifier.weight(1f).testTag("download_${item.spec.id}")
                ) {
                  Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(if (networkStatus.isOnline) "Download (${formatBytesHuman(item.spec.expectedSizeBytes)})" else "Offline — Need Internet")
                }
              }

              LocalModelStatus.DOWNLOADING -> {
                OutlinedButton(
                  onClick = { onPauseDownload(item.spec.id) },
                  modifier = Modifier.weight(1f)
                ) {
                  Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Pause")
                }
                OutlinedButton(onClick = { onCancelDownload(item.spec.id) }) {
                  Icon(Icons.Rounded.Cancel, contentDescription = "Cancel download", modifier = Modifier.size(18.dp))
                }
              }

              LocalModelStatus.PAUSED -> {
                Button(
                  onClick = { onDownloadModel(item.spec.id) },
                  enabled = networkStatus.isOnline,
                  modifier = Modifier.weight(1f)
                ) {
                  Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Resume")
                }
                OutlinedButton(onClick = { onCancelDownload(item.spec.id) }) {
                  Icon(Icons.Rounded.Cancel, contentDescription = "Cancel download", modifier = Modifier.size(18.dp))
                }
              }

              LocalModelStatus.VERIFYING, LocalModelStatus.LOADING -> {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(6.dp))
                Text(
                  text = if (item.status == LocalModelStatus.VERIFYING) "Verifying GGUF file…" else "Loading into memory…",
                  style = MaterialTheme.typography.labelLarge
                )
              }

              LocalModelStatus.DOWNLOADED -> {
                Button(
                  onClick = { onLoadModel(item.spec.id) },
                  enabled = item.isCompatibleWithDevice,
                  modifier = Modifier.weight(1f).testTag("load_${item.spec.id}")
                ) {
                  Icon(Icons.Rounded.Memory, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Load Model")
                }
                if (!isDefault) {
                  OutlinedButton(onClick = { onSetDefaultModel(item.spec.id) }) {
                    Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Default")
                  }
                }
                IconButton(onClick = { pendingDeleteId = item.spec.id }) {
                  Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete model", tint = MaterialTheme.colorScheme.error)
                }
              }

              LocalModelStatus.LOADED -> {
                OutlinedButton(
                  onClick = onUnloadModel,
                  modifier = Modifier.weight(1f)
                ) {
                  Text("Unload")
                }
                if (!isDefault) {
                  OutlinedButton(onClick = { onSetDefaultModel(item.spec.id) }) {
                    Text("Set Default")
                  }
                }
                IconButton(onClick = { pendingDeleteId = item.spec.id }) {
                  Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete model", tint = MaterialTheme.colorScheme.error)
                }
              }
            }
          }
          if (isDownloaded && item.localFilePath != null) {
            Text(
              text = "Stored locally (${formatBytesHuman(item.downloadedBytes)}) · Persistent across restarts",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }
    }
  }

  pendingDeleteId?.let { delId ->
    val target = modelStates.firstOrNull { it.spec.id == delId }
    AlertDialog(
      onDismissRequest = { pendingDeleteId = null },
      title = { Text("Delete ${target?.spec?.name ?: "Model"}?") },
      text = { Text("This deletes the downloaded GGUF file from device storage to free ${formatBytesHuman(target?.downloadedBytes ?: 0L)}.") },
      confirmButton = {
        Button(
          onClick = {
            onDeleteModel(delId)
            pendingDeleteId = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
        ) { Text("Delete") }
      },
      dismissButton = {
        TextButton(onClick = { pendingDeleteId = null }) { Text("Cancel") }
      }
    )
  }
}

@Composable
fun LocalModelManagerSection(
  settings: AssistantSettings,
  modelStates: List<LocalModelItemState>,
  engineMetrics: LocalEngineMetrics,
  deviceCapabilities: DeviceCapabilities,
  totalStorageBytes: Long,
  onSetOperatingMode: (OperatingMode) -> Unit,
  onUpdateInferenceConfig: (Int, Int, Boolean) -> Unit,
  onLoadModel: (String) -> Unit,
  onUnloadModel: () -> Unit,
  onDeleteModel: (String) -> Unit,
  onSetDefaultModel: (String) -> Unit,
  onOpenModelStore: () -> Unit
) {
  val installedModels = modelStates.filter {
    it.status == LocalModelStatus.DOWNLOADED || it.status == LocalModelStatus.LOADED || it.status == LocalModelStatus.LOADING
  }
  val defaultSpec = modelStates.firstOrNull { it.spec.id == settings.defaultLocalModelId }?.spec

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Rounded.Memory, contentDescription = null, tint = CuteCrimson)
        Text("Local AI Model Manager", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      }

      Text(
        text = "Active Local Model: ${engineMetrics.loadedModelName ?: "None loaded"}",
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
        color = if (engineMetrics.loadedModelId != null) CuteEmerald else MaterialTheme.colorScheme.onSurface
      )
      Text(
        text = "Default Local Model: ${defaultSpec?.name ?: settings.defaultLocalModelId}",
        style = MaterialTheme.typography.labelLarge
      )
      Text(
        text = "Installed Models: ${installedModels.size} / ${modelStates.size} · Storage Used: ${formatBytesHuman(totalStorageBytes)}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      Text(
        text = "RAM Used by Engine: ~${engineMetrics.estimatedRamMb} MB · Speed: ${"%.1f".format(engineMetrics.tokensPerSecond)} tok/s · Context: ${settings.localContextLength} tokens",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      Text("Operating Mode", style = MaterialTheme.typography.labelLarge)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(OperatingMode.entries) { mode ->
          FilterChip(
            selected = settings.operatingMode == mode,
            onClick = { onSetOperatingMode(mode) },
            label = { Text(mode.label) }
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
          Text("Automatic Local AI Fallback", style = MaterialTheme.typography.labelLarge)
          Text(
            text = "Automatically use loaded/downloaded local GGUF AI when internet or cloud API is unavailable",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Switch(
          checked = settings.autoLocalFallback,
          onCheckedChange = { onUpdateInferenceConfig(settings.localContextLength, settings.localThreads, it) }
        )
      }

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

      if (installedModels.isNotEmpty()) {
        Text("Switch / Manage Installed Models", style = MaterialTheme.typography.labelLarge)
        installedModels.forEach { m ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(m.spec.name, style = MaterialTheme.typography.labelLarge)
              Text(
                text = "${formatBytesHuman(m.downloadedBytes)} · ${if (m.status == LocalModelStatus.LOADED) "Active in RAM" else "Ready on disk"}",
                style = MaterialTheme.typography.labelSmall,
                color = if (m.status == LocalModelStatus.LOADED) CuteEmerald else MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              if (m.status == LocalModelStatus.LOADED) {
                OutlinedButton(onClick = onUnloadModel) { Text("Unload") }
              } else {
                Button(onClick = { onLoadModel(m.spec.id) }) { Text("Load") }
              }
              if (settings.defaultLocalModelId != m.spec.id) {
                TextButton(onClick = { onSetDefaultModel(m.spec.id) }) { Text("Default") }
              }
              IconButton(onClick = { onDeleteModel(m.spec.id) }) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete model", tint = MaterialTheme.colorScheme.error)
              }
            }
          }
        }
      }

      Button(
        onClick = onOpenModelStore,
        modifier = Modifier.fillMaxWidth().testTag("open_model_store_btn")
      ) {
        Icon(Icons.Rounded.Storage, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Open CUTE AI Model Store (4 Models)")
      }
    }
  }
}

@Composable
fun ConversationMemorySection(
  settings: AssistantSettings,
  memories: List<MemoryEntryEntity>,
  onUpdateMemorySettings: (Boolean, PreferredResponseStyle) -> Unit,
  onAddMemory: (String, String) -> Unit,
  onDeleteMemory: (Long) -> Unit,
  onClearMemories: () -> Unit
) {
  var memoryInput by remember { mutableStateOf("") }

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Rounded.Psychology, contentDescription = null, tint = CuteCrimson)
        Text("Conversation Memory & Style", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
          Text("Enable Local Memory", style = MaterialTheme.typography.labelLarge)
          Text(
            text = "Remember your preferences & context across online and offline chats",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Switch(
          checked = settings.memoryEnabled,
          onCheckedChange = { onUpdateMemorySettings(it, settings.preferredResponseStyle) }
        )
      }

      Text(
        text = "Transparency: Local memory stores searchable facts & preferences in Room on your device to personalize prompts. It does not retrain or modify AI model weights.",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      Text("Preferred Response Style", style = MaterialTheme.typography.labelLarge)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(PreferredResponseStyle.entries) { style ->
          FilterChip(
            selected = settings.preferredResponseStyle == style,
            onClick = { onUpdateMemorySettings(settings.memoryEnabled, style) },
            label = { Text(style.label) }
          )
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
          value = memoryInput,
          onValueChange = { memoryInput = it },
          placeholder = { Text("Add preference (e.g. Reply in Hinglish)") },
          singleLine = true,
          modifier = Modifier.weight(1f)
        )
        Button(onClick = {
          if (memoryInput.isNotBlank()) {
            onAddMemory("preference", memoryInput)
            memoryInput = ""
          }
        }) { Text("Save") }
      }

      if (memories.isNotEmpty()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text("Remembered Context (${memories.size})", style = MaterialTheme.typography.labelLarge)
          TextButton(onClick = onClearMemories) { Text("Clear All") }
        }
        memories.take(15).forEach { mem ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("[${mem.category}] ${mem.content}", style = MaterialTheme.typography.bodyMedium)
            }
            IconButton(onClick = { onDeleteMemory(mem.id) }) {
              Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete memory item", tint = MaterialTheme.colorScheme.error)
            }
          }
        }
      }
    }
  }
}

@Composable
fun DefaultAssistantSetupCard(
  status: DefaultAssistantStatus,
  onSetDefaultAssistantClick: () -> Unit,
  onOpenSystemAssistantSettings: () -> Unit
) {
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, if (status.isCuteDefault) CuteEmerald else MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
          imageVector = if (status.isCuteDefault) Icons.Rounded.CheckCircle else Icons.Rounded.Assistant,
          contentDescription = null,
          tint = if (status.isCuteDefault) CuteEmerald else CuteCrimson
        )
        Text("Android Default Digital Assistant", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      }

      Text(
        text = status.statusMessage,
        style = MaterialTheme.typography.bodyMedium,
        color = if (status.isCuteDefault) CuteEmerald else MaterialTheme.colorScheme.onSurfaceVariant
      )

      Button(
        onClick = onSetDefaultAssistantClick,
        modifier = Modifier.fillMaxWidth().testTag("set_default_assistant_btn")
      ) {
        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(if (status.isCuteDefault) "CUTE AI is Default Assistant" else "Set Cute AI as Default Assistant")
      }

      OutlinedButton(
        onClick = onOpenSystemAssistantSettings,
        modifier = Modifier.fillMaxWidth()
      ) {
        Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Open System Digital Assistant Picker")
      }
    }
  }
}
