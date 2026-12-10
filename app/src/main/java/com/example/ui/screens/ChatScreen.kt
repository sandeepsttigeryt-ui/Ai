package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ConversationEntity
import com.example.model.AiProviderType
import com.example.model.AnimeCompanion
import com.example.model.CompanionExpression
import com.example.model.LocalEngineMetrics
import com.example.model.NetworkStatus
import com.example.model.OperatingMode
import com.example.ui.components.AnimeCompanionCanvas
import com.example.ui.theme.CuteCrimson
import com.example.ui.theme.CuteEmerald
import com.example.voice.VoiceUiState
import org.json.JSONArray

@Composable
fun ChatScreen(
  conversations: List<ConversationEntity>,
  activeConversationId: Long?,
  messages: List<ChatMessageEntity>,
  isSending: Boolean,
  streamingResponse: String,
  operatingMode: OperatingMode,
  engineMetrics: LocalEngineMetrics,
  voiceState: VoiceUiState,
  networkStatus: NetworkStatus,
  activeProvider: AiProviderType,
  activeCompanion: AnimeCompanion,
  onNewConversation: () -> Unit,
  onSelectConversation: (Long) -> Unit,
  onDeleteConversation: (Long) -> Unit,
  onSendMessage: (String) -> Unit,
  onStopGenerating: () -> Unit,
  onStartListening: () -> Unit,
  onStopListening: () -> Unit,
  onSpeakText: (String) -> Unit,
  onPauseSpeaking: () -> Unit,
  onResumeSpeaking: () -> Unit,
  onRepeatAnswer: () -> Unit,
  onStopSpeaking: () -> Unit,
  onCopyText: (String) -> Unit,
  onShareText: (String) -> Unit,
  onOpenLink: (String) -> Unit,
  onOpenModelStore: () -> Unit = {},
  modifier: Modifier = Modifier
) {
  var input by remember { mutableStateOf("") }
  val listState = rememberLazyListState()

  LaunchedEffect(messages.size) {
    if (messages.isNotEmpty()) {
      listState.animateScrollToItem(messages.size - 1)
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Spacer(Modifier.height(8.dp))

    // Header + New Chat button
    Row(
      modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column {
        Text(
          text = "CUTE Conversations",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold
        )
        val brainDesc = when (operatingMode) {
          OperatingMode.OFFLINE -> engineMetrics.loadedModelName ?: "Local GGUF"
          OperatingMode.ONLINE -> activeProvider.displayName
          OperatingMode.AUTOMATIC -> if (networkStatus.isOnline) activeProvider.displayName else (engineMetrics.loadedModelName ?: "Auto Local")
        }
        Text(
          text = "${operatingMode.label} · $brainDesc · ${networkStatus.transportLabel}",
          style = MaterialTheme.typography.labelSmall,
          color = if (networkStatus.isOnline) MaterialTheme.colorScheme.onSurfaceVariant else CuteCrimson,
          modifier = Modifier.testTag("chat_brain_status")
        )
      }
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        onClick = onNewConversation,
        modifier = Modifier.testTag("chat_new_conversation")
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Text("New", style = MaterialTheme.typography.labelLarge)
        }
      }
    }

    // Saved Conversation Chips
    if (conversations.isNotEmpty()) {
      Spacer(Modifier.height(8.dp))
      LazyRow(
        modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        items(conversations, key = { it.id }) { conv ->
          val selected = conv.id == activeConversationId
          FilterChip(
            selected = selected,
            onClick = { onSelectConversation(conv.id) },
            label = {
              Text(
                text = conv.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 140.dp)
              )
            },
            trailingIcon = {
              IconButton(
                onClick = { onDeleteConversation(conv.id) },
                modifier = Modifier.size(20.dp)
              ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete conversation", modifier = Modifier.size(15.dp))
              }
            }
          )
        }
      }
    }

    // Voice Playback Status Bar
    if (voiceState.isSpeaking || voiceState.isPaused || voiceState.isListening) {
      Spacer(Modifier.height(6.dp))
      Surface(
        modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            text = when {
              voiceState.isListening -> "Listening… ${voiceState.partialTranscript}"
              voiceState.isSpeaking -> "Speaking answer aloud…"
              else -> "Speech paused"
            },
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Row {
            if (voiceState.isSpeaking) {
              IconButton(onClick = onPauseSpeaking) {
                Icon(Icons.Rounded.Pause, contentDescription = "Pause speaking")
              }
            } else if (voiceState.isPaused) {
              IconButton(onClick = onResumeSpeaking) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Resume speaking")
              }
            }
            if (voiceState.lastSpokenText.isNotBlank()) {
              IconButton(onClick = onRepeatAnswer) {
                Icon(Icons.Rounded.Replay, contentDescription = "Repeat answer")
              }
            }
            if (voiceState.isSpeaking || voiceState.isPaused) {
              IconButton(onClick = onStopSpeaking) {
                Icon(Icons.Rounded.Stop, contentDescription = "Stop speaking", tint = CuteCrimson)
              }
            }
          }
        }
      }
    }

    Spacer(Modifier.height(8.dp))

    // Message List or Empty State
    Box(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .widthIn(max = 600.dp)
    ) {
      if (messages.isEmpty()) {
        Column(
          modifier = Modifier.fillMaxSize().padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center
        ) {
          AnimeCompanionCanvas(
            companion = activeCompanion,
            expression = CompanionExpression.HAPPY,
            modifier = Modifier.size(130.dp)
          )
          Spacer(Modifier.height(12.dp))
          Text(
            text = "Ask ${activeCompanion.name} anything",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text = "Both voice questions and typed messages are answered and spoken aloud automatically.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      } else {
        LazyColumn(
          state = listState,
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          items(messages, key = { it.id }) { msg ->
            ChatBubbleCard(
              message = msg,
              onSpeak = { onSpeakText(msg.content) },
              onCopy = { onCopyText(msg.content) },
              onShare = { onShareText(msg.content) },
              onOpenLink = onOpenLink,
              onOpenModelStore = onOpenModelStore
            )
          }
          if (isSending) {
            item {
              Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().padding(4.dp)
              ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                      CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                      Text(
                        text = if (streamingResponse.isNotBlank()) "Generating locally…" else "${activeCompanion.name} is thinking…",
                        style = MaterialTheme.typography.labelLarge,
                        color = CuteCrimson
                      )
                    }
                    IconButton(onClick = onStopGenerating, modifier = Modifier.size(32.dp).testTag("chat_stop_generating")) {
                      Icon(Icons.Rounded.Stop, contentDescription = "Stop generating", tint = CuteCrimson)
                    }
                  }
                  if (streamingResponse.isNotBlank()) {
                    Text(streamingResponse, style = MaterialTheme.typography.bodyLarge)
                  }
                }
              }
            }
          }
        }
      }
    }

    // Bottom Chat Composer
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 600.dp)
        .padding(vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Surface(
        shape = CircleShape,
        color = if (voiceState.isListening) CuteEmerald else MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.size(48.dp).testTag("chat_mic_button"),
        onClick = { if (voiceState.isListening) onStopListening() else onStartListening() }
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = if (voiceState.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
            contentDescription = "Voice message input",
            tint = if (voiceState.isListening) Color.White else MaterialTheme.colorScheme.onPrimaryContainer
          )
        }
      }

      OutlinedTextField(
        value = input,
        onValueChange = { input = it },
        placeholder = { Text("Ask CUTE AI…") },
        singleLine = true,
        shape = RoundedCornerShape(24.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
        keyboardActions = KeyboardActions(onSend = {
          if (input.isNotBlank()) {
            onSendMessage(input)
            input = ""
          }
        }),
        modifier = Modifier.weight(1f).testTag("chat_message_input")
      )

      Surface(
        shape = CircleShape,
        color = CuteCrimson,
        modifier = Modifier.size(48.dp).testTag("chat_send_button"),
        onClick = {
          if (input.isNotBlank()) {
            onSendMessage(input)
            input = ""
          }
        }
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send message", tint = Color.White)
        }
      }
    }
  }
}

@Composable
private fun ChatBubbleCard(
  message: ChatMessageEntity,
  onSpeak: () -> Unit,
  onCopy: () -> Unit,
  onShare: () -> Unit,
  onOpenLink: (String) -> Unit,
  onOpenModelStore: () -> Unit
) {
  val isUser = message.role == "user"
  val sourceLinks = remember(message.sourceLinksJson) { parseSourceLinks(message.sourceLinksJson) }

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
  ) {
    Surface(
      modifier = Modifier.widthIn(max = 330.dp),
      shape = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomStart = if (isUser) 20.dp else 6.dp,
        bottomEnd = if (isUser) 6.dp else 20.dp
      ),
      color = if (isUser) CuteCrimson else MaterialTheme.colorScheme.surface,
      border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      shadowElevation = if (isUser) 2.dp else 3.dp
    ) {
      Column(modifier = Modifier.padding(14.dp)) {
        if (!isUser && message.providerName.isNotBlank()) {
          Text(
            text = message.providerName,
            style = MaterialTheme.typography.labelSmall,
            color = CuteCrimson,
            fontWeight = FontWeight.SemiBold
          )
          Spacer(Modifier.height(4.dp))
        }
        Text(
          text = message.content,
          style = MaterialTheme.typography.bodyLarge,
          color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface
        )

        if (!isUser && message.providerName == "Local Model Needed") {
          Spacer(Modifier.height(8.dp))
          AssistChip(
            onClick = onOpenModelStore,
            label = { Text("Open AI Model Store") }
          )
        }

        if (sourceLinks.isNotEmpty()) {
          Spacer(Modifier.height(8.dp))
          sourceLinks.forEach { (title, url) ->
            AssistChip(
              onClick = { onOpenLink(url) },
              label = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
              leadingIcon = { Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp)) }
            )
          }
        }

        if (!isUser) {
          Spacer(Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(onClick = onSpeak, modifier = Modifier.size(34.dp)) {
              Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Speak answer", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onCopy, modifier = Modifier.size(34.dp)) {
              Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy response", modifier = Modifier.size(17.dp))
            }
            IconButton(onClick = onShare, modifier = Modifier.size(34.dp)) {
              Icon(Icons.Rounded.Share, contentDescription = "Share response", modifier = Modifier.size(17.dp))
            }
          }
        }
      }
    }
  }
}

private fun parseSourceLinks(raw: String): List<Pair<String, String>> {
  if (raw.isBlank()) return emptyList()
  return runCatching {
    val arr = JSONArray(raw)
    List(arr.length()) { idx ->
      val o = arr.getJSONObject(idx)
      o.optString("title") to o.optString("url")
    }.filter { it.first.isNotBlank() && it.second.isNotBlank() }
  }.getOrDefault(emptyList())
}
