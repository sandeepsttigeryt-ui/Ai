package com.example.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MicNone
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.ui.graphics.vector.ImageVector

object CuteRoutes {
  const val HOME = "home"
  const val CHAT = "chat"
  const val EXPLORE = "explore"
  const val SETTINGS_HUB = "settings_hub"

  // Settings Detail Destinations (15 required + 2 preserved customization screens)
  const val SETTINGS_MODEL_STORE = "settings/model_store"
  const val SETTINGS_MODEL_MANAGER = "settings/model_manager"
  const val SETTINGS_ACTIVE_MODEL = "settings/active_model"
  const val SETTINGS_OFFLINE_MODE = "settings/offline_mode"
  const val SETTINGS_ONLINE_MODE = "settings/online_mode"
  const val SETTINGS_AUTO_SWITCHING = "settings/auto_switching"
  const val SETTINGS_MEMORY_HISTORY = "settings/memory_history"
  const val SETTINGS_VOICE_LANGUAGE = "settings/voice_language"
  const val SETTINGS_OFFLINE_VOICE = "settings/offline_voice"
  const val SETTINGS_DEFAULT_ASSISTANT = "settings/default_assistant"
  const val SETTINGS_BACKGROUND_ASSISTANT = "settings/background_assistant"
  const val SETTINGS_WAKE_WORD = "settings/wake_word"
  const val SETTINGS_PERFORMANCE_RAM = "settings/performance_ram"
  const val SETTINGS_STORAGE = "settings/storage"
  const val SETTINGS_PRIVACY_PERMISSIONS = "settings/privacy_permissions"
  const val SETTINGS_APPEARANCE = "settings/appearance"
  const val SETTINGS_ANIME_COMPANIONS = "settings/anime_companions"

  val allRoutes: Set<String> = setOf(
    HOME,
    CHAT,
    EXPLORE,
    SETTINGS_HUB,
    SETTINGS_MODEL_STORE,
    SETTINGS_MODEL_MANAGER,
    SETTINGS_ACTIVE_MODEL,
    SETTINGS_OFFLINE_MODE,
    SETTINGS_ONLINE_MODE,
    SETTINGS_AUTO_SWITCHING,
    SETTINGS_MEMORY_HISTORY,
    SETTINGS_VOICE_LANGUAGE,
    SETTINGS_OFFLINE_VOICE,
    SETTINGS_DEFAULT_ASSISTANT,
    SETTINGS_BACKGROUND_ASSISTANT,
    SETTINGS_WAKE_WORD,
    SETTINGS_PERFORMANCE_RAM,
    SETTINGS_STORAGE,
    SETTINGS_PRIVACY_PERMISSIONS,
    SETTINGS_APPEARANCE,
    SETTINGS_ANIME_COMPANIONS
  )
}

enum class SettingsGroup(val title: String) {
  AI_BRAIN("Local & Cloud AI Brain"),
  VOICE_ASSISTANT("Voice, Wake Word & System Assistant"),
  PERFORMANCE_STORAGE("Performance, Storage & Memory"),
  PRIVACY_PERSONALIZATION("Privacy, Permissions & Appearance")
}

enum class SettingsSection(
  val key: String,
  val route: String,
  val title: String,
  val group: SettingsGroup,
  val icon: ImageVector
) {
  AI_MODEL_STORE(
    key = "model_store",
    route = CuteRoutes.SETTINGS_MODEL_STORE,
    title = "Cute AI Model Store",
    group = SettingsGroup.AI_BRAIN,
    icon = Icons.Rounded.Storefront
  ),
  LOCAL_MODEL_MANAGER(
    key = "model_manager",
    route = CuteRoutes.SETTINGS_MODEL_MANAGER,
    title = "Local AI Model Manager",
    group = SettingsGroup.AI_BRAIN,
    icon = Icons.Rounded.Memory
  ),
  ACTIVE_AI_MODEL(
    key = "active_model",
    route = CuteRoutes.SETTINGS_ACTIVE_MODEL,
    title = "Active AI Model",
    group = SettingsGroup.AI_BRAIN,
    icon = Icons.Rounded.AutoAwesome
  ),
  ONLINE_AI_MODE(
    key = "online_mode",
    route = CuteRoutes.SETTINGS_ONLINE_MODE,
    title = "Online AI Mode",
    group = SettingsGroup.AI_BRAIN,
    icon = Icons.Rounded.CloudDone
  ),
  OFFLINE_AI_MODE(
    key = "offline_mode",
    route = CuteRoutes.SETTINGS_OFFLINE_MODE,
    title = "Offline AI Mode",
    group = SettingsGroup.AI_BRAIN,
    icon = Icons.Rounded.CloudOff
  ),
  AUTOMATIC_AI_SWITCHING(
    key = "auto_switching",
    route = CuteRoutes.SETTINGS_AUTO_SWITCHING,
    title = "Automatic AI Switching",
    group = SettingsGroup.AI_BRAIN,
    icon = Icons.Rounded.SwapHoriz
  ),
  CONVERSATION_MEMORY(
    key = "memory_history",
    route = CuteRoutes.SETTINGS_MEMORY_HISTORY,
    title = "Conversation History & Memory",
    group = SettingsGroup.PERFORMANCE_STORAGE,
    icon = Icons.Rounded.History
  ),
  VOICE_LANGUAGE(
    key = "voice_language",
    route = CuteRoutes.SETTINGS_VOICE_LANGUAGE,
    title = "Voice & Language Settings",
    group = SettingsGroup.VOICE_ASSISTANT,
    icon = Icons.Rounded.RecordVoiceOver
  ),
  OFFLINE_VOICE(
    key = "offline_voice",
    route = CuteRoutes.SETTINGS_OFFLINE_VOICE,
    title = "Offline Voice Recognition",
    group = SettingsGroup.VOICE_ASSISTANT,
    icon = Icons.Rounded.MicNone
  ),
  DEFAULT_ASSISTANT(
    key = "default_assistant",
    route = CuteRoutes.SETTINGS_DEFAULT_ASSISTANT,
    title = "Default Digital Assistant",
    group = SettingsGroup.VOICE_ASSISTANT,
    icon = Icons.Rounded.TouchApp
  ),
  BACKGROUND_ASSISTANT(
    key = "background_assistant",
    route = CuteRoutes.SETTINGS_BACKGROUND_ASSISTANT,
    title = "Background Assistant",
    group = SettingsGroup.VOICE_ASSISTANT,
    icon = Icons.Rounded.Layers
  ),
  WAKE_WORD(
    key = "wake_word",
    route = CuteRoutes.SETTINGS_WAKE_WORD,
    title = "Wake Word Settings",
    group = SettingsGroup.VOICE_ASSISTANT,
    icon = Icons.Rounded.GraphicEq
  ),
  PERFORMANCE_RAM(
    key = "performance_ram",
    route = CuteRoutes.SETTINGS_PERFORMANCE_RAM,
    title = "AI Performance & RAM Usage",
    group = SettingsGroup.PERFORMANCE_STORAGE,
    icon = Icons.Rounded.Speed
  ),
  STORAGE_MANAGEMENT(
    key = "storage",
    route = CuteRoutes.SETTINGS_STORAGE,
    title = "Storage Management",
    group = SettingsGroup.PERFORMANCE_STORAGE,
    icon = Icons.Rounded.Storage
  ),
  PRIVACY_PERMISSIONS(
    key = "privacy_permissions",
    route = CuteRoutes.SETTINGS_PRIVACY_PERMISSIONS,
    title = "Privacy & Permissions",
    group = SettingsGroup.PRIVACY_PERSONALIZATION,
    icon = Icons.Rounded.Security
  ),
  APPEARANCE(
    key = "appearance",
    route = CuteRoutes.SETTINGS_APPEARANCE,
    title = "Appearance & Edge Lighting",
    group = SettingsGroup.PRIVACY_PERSONALIZATION,
    icon = Icons.Rounded.Palette
  ),
  ANIME_COMPANIONS(
    key = "anime_companions",
    route = CuteRoutes.SETTINGS_ANIME_COMPANIONS,
    title = "Anime Companions (32 Characters)",
    group = SettingsGroup.PRIVACY_PERSONALIZATION,
    icon = Icons.Rounded.FaceRetouchingNatural
  );

  companion object {
    fun byGroup(group: SettingsGroup): List<SettingsSection> =
      entries.filter { it.group == group }
  }
}
