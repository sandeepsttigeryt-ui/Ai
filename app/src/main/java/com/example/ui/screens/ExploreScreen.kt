package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeOff
import coil.compose.AsyncImage
import com.example.data.local.LocalReminderEntity
import com.example.data.local.SearchHistoryEntity
import com.example.model.AnimeCompanion
import com.example.model.AssistantSettings
import com.example.model.DeviceCapabilities
import com.example.model.LocalEngineMetrics
import com.example.model.LocalModelItemState
import com.example.model.NetworkStatus
import com.example.model.OperatingMode
import com.example.network.GmailMessageItem
import com.example.network.VideoSearchResult
import com.example.network.WebSearchResult
import com.example.phone.ContactEntry
import com.example.phone.MediaAction
import com.example.phone.VolumeAction
import com.example.ui.theme.CuteCrimson
import com.example.ui.theme.CuteEmerald
import com.example.viewmodel.ExploreSection

@Composable
fun ExploreScreen(
  activeSection: ExploreSection,
  onSelectSection: (ExploreSection) -> Unit,
  settings: AssistantSettings,
  networkStatus: NetworkStatus,
  activeCompanion: AnimeCompanion,
  modelStates: List<LocalModelItemState>,
  engineMetrics: LocalEngineMetrics,
  deviceCapabilities: DeviceCapabilities,
  totalModelStorageBytes: Long,
  webResults: List<WebSearchResult>,
  webSummary: String,
  isSearchingWeb: Boolean,
  videoResults: List<VideoSearchResult>,
  isSearchingVideos: Boolean,
  searchHistory: List<SearchHistoryEntity>,
  gmailConnected: Boolean,
  gmailEmail: String,
  gmailMessages: List<GmailMessageItem>,
  gmailLoading: Boolean,
  gmailError: String?,
  gmailSummary: String?,
  contacts: List<ContactEntry>,
  reminders: List<LocalReminderEntity>,
  onSetOperatingMode: (OperatingMode) -> Unit,
  onDownloadModel: (String) -> Unit,
  onPauseModelDownload: (String) -> Unit,
  onCancelModelDownload: (String) -> Unit,
  onLoadModel: (String) -> Unit,
  onUnloadModel: () -> Unit,
  onDeleteModel: (String) -> Unit,
  onSetDefaultModel: (String) -> Unit,
  onRunWebSearch: (String) -> Unit,
  onRunVideoSearch: (String) -> Unit,
  onPlayVideo: (VideoSearchResult) -> Unit,
  onOpenExternalUrl: (String) -> Unit,
  onClearSearchHistory: () -> Unit,
  onSelectCompanion: (String) -> Unit,
  onUpdateCompanionCustomization: (Float, String, String) -> Unit,
  onConnectGmail: (String) -> Unit,
  onRefreshGmail: (String) -> Unit,
  onSummarizeEmail: (GmailMessageItem) -> Unit,
  onCreateDraft: (String, String, String) -> Unit,
  onSendEmail: (String, String, String, String?) -> Unit,
  onArchiveEmail: (String) -> Unit,
  onDisconnectGmail: () -> Unit,
  onLaunchApp: (String) -> Unit,
  onOpenSystemSettings: (String) -> Unit,
  onSetAlarm: (Int, Int, String) -> Unit,
  onOpenCamera: () -> Unit,
  onOpenGallery: () -> Unit,
  onToggleFlashlight: (Boolean) -> Unit,
  onAdjustVolume: (VolumeAction) -> Unit,
  onControlMedia: (MediaAction) -> Unit,
  onLoadContacts: (String) -> Unit,
  onDialContact: (String) -> Unit,
  onAddReminder: (String, String) -> Unit,
  onToggleReminder: (Long, Boolean) -> Unit,
  onDeleteReminder: (Long) -> Unit,
  onStartVoiceInput: () -> Unit,
  modifier: Modifier = Modifier
) {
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
      Text("Explore CUTE AI", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
      Text(
        text = networkStatus.transportLabel,
        style = MaterialTheme.typography.labelSmall,
        color = if (networkStatus.isOnline) CuteEmerald else CuteCrimson
      )
    }

    Spacer(Modifier.height(8.dp))

    LazyRow(
      modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      items(ExploreSection.entries) { sec ->
        FilterChip(
          selected = activeSection == sec,
          onClick = { onSelectSection(sec) },
          label = { Text(sec.label) },
          modifier = Modifier.testTag("explore_tab_${sec.name.lowercase()}")
        )
      }
    }

    Spacer(Modifier.height(10.dp))

    Box(modifier = Modifier.weight(1f).fillMaxWidth().widthIn(max = 600.dp)) {
      when (activeSection) {
        ExploreSection.MODELS -> CuteModelStoreTab(
          settings = settings,
          networkStatus = networkStatus,
          modelStates = modelStates,
          engineMetrics = engineMetrics,
          deviceCapabilities = deviceCapabilities,
          totalStorageBytes = totalModelStorageBytes,
          onSetOperatingMode = onSetOperatingMode,
          onDownloadModel = onDownloadModel,
          onPauseDownload = onPauseModelDownload,
          onCancelDownload = onCancelModelDownload,
          onLoadModel = onLoadModel,
          onUnloadModel = onUnloadModel,
          onDeleteModel = onDeleteModel,
          onSetDefaultModel = onSetDefaultModel
        )
        ExploreSection.WEB -> WebSearchTab(
          networkStatus = networkStatus,
          results = webResults,
          summary = webSummary,
          isSearching = isSearchingWeb,
          history = searchHistory.filter { it.resultType == "web" },
          onSearch = onRunWebSearch,
          onOpenUrl = onOpenExternalUrl,
          onClearHistory = onClearSearchHistory,
          onVoiceSearch = onStartVoiceInput
        )
        ExploreSection.VIDEO -> VideoSearchTab(
          networkStatus = networkStatus,
          videos = videoResults,
          isSearching = isSearchingVideos,
          onSearch = onRunVideoSearch,
          onPlayVideo = onPlayVideo,
          onOpenExternal = onOpenExternalUrl,
          onVoiceSearch = onStartVoiceInput
        )
        ExploreSection.ANIME -> AnimeCompanionLibraryTab(
          settings = settings,
          activeCompanion = activeCompanion,
          onSelectCompanion = onSelectCompanion,
          onUpdateCustomization = onUpdateCompanionCustomization
        )
        ExploreSection.GMAIL -> GmailIntegrationTab(
          settings = settings,
          networkStatus = networkStatus,
          isConnected = gmailConnected,
          connectedEmail = gmailEmail,
          messages = gmailMessages,
          isLoading = gmailLoading,
          error = gmailError,
          aiSummary = gmailSummary,
          onConnect = onConnectGmail,
          onRefresh = onRefreshGmail,
          onSummarize = onSummarizeEmail,
          onCreateDraft = onCreateDraft,
          onSendEmail = onSendEmail,
          onArchive = onArchiveEmail,
          onDisconnect = onDisconnectGmail
        )
        ExploreSection.PHONE -> PhoneAndOfflineTab(
          contacts = contacts,
          reminders = reminders,
          onLaunchApp = onLaunchApp,
          onOpenSystemSettings = onOpenSystemSettings,
          onSetAlarm = onSetAlarm,
          onOpenCamera = onOpenCamera,
          onOpenGallery = onOpenGallery,
          onToggleFlashlight = onToggleFlashlight,
          onAdjustVolume = onAdjustVolume,
          onControlMedia = onControlMedia,
          onLoadContacts = onLoadContacts,
          onDialContact = onDialContact,
          onAddReminder = onAddReminder,
          onToggleReminder = onToggleReminder,
          onDeleteReminder = onDeleteReminder
        )
      }
    }
  }
}

@Composable
private fun WebSearchTab(
  networkStatus: NetworkStatus,
  results: List<WebSearchResult>,
  summary: String,
  isSearching: Boolean,
  history: List<SearchHistoryEntity>,
  onSearch: (String) -> Unit,
  onOpenUrl: (String) -> Unit,
  onClearHistory: () -> Unit,
  onVoiceSearch: () -> Unit
) {
  var query by remember { mutableStateOf("") }

  Column(modifier = Modifier.fillMaxSize()) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        placeholder = { Text("Search news, Android, tutorials…") },
        singleLine = true,
        trailingIcon = {
          IconButton(onClick = onVoiceSearch) { Icon(Icons.Rounded.Mic, contentDescription = "Voice search") }
        },
        modifier = Modifier.weight(1f).testTag("web_search_input")
      )
      Button(
        onClick = { onSearch(query) },
        enabled = networkStatus.isOnline && query.isNotBlank(),
        modifier = Modifier.testTag("web_search_button")
      ) {
        Icon(Icons.Rounded.Search, contentDescription = "Search")
      }
    }

    Spacer(Modifier.height(8.dp))

    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      val suggestions = listOf("Today's technology news", "Android Jetpack Compose", "Kotlin Coroutines tutorial", "AI breakthroughs")
      items(suggestions) { s ->
        FilterChip(selected = false, onClick = { query = s; onSearch(s) }, label = { Text(s) })
      }
    }

    if (isSearching) {
      Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
      }
    }

    LazyColumn(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      contentPadding = PaddingValues(vertical = 10.dp)
    ) {
      if (summary.isNotBlank()) {
        item {
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CuteCrimson, modifier = Modifier.size(16.dp))
                Text("Search Summary", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
              }
              Spacer(Modifier.height(4.dp))
              Text(summary, style = MaterialTheme.typography.bodyMedium)
            }
          }
        }
      }

      items(results) { item ->
        Surface(
          modifier = Modifier.fillMaxWidth().clickable { onOpenUrl(item.url) },
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(item.source, style = MaterialTheme.typography.labelSmall, color = CuteCrimson, fontWeight = FontWeight.SemiBold)
              Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Open website", modifier = Modifier.size(16.dp))
            }
            Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(item.snippet, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
            Spacer(Modifier.height(4.dp))
            Text(item.url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
      }

      if (history.isNotEmpty()) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text("Search History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            TextButton(onClick = onClearHistory) { Text("Clear") }
          }
        }
        items(history.take(8), key = { it.id }) { h ->
          Surface(
            modifier = Modifier.fillMaxWidth().clickable { query = h.query; onSearch(h.query) },
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
          ) {
            Column(modifier = Modifier.padding(10.dp)) {
              Text(h.query, style = MaterialTheme.typography.labelLarge)
              Text(h.summary, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun VideoSearchTab(
  networkStatus: NetworkStatus,
  videos: List<VideoSearchResult>,
  isSearching: Boolean,
  onSearch: (String) -> Unit,
  onPlayVideo: (VideoSearchResult) -> Unit,
  onOpenExternal: (String) -> Unit,
  onVoiceSearch: () -> Unit
) {
  var query by remember { mutableStateOf("") }

  Column(modifier = Modifier.fillMaxSize()) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        placeholder = { Text("Search Android tutorials, space, music…") },
        singleLine = true,
        trailingIcon = {
          IconButton(onClick = onVoiceSearch) { Icon(Icons.Rounded.Mic, contentDescription = "Voice search") }
        },
        modifier = Modifier.weight(1f).testTag("video_search_input")
      )
      Button(
        onClick = { onSearch(query) },
        enabled = networkStatus.isOnline && query.isNotBlank(),
        modifier = Modifier.testTag("video_search_button")
      ) {
        Icon(Icons.Rounded.Search, contentDescription = "Search videos")
      }
    }

    Spacer(Modifier.height(8.dp))

    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      val chips = listOf("Android tutorials", "Space documentary", "Kotlin programming", "Music")
      items(chips) { c ->
        FilterChip(selected = false, onClick = { query = c; onSearch(c) }, label = { Text(c) })
      }
    }

    if (isSearching) {
      Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
      }
    }

    LazyColumn(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      contentPadding = PaddingValues(vertical = 10.dp)
    ) {
      items(videos, key = { it.id }) { video ->
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth().clickable { onPlayVideo(video) }
        ) {
          Column {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)),
              contentAlignment = Alignment.Center
            ) {
              AsyncImage(
                model = video.thumbnailUrl,
                contentDescription = video.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
              )
              Icon(
                imageVector = Icons.Rounded.PlayCircle,
                contentDescription = "Play video",
                tint = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.9f),
                modifier = Modifier.size(54.dp)
              )
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.72f),
                modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp)
              ) {
                Text(
                  text = video.durationText,
                  style = MaterialTheme.typography.labelSmall,
                  color = androidx.compose.ui.graphics.Color.White,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
              }
            }
            Column(modifier = Modifier.padding(12.dp)) {
              Text(video.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2)
              Text("${video.channel} · ${video.sourceLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Spacer(Modifier.height(6.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onPlayVideo(video) }) {
                  Text(if (video.playableStreamUrl != null) "Play In App" else "Open Player")
                }
                OutlinedButton(onClick = { onOpenExternal(video.watchUrl) }) {
                  Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("External Link")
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
private fun PhoneAndOfflineTab(
  contacts: List<ContactEntry>,
  reminders: List<LocalReminderEntity>,
  onLaunchApp: (String) -> Unit,
  onOpenSystemSettings: (String) -> Unit,
  onSetAlarm: (Int, Int, String) -> Unit,
  onOpenCamera: () -> Unit,
  onOpenGallery: () -> Unit,
  onToggleFlashlight: (Boolean) -> Unit,
  onAdjustVolume: (VolumeAction) -> Unit,
  onControlMedia: (MediaAction) -> Unit,
  onLoadContacts: (String) -> Unit,
  onDialContact: (String) -> Unit,
  onAddReminder: (String, String) -> Unit,
  onToggleReminder: (Long, Boolean) -> Unit,
  onDeleteReminder: (Long) -> Unit
) {
  var contactQuery by remember { mutableStateOf("") }
  var reminderTitle by remember { mutableStateOf("") }
  var alarmHour by remember { mutableIntStateOf(7) }
  var alarmMin by remember { mutableIntStateOf(0) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    contentPadding = PaddingValues(bottom = 20.dp)
  ) {
    item {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Launch Apps & Hardware (Works Offline)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val apps = listOf("YouTube", "Chrome", "Maps", "WhatsApp", "Spotify", "Gmail")
            items(apps) { app ->
              OutlinedButton(onClick = { onLaunchApp(app) }) { Text(app) }
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onOpenCamera, modifier = Modifier.weight(1f)) {
              Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Camera")
            }
            OutlinedButton(onClick = onOpenGallery, modifier = Modifier.weight(1f)) {
              Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Gallery")
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { onToggleFlashlight(true) }, modifier = Modifier.weight(1f).testTag("flash_on_btn")) {
              Icon(Icons.Rounded.FlashlightOn, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Torch ON")
            }
            OutlinedButton(onClick = { onToggleFlashlight(false) }, modifier = Modifier.weight(1f).testTag("flash_off_btn")) {
              Icon(Icons.Rounded.FlashlightOff, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Torch OFF")
            }
          }
          Text("Volume & Media Playback", style = MaterialTheme.typography.labelLarge)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
              OutlinedButton(onClick = { onAdjustVolume(VolumeAction.DOWN) }) {
                Icon(Icons.Rounded.VolumeDown, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Vol -")
              }
            }
            item {
              OutlinedButton(onClick = { onAdjustVolume(VolumeAction.UP) }) {
                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Vol +")
              }
            }
            item {
              OutlinedButton(onClick = { onAdjustVolume(VolumeAction.MUTE) }) {
                Icon(Icons.Rounded.VolumeOff, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Mute")
              }
            }
            item {
              OutlinedButton(onClick = { onControlMedia(MediaAction.PLAY) }) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Text("Play")
              }
            }
            item {
              OutlinedButton(onClick = { onControlMedia(MediaAction.PAUSE) }) {
                Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                Text("Pause")
              }
            }
            item {
              OutlinedButton(onClick = { onControlMedia(MediaAction.NEXT) }) {
                Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(16.dp))
                Text("Next")
              }
            }
          }
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val secs = listOf("wifi" to "Wi-Fi", "bluetooth" to "Bluetooth", "display" to "Display", "sound" to "Sound", "main" to "All Settings")
            items(secs) { (id, label) ->
              FilterChip(
                selected = false,
                onClick = { onOpenSystemSettings(id) },
                leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(label) }
              )
            }
          }
        }
      }
    }

    item {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Set Alarm (Clock Intent)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { alarmHour = (alarmHour + 1) % 24 }) { Text("Hour: %02d".format(alarmHour)) }
            OutlinedButton(onClick = { alarmMin = (alarmMin + 15) % 60 }) { Text("Min: %02d".format(alarmMin)) }
            Button(onClick = { onSetAlarm(alarmHour, alarmMin, "CUTE AI Alarm") }) {
              Icon(Icons.Rounded.Alarm, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("Set")
            }
          }
        }
      }
    }

    item {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Contacts & Confirmed Dialer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
              value = contactQuery,
              onValueChange = { contactQuery = it },
              placeholder = { Text("Search contact name…") },
              singleLine = true,
              modifier = Modifier.weight(1f)
            )
            Button(onClick = { onLoadContacts(contactQuery) }) {
              Icon(Icons.Rounded.Contacts, contentDescription = "Search contacts")
            }
          }
          contacts.take(6).forEach { c ->
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column {
                Text(c.name, style = MaterialTheme.typography.labelLarge)
                Text(c.phoneNumber, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              OutlinedButton(onClick = { onDialContact(c.phoneNumber) }) {
                Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Dial")
              }
            }
          }
        }
      }
    }

    item {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Local Offline Reminders", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
              value = reminderTitle,
              onValueChange = { reminderTitle = it },
              placeholder = { Text("Add offline reminder…") },
              singleLine = true,
              modifier = Modifier.weight(1f)
            )
            Button(onClick = {
              if (reminderTitle.isNotBlank()) {
                onAddReminder(reminderTitle, "Local")
                reminderTitle = ""
              }
            }) { Text("Save") }
          }
          reminders.forEach { rem ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Checkbox(
                checked = rem.isCompleted,
                onCheckedChange = { onToggleReminder(rem.id, it) }
              )
              Text(rem.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
              IconButton(onClick = { onDeleteReminder(rem.id) }) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete reminder")
              }
            }
          }
        }
      }
    }
  }
}
