package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AnimeCatalog
import com.example.model.AnimeCategory
import com.example.model.AnimeCompanion
import com.example.model.AssistantSettings
import com.example.model.CompanionExpression
import com.example.model.NetworkStatus
import com.example.network.GmailMessageItem
import com.example.network.GmailRepository
import com.example.ui.components.AnimeCompanionCanvas
import com.example.ui.theme.CuteCrimson
import com.example.ui.theme.CuteEmerald

@Composable
fun AnimeCompanionLibraryTab(
  settings: AssistantSettings,
  activeCompanion: AnimeCompanion,
  onSelectCompanion: (String) -> Unit,
  onUpdateCustomization: (scale: Float, bgEffect: String, animStyle: String) -> Unit
) {
  var selectedCategory by remember { mutableStateOf<AnimeCategory?>(null) }
  var previewExpression by remember { mutableStateOf(CompanionExpression.IDLE) }

  val filtered = remember(selectedCategory) {
    if (selectedCategory == null) AnimeCatalog.companions
    else AnimeCatalog.companions.filter { it.category == selectedCategory }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    // Live Interactive Preview Stage
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      shadowElevation = 4.dp
    ) {
      Column(modifier = Modifier.padding(14.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          AnimeCompanionCanvas(
            companion = activeCompanion,
            expression = previewExpression,
            animationsEnabled = settings.animationsEnabled,
            scaleMultiplier = settings.companionScale,
            backgroundEffect = settings.companionBackgroundEffect,
            animStyleOverride = settings.companionAnimStyleOverride,
            modifier = Modifier.size(116.dp)
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = activeCompanion.name,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = activeCompanion.category.label,
              style = MaterialTheme.typography.labelSmall,
              color = CuteCrimson
            )
            Spacer(Modifier.height(4.dp))
            Text(
              text = activeCompanion.personality,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2
            )
            Spacer(Modifier.height(6.dp))
            Text(
              text = "Size: ${(settings.companionScale * 100).toInt()}%",
              style = MaterialTheme.typography.labelSmall
            )
            Slider(
              value = settings.companionScale,
              onValueChange = {
                onUpdateCustomization(it, settings.companionBackgroundEffect, settings.companionAnimStyleOverride)
              },
              valueRange = 0.75f..1.20f,
              modifier = Modifier.height(28.dp)
            )
          }
        }

        // Expression Preview Buttons (All 7 expressions)
        Text("Preview Expression", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(CompanionExpression.entries) { expr ->
            FilterChip(
              selected = previewExpression == expr,
              onClick = { previewExpression = expr },
              label = { Text(expr.label) }
            )
          }
        }

        // Background Effects & Animation Styles
        val bgEffects = listOf("Sakura Glow", "Holo Ring", "Cyber Grid")
        val animStyles = listOf("Default", "Bouncy", "Floaty", "Cyber Pulse", "Orbital", "Serene")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(bgEffects) { bg ->
            FilterChip(
              selected = settings.companionBackgroundEffect == bg,
              onClick = { onUpdateCustomization(settings.companionScale, bg, settings.companionAnimStyleOverride) },
              label = { Text(bg) }
            )
          }
          items(animStyles) { style ->
            FilterChip(
              selected = settings.companionAnimStyleOverride == style,
              onClick = { onUpdateCustomization(settings.companionScale, settings.companionBackgroundEffect, style) },
              label = { Text("Anim: $style") }
            )
          }
        }
      }
    }

    Spacer(Modifier.height(10.dp))

    // Category Filter Chips
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      item {
        FilterChip(
          selected = selectedCategory == null,
          onClick = { selectedCategory = null },
          label = { Text("All (${AnimeCatalog.companions.size})") }
        )
      }
      items(AnimeCategory.entries) { cat ->
        FilterChip(
          selected = selectedCategory == cat,
          onClick = { selectedCategory = cat },
          label = { Text(cat.label) }
        )
      }
    }

    Spacer(Modifier.height(8.dp))

    // 32 Companion Grid
    LazyVerticalGrid(
      columns = GridCells.Adaptive(minSize = 148.dp),
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      contentPadding = PaddingValues(bottom = 16.dp)
    ) {
      items(filtered, key = { it.id }) { comp ->
        val isActive = comp.id == activeCompanion.id
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("companion_card_${comp.id}")
            .clickable { onSelectCompanion(comp.id) },
          shape = RoundedCornerShape(20.dp),
          color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
          else MaterialTheme.colorScheme.surface,
          border = BorderStroke(
            width = if (isActive) 2.dp else 1.dp,
            color = if (isActive) CuteCrimson else MaterialTheme.colorScheme.outlineVariant
          ),
          shadowElevation = if (isActive) 4.dp else 2.dp
        ) {
          Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            AnimeCompanionCanvas(
              companion = comp,
              expression = if (isActive) previewExpression else CompanionExpression.IDLE,
              animationsEnabled = settings.animationsEnabled,
              modifier = Modifier.size(84.dp)
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = comp.name,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              if (isActive) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = "Active", tint = CuteCrimson, modifier = Modifier.size(15.dp))
              }
            }
            Text(
              text = comp.category.label,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }
    }
  }
}

@Composable
fun GmailIntegrationTab(
  settings: AssistantSettings,
  networkStatus: NetworkStatus,
  isConnected: Boolean,
  connectedEmail: String,
  messages: List<GmailMessageItem>,
  isLoading: Boolean,
  error: String?,
  aiSummary: String?,
  onConnect: (String) -> Unit,
  onRefresh: (String) -> Unit,
  onSummarize: (GmailMessageItem) -> Unit,
  onCreateDraft: (to: String, subject: String, body: String) -> Unit,
  onSendEmail: (to: String, subject: String, body: String, threadId: String?) -> Unit,
  onArchive: (String) -> Unit,
  onDisconnect: () -> Unit
) {
  var clientIdInput by remember(settings.gmailClientId) { mutableStateOf(settings.gmailClientId) }
  var searchInput by remember { mutableStateOf("") }
  var selectedEmail by remember { mutableStateOf<GmailMessageItem?>(null) }
  var showComposeDialog by remember { mutableStateOf(false) }
  var replyTarget by remember { mutableStateOf<GmailMessageItem?>(null) }

  Column(modifier = Modifier.fillMaxSize()) {
    if (!isConnected) {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Email, contentDescription = null, tint = CuteCrimson)
            Text("Connect Gmail via Google OAuth 2.0", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
          Text(
            text = "CUTE AI uses secure PKCE OAuth 2.0 in your browser and never asks for your Gmail password. " +
              "Enter your Google Cloud Android/Installed OAuth Client ID (redirect URI: ${GmailRepository.REDIRECT_URI}) to sign in.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          OutlinedTextField(
            value = clientIdInput,
            onValueChange = { clientIdInput = it },
            label = { Text("Google OAuth 2.0 Client ID") },
            placeholder = { Text("123456-abc.apps.googleusercontent.com") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("gmail_client_id_input")
          )
          if (!error.isNullOrBlank()) {
            Text(error, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
          }
          Button(
            onClick = { onConnect(clientIdInput) },
            enabled = networkStatus.isOnline,
            modifier = Modifier.fillMaxWidth().testTag("gmail_connect_button")
          ) {
            Text(if (networkStatus.isOnline) "Connect Gmail Securely" else "Offline — Connect to Internet")
          }
        }
      }
    } else {
      // Connected Header + Search + Compose
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Gmail Connected", style = MaterialTheme.typography.labelLarge, color = CuteEmerald, fontWeight = FontWeight.Bold)
              Text(connectedEmail.ifBlank { "Authorized Account" }, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row {
              IconButton(onClick = { showComposeDialog = true }) {
                Icon(Icons.Rounded.Edit, contentDescription = "Compose email")
              }
              IconButton(onClick = { onRefresh(searchInput) }) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh inbox")
              }
              IconButton(onClick = onDisconnect, modifier = Modifier.testTag("gmail_disconnect_button")) {
                Icon(Icons.Rounded.Logout, contentDescription = "Disconnect Gmail", tint = CuteCrimson)
              }
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = searchInput,
              onValueChange = { searchInput = it },
              placeholder = { Text("Search Gmail…") },
              singleLine = true,
              modifier = Modifier.weight(1f)
            )
            Button(onClick = { onRefresh(searchInput) }) {
              Icon(Icons.Rounded.Search, contentDescription = "Search")
            }
          }
        }
      }

      if (!aiSummary.isNullOrBlank()) {
        Spacer(Modifier.height(8.dp))
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CuteCrimson, modifier = Modifier.size(16.dp))
              Text("AI Email Summary", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(4.dp))
            Text(aiSummary, style = MaterialTheme.typography.bodyMedium)
          }
        }
      }

      if (isLoading) {
        Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      }
      if (!error.isNullOrBlank()) {
        Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(8.dp))
      }

      Spacer(Modifier.height(8.dp))

      LazyColumn(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
      ) {
        items(messages, key = { it.id }) { email ->
          Surface(
            modifier = Modifier.fillMaxWidth().clickable { selectedEmail = email },
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text(
                  text = email.from.substringBefore("<").trim().ifBlank { email.from },
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = if (email.isUnread) FontWeight.Bold else FontWeight.Medium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f)
                )
                Text(email.date, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Text(
                text = email.subject,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (email.isUnread) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = email.snippet,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
              )
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = { onSummarize(email) }) {
                  Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Summarize")
                }
                TextButton(onClick = { replyTarget = email; showComposeDialog = true }) {
                  Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Reply")
                }
                TextButton(onClick = { onArchive(email.id) }) {
                  Icon(Icons.Rounded.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Archive")
                }
              }
            }
          }
        }
      }
    }
  }

  selectedEmail?.let { email ->
    AlertDialog(
      onDismissRequest = { selectedEmail = null },
      title = { Text(email.subject) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("From: ${email.from}", style = MaterialTheme.typography.labelMedium)
          Text(email.bodyText, style = MaterialTheme.typography.bodyMedium)
        }
      },
      confirmButton = {
        Button(onClick = {
          onSummarize(email)
          selectedEmail = null
        }) { Text("AI Summarize") }
      },
      dismissButton = {
        TextButton(onClick = { selectedEmail = null }) { Text("Close") }
      }
    )
  }

  if (showComposeDialog) {
    var to by remember(replyTarget) {
      mutableStateOf(
        replyTarget?.from?.substringAfter("<")?.substringBefore(">")?.takeIf { it.contains("@") }
          ?: replyTarget?.from.orEmpty()
      )
    }
    var subj by remember(replyTarget) {
      mutableStateOf(replyTarget?.let { "Re: ${it.subject}" }.orEmpty())
    }
    var body by remember { mutableStateOf("") }

    AlertDialog(
      onDismissRequest = { showComposeDialog = false; replyTarget = null },
      title = { Text(if (replyTarget != null) "Reply to Email" else "Compose Email / Draft") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = to, onValueChange = { to = it }, label = { Text("To") }, singleLine = true)
          OutlinedTextField(value = subj, onValueChange = { subj = it }, label = { Text("Subject") }, singleLine = true)
          OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Message") }, minLines = 3)
        }
      },
      confirmButton = {
        Button(onClick = {
          onSendEmail(to, subj, body, replyTarget?.threadId)
          showComposeDialog = false
          replyTarget = null
        }) { Text("Send") }
      },
      dismissButton = {
        Row {
          OutlinedButton(onClick = {
            onCreateDraft(to, subj, body)
            showComposeDialog = false
            replyTarget = null
          }) { Text("Save Draft") }
          Spacer(Modifier.width(6.dp))
          TextButton(onClick = { showComposeDialog = false; replyTarget = null }) { Text("Cancel") }
        }
      }
    )
  }
}
