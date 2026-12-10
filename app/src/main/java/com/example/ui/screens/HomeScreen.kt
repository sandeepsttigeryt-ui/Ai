package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AiCoreState
import com.example.model.AnimeCompanion
import com.example.model.AssistantSettings
import com.example.model.LocalEngineMetrics
import com.example.model.NetworkStatus
import com.example.model.OperatingMode
import com.example.ui.components.AnimatedAiCore
import com.example.ui.theme.CuteCrimson
import com.example.ui.theme.CuteEmerald
import com.example.ui.theme.CuteRosePink
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.viewmodel.AppTab
import com.example.viewmodel.ExploreSection
import com.example.voice.VoiceUiState
import kotlin.math.sin

@Composable
fun HomeScreen(
  settings: AssistantSettings,
  coreState: AiCoreState,
  voiceAmplitude: Float,
  captionText: String,
  networkStatus: NetworkStatus,
  voiceState: VoiceUiState,
  activeCompanion: AnimeCompanion,
  engineMetrics: LocalEngineMetrics,
  isSendingMessage: Boolean,
  isFloatingVisible: Boolean,
  isServiceRunning: Boolean,
  onSendMessage: (String) -> Unit,
  onStartListening: () -> Unit,
  onStopListening: () -> Unit,
  onPauseSpeaking: () -> Unit,
  onResumeSpeaking: () -> Unit,
  onRepeatAnswer: () -> Unit,
  onStopSpeaking: () -> Unit,
  onStopGenerating: () -> Unit,
  onToggleCoreCompanion: () -> Unit,
  onNavigate: (AppTab, ExploreSection?) -> Unit,
  onOpenCamera: () -> Unit,
  onQuickAlarm: () -> Unit,
  onStartFloating: () -> Unit,
  onCloseFloating: () -> Unit,
  onStopAssistant: () -> Unit,
  modifier: Modifier = Modifier
) {
  var messageInput by remember { mutableStateOf("") }
  var showStatusDialog by remember { mutableStateOf(false) }

  val isDark = MaterialTheme.colorScheme.background.red < 0.2f
  val scrollState = rememberScrollState()

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = if (isDark) {
            listOf(Color(0xFF1A0912), MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background)
          } else {
            listOf(Color(0xFFFFF1F6), Color(0xFFFFFFFF), Color(0xFFFFFAFC))
          }
        )
      )
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(scrollState)
        .padding(horizontal = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Spacer(Modifier.height(10.dp))

      // Top Header Bar (matching reference: Brand wordmark left, Bell + Settings right)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 600.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          Text(
            text = buildAnnotatedString {
              withStyle(SpanStyle(color = MaterialTheme.colorScheme.onBackground)) { append("CUT") }
              withStyle(SpanStyle(color = CuteCrimson)) { append("E") }
            },
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            letterSpacing = 1.5.sp
          )
          Text(
            text = "— AI ASSISTANT —",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 1.2.sp,
            fontSize = 9.sp
          )
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          // Live Online / Offline Status Pill
          Surface(
            shape = CircleShape,
            color = if (networkStatus.isOnline) CuteEmerald.copy(alpha = 0.12f) else CuteCrimson.copy(alpha = 0.14f),
            border = BorderStroke(
              1.dp,
              if (networkStatus.isOnline) CuteEmerald.copy(alpha = 0.35f) else CuteCrimson.copy(alpha = 0.4f)
            ),
            onClick = { showStatusDialog = true },
            modifier = Modifier.testTag("network_status_pill")
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(7.dp)
                  .clip(CircleShape)
                  .background(if (networkStatus.isOnline) CuteEmerald else CuteCrimson)
              )
              Text(
                text = if (networkStatus.isOnline) "Online" else "Offline",
                style = MaterialTheme.typography.labelSmall,
                color = if (networkStatus.isOnline) CuteEmerald else CuteCrimson,
                fontWeight = FontWeight.SemiBold
              )
            }
          }

          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
            shadowElevation = 3.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
              .size(44.dp)
              .testTag("home_status_button"),
            onClick = { showStatusDialog = true }
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Rounded.NotificationsNone,
                contentDescription = stringResource(R.string.cd_status_panel),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(21.dp)
              )
            }
          }

          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
            shadowElevation = 3.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
              .size(44.dp)
              .testTag("home_settings_button"),
            onClick = { onNavigate(AppTab.SETTINGS, null) }
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = stringResource(R.string.cd_settings),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(21.dp)
              )
            }
          }
        }
      }

      Spacer(Modifier.height(6.dp))

      // State + Operating Mode Chip above Core
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
        onClick = { onNavigate(AppTab.EXPLORE, ExploreSection.MODELS) }
      ) {
        val brainTag = when {
          settings.operatingMode == OperatingMode.OFFLINE -> engineMetrics.loadedModelName ?: "Local AI"
          !networkStatus.isOnline && engineMetrics.loadedModelName != null -> engineMetrics.loadedModelName!!
          else -> settings.operatingMode.label
        }
        Text(
          text = if (settings.coreShowCompanion) {
            "${activeCompanion.name} · $brainTag · ${coreState.label}"
          } else {
            "CUTE AI · $brainTag · ${coreState.label}"
          },
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
        )
      }

      // Central Animated AI Core / Companion
      AnimatedAiCore(
        coreState = coreState,
        voiceAmplitude = voiceAmplitude,
        animationsEnabled = settings.animationsEnabled,
        showCompanionInside = settings.coreShowCompanion,
        companion = activeCompanion,
        companionScale = settings.companionScale,
        onCoreClick = {
          if (voiceState.isListening) onStopListening() else onStartListening()
        },
        onToggleModeClick = onToggleCoreCompanion
      )

      // Greeting & Live Caption
      Text(
        text = stringResource(R.string.greeting_hello),
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = if (voiceState.isListening && voiceState.partialTranscript.isNotBlank()) {
          "\"${voiceState.partialTranscript}\""
        } else if (coreState != AiCoreState.IDLE || captionText != activeCompanion.greeting) {
          captionText
        } else {
          stringResource(R.string.greeting_prompt)
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
          .widthIn(max = 320.dp)
          .padding(horizontal = 8.dp)
      )

      // Voice Error Feedback if speech recognizer / TTS unavailable
      val speechErr = voiceState.lastError ?: voiceState.ttsError
      if (!speechErr.isNullOrBlank()) {
        Spacer(Modifier.height(6.dp))
        Text(
          text = speechErr,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.error,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(horizontal = 12.dp)
        )
      }

      Spacer(Modifier.height(14.dp))

      // Dotted Crimson Soundwave Divider (matching reference!)
      DottedWaveDivider(
        amplitude = if (voiceState.isListening || voiceState.isSpeaking) voiceAmplitude else 0.15f,
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 360.dp)
          .height(16.dp)
      )

      // Active Voice Playback & Generation Controls (Pause / Resume / Repeat / Stop)
      if (isSendingMessage || voiceState.isSpeaking || voiceState.isPaused || voiceState.lastSpokenText.isNotBlank()) {
        Spacer(Modifier.height(8.dp))
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          if (isSendingMessage) {
            FilledTonalButton(
              onClick = onStopGenerating,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              modifier = Modifier.testTag("home_stop_generating")
            ) {
              Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp), tint = CuteCrimson)
              Spacer(Modifier.width(4.dp))
              Text("Stop Generating", style = MaterialTheme.typography.labelSmall)
            }
          }
          if (voiceState.isSpeaking) {
            FilledTonalButton(
              onClick = onPauseSpeaking,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              modifier = Modifier.testTag("home_pause_speech")
            ) {
              Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Pause", style = MaterialTheme.typography.labelSmall)
            }
          } else if (voiceState.isPaused) {
            FilledTonalButton(
              onClick = onResumeSpeaking,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              modifier = Modifier.testTag("home_resume_speech")
            ) {
              Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Resume", style = MaterialTheme.typography.labelSmall)
            }
          }
          if (voiceState.lastSpokenText.isNotBlank()) {
            OutlinedButton(
              onClick = onRepeatAnswer,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              modifier = Modifier.testTag("home_repeat_speech")
            ) {
              Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Repeat", style = MaterialTheme.typography.labelSmall)
            }
          }
          if (voiceState.isSpeaking || voiceState.isPaused) {
            IconButton(
              onClick = onStopSpeaking,
              modifier = Modifier
                .size(40.dp)
                .testTag("home_stop_speech")
            ) {
              Icon(Icons.Rounded.Stop, contentDescription = "Stop speaking", tint = CuteCrimson)
            }
          }
        }
      }

      Spacer(Modifier.height(14.dp))

      // Glassmorphic Rounded Composer Bar ("Type a message..." + Crimson Send Button)
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 560.dp),
        shape = RoundedCornerShape(30.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Row(
          modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          IconButton(
            onClick = {
              if (voiceState.isListening) onStopListening() else onStartListening()
            },
            modifier = Modifier
              .size(40.dp)
              .testTag("home_mic_inline")
          ) {
            Icon(
              imageVector = Icons.Rounded.GraphicEq,
              contentDescription = "Voice input",
              tint = if (voiceState.isListening) CuteEmerald else CuteCrimson
            )
          }

          Box(modifier = Modifier.weight(1f).padding(horizontal = 6.dp)) {
            if (messageInput.isEmpty()) {
              Text(
                text = stringResource(R.string.hint_type_message),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
              )
            }
            BasicTextField(
              value = messageInput,
              onValueChange = { messageInput = it },
              singleLine = true,
              textStyle = TextStyle(
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 15.sp
              ),
              cursorBrush = SolidColor(CuteCrimson),
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
              keyboardActions = KeyboardActions(onSend = {
                if (messageInput.isNotBlank()) {
                  onSendMessage(messageInput)
                  messageInput = ""
                }
              }),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("home_message_input")
            )
          }

          Surface(
            shape = CircleShape,
            color = CuteCrimson,
            modifier = Modifier
              .size(44.dp)
              .testTag("home_send_button"),
            onClick = {
              if (messageInput.isNotBlank()) {
                onSendMessage(messageInput)
                messageInput = ""
              }
            }
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.Send,
                contentDescription = stringResource(R.string.cd_send_message),
                tint = Color.White,
                modifier = Modifier.size(20.dp)
              )
            }
          }
        }
      }

      Spacer(Modifier.height(18.dp))

      // "More" Quick Actions Section (matching reference!)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 560.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "More",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onBackground
        )
        Text(
          text = if (settings.wakeWordEnabled) "\"${settings.wakeWordPhrase}\" ON" else "Say \"Hey Cute AI\"",
          style = MaterialTheme.typography.labelSmall,
          color = if (settings.wakeWordEnabled) CuteEmerald else MaterialTheme.colorScheme.onSurfaceVariant
        )
      }

      Spacer(Modifier.height(10.dp))

      LazyRow(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 560.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        item {
          QuickActionGlassCard(
            icon = Icons.Rounded.AutoAwesome,
            title = "Model Store",
            subtitle = engineMetrics.loadedModelName?.take(14) ?: "4 Offline AI",
            accent = CuteEmerald,
            testTag = "quick_model_store",
            onClick = { onNavigate(AppTab.EXPLORE, ExploreSection.MODELS) }
          )
        }
        item {
          QuickActionGlassCard(
            icon = Icons.Rounded.GraphicEq,
            title = if (voiceState.isListening) "Listening" else "Voice Ask",
            subtitle = "EN · HI · Hinglish",
            accent = CuteCrimson,
            testTag = "quick_voice",
            onClick = { if (voiceState.isListening) onStopListening() else onStartListening() }
          )
        }
        item {
          QuickActionGlassCard(
            icon = Icons.Rounded.CameraAlt,
            title = "Camera",
            subtitle = "Quick snap",
            accent = CuteRosePink,
            testTag = "quick_camera",
            onClick = onOpenCamera
          )
        }
        item {
          QuickActionGlassCard(
            icon = Icons.Rounded.Search,
            title = "Web Search",
            subtitle = "Live info",
            accent = CuteEmerald,
            testTag = "quick_web_search",
            onClick = { onNavigate(AppTab.EXPLORE, ExploreSection.WEB) }
          )
        }
        item {
          QuickActionGlassCard(
            icon = Icons.Rounded.SmartDisplay,
            title = "Video Search",
            subtitle = "Watch & play",
            accent = CuteCrimson,
            testTag = "quick_video_search",
            onClick = { onNavigate(AppTab.EXPLORE, ExploreSection.VIDEO) }
          )
        }
        item {
          QuickActionGlassCard(
            icon = Icons.Rounded.FaceRetouchingNatural,
            title = "32 Anime",
            subtitle = activeCompanion.name,
            accent = CuteRosePink,
            testTag = "quick_anime",
            onClick = { onNavigate(AppTab.EXPLORE, ExploreSection.ANIME) }
          )
        }
        item {
          QuickActionGlassCard(
            icon = Icons.Rounded.Email,
            title = "Gmail",
            subtitle = "OAuth Inbox",
            accent = CuteCrimson,
            testTag = "quick_gmail",
            onClick = { onNavigate(AppTab.EXPLORE, ExploreSection.GMAIL) }
          )
        }
        item {
          QuickActionGlassCard(
            icon = Icons.Rounded.Alarm,
            title = "Set Alarm",
            subtitle = "7:00 AM",
            accent = CuteEmerald,
            testTag = "quick_alarm",
            onClick = onQuickAlarm
          )
        }
        item {
          QuickActionGlassCard(
            icon = Icons.Rounded.Layers,
            title = "Dynamic Island",
            subtitle = if (isFloatingVisible) "Active" else "Launch",
            accent = CuteRosePink,
            testTag = "quick_floating",
            onClick = onStartFloating
          )
        }
      }

      Spacer(Modifier.height(24.dp))
    }
  }

  if (showStatusDialog) {
    AlertDialog(
      onDismissRequest = { showStatusDialog = false },
      title = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CuteCrimson)
          Text("CUTE AI Control Center")
        }
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Network: ${networkStatus.transportLabel}", style = MaterialTheme.typography.bodyMedium)
          Text("Operating Mode: ${settings.operatingMode.label}", style = MaterialTheme.typography.bodyMedium)
          Text("Local Engine: ${engineMetrics.loadedModelName ?: "None loaded"}", style = MaterialTheme.typography.bodyMedium)
          Text("Cloud AI: ${settings.defaultProvider.displayName}", style = MaterialTheme.typography.bodyMedium)
          Text("Companion: ${activeCompanion.name} (${activeCompanion.category.label})", style = MaterialTheme.typography.bodyMedium)
          Text("Floating Dynamic Island: ${if (isFloatingVisible) "Visible" else "Inactive"}", style = MaterialTheme.typography.bodyMedium)
          Text("Foreground Service: ${if (isServiceRunning) "Running" else "Stopped"}", style = MaterialTheme.typography.bodyMedium)

          Spacer(Modifier.height(4.dp))
          Button(
            onClick = {
              onStartFloating()
              showStatusDialog = false
            },
            modifier = Modifier.fillMaxWidth().testTag("dialog_start_floating")
          ) {
            Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Launch Floating Dynamic Island")
          }
          OutlinedButton(
            onClick = {
              onCloseFloating()
              showStatusDialog = false
            },
            modifier = Modifier.fillMaxWidth().testTag("dialog_close_floating")
          ) {
            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Close Floating Assistant")
          }
          Button(
            onClick = {
              onStopAssistant()
              showStatusDialog = false
            },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth().testTag("dialog_stop_assistant")
          ) {
            Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Stop Assistant")
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showStatusDialog = false }) { Text("Done") }
      }
    )
  }
}

@Composable
private fun DottedWaveDivider(amplitude: Float, modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val count = 28
    val spacing = size.width / count
    val cy = size.height / 2f
    for (i in 0 until count) {
      val x = spacing * (i + 0.5f)
      val wave = sin(i * 0.65f) * amplitude * 5.dp.toPx()
      drawCircle(
        color = CuteCrimson.copy(alpha = 0.55f + (i % 2) * 0.25f),
        radius = 1.9.dp.toPx(),
        center = Offset(x, cy + wave)
      )
    }
  }
}

@Composable
private fun QuickActionGlassCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  accent: Color,
  testTag: String,
  onClick: () -> Unit
) {
  Surface(
    modifier = Modifier
      .width(126.dp)
      .testTag(testTag)
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
    shadowElevation = 3.dp,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Surface(
        shape = CircleShape,
        color = accent.copy(alpha = 0.13f),
        modifier = Modifier.size(38.dp)
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
      }
      Column {
        Text(
          text = title,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurface,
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
  }
}
