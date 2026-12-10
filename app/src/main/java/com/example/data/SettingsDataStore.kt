package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AccentPreset
import com.example.model.AiProviderConfig
import com.example.model.AiProviderType
import com.example.model.AssistantSettings
import com.example.model.BackgroundStyle
import com.example.model.ConnectionStatus
import com.example.model.FloatingPosition
import com.example.model.ThemeMode
import com.example.model.VoiceLanguageOption
import com.example.security.KeystoreVault
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.cuteDataStore: DataStore<Preferences> by preferencesDataStore(name = "cute_ai_prefs")

class SettingsDataStore(
  private val context: Context,
  private val vault: KeystoreVault
) {
  val settingsFlow: Flow<AssistantSettings> = context.cuteDataStore.data.map { p ->
    AssistantSettings(
      themeMode = runCatching { ThemeMode.valueOf(p[KEY_THEME_MODE] ?: ThemeMode.LIGHT.name) }
        .getOrDefault(ThemeMode.LIGHT),
      accentPreset = runCatching { AccentPreset.valueOf(p[KEY_ACCENT] ?: AccentPreset.CRIMSON_ROSE.name) }
        .getOrDefault(AccentPreset.CRIMSON_ROSE),
      backgroundStyle = runCatching { BackgroundStyle.valueOf(p[KEY_BG_STYLE] ?: BackgroundStyle.PINK_AURORA.name) }
        .getOrDefault(BackgroundStyle.PINK_AURORA),
      edgeLightingEnabled = p[KEY_EDGE_ENABLED] ?: true,
      edgeLightingBrightness = p[KEY_EDGE_BRIGHTNESS] ?: 0.85f,
      edgeLightingSpeed = p[KEY_EDGE_SPEED] ?: 1.0f,
      animationsEnabled = p[KEY_ANIM_ENABLED] ?: true,
      coreShowCompanion = p[KEY_CORE_SHOW_COMPANION] ?: false,
      selectedCompanionId = p[KEY_COMPANION_ID] ?: "sakura_chan",
      companionScale = p[KEY_COMPANION_SCALE] ?: 1.0f,
      companionBackgroundEffect = p[KEY_COMPANION_BG] ?: "Sakura Glow",
      companionAnimStyleOverride = p[KEY_COMPANION_ANIM] ?: "Default",
      voiceLanguage = runCatching { VoiceLanguageOption.valueOf(p[KEY_VOICE_LANG] ?: VoiceLanguageOption.AUTO.name) }
        .getOrDefault(VoiceLanguageOption.AUTO),
      selectedVoiceName = p[KEY_VOICE_NAME] ?: "",
      speechRate = p[KEY_SPEECH_RATE] ?: 1.0f,
      speechPitch = p[KEY_SPEECH_PITCH] ?: 1.0f,
      autoSpeakResponses = p[KEY_AUTO_SPEAK] ?: true,
      wakeWordEnabled = p[KEY_WAKE_WORD_ENABLED] ?: false,
      wakeWordPhrase = p[KEY_WAKE_WORD_PHRASE] ?: "Hey Cute",
      wakeWordSensitivity = p[KEY_WAKE_SENSITIVITY] ?: 0.7f,
      defaultProvider = runCatching { AiProviderType.valueOf(p[KEY_DEFAULT_PROVIDER] ?: AiProviderType.GEMINI.name) }
        .getOrDefault(AiProviderType.GEMINI),
      floatingAssistantEnabled = p[KEY_FLOATING_ENABLED] ?: true,
      floatingSizeScale = p[KEY_FLOATING_SCALE] ?: 1.0f,
      floatingPosition = runCatching { FloatingPosition.valueOf(p[KEY_FLOATING_POS] ?: FloatingPosition.TOP_CENTER.name) }
        .getOrDefault(FloatingPosition.TOP_CENTER),
      keepRunningInBackground = p[KEY_KEEP_BG] ?: true,
      lowPowerWakeMode = p[KEY_LOW_POWER_WAKE] ?: true,
      gmailClientId = p[KEY_GMAIL_CLIENT_ID] ?: "",
      operatingMode = runCatching { com.example.model.OperatingMode.valueOf(p[KEY_OPERATING_MODE] ?: com.example.model.OperatingMode.AUTOMATIC.name) }
        .getOrDefault(com.example.model.OperatingMode.AUTOMATIC),
      defaultLocalModelId = p[KEY_DEFAULT_LOCAL_MODEL] ?: "smollm2_360m",
      localContextLength = p[KEY_LOCAL_CONTEXT] ?: 2048,
      localThreads = p[KEY_LOCAL_THREADS] ?: 4,
      autoLocalFallback = p[KEY_AUTO_LOCAL_FALLBACK] ?: true,
      memoryEnabled = p[KEY_MEMORY_ENABLED] ?: true,
      preferredResponseStyle = runCatching {
        com.example.model.PreferredResponseStyle.valueOf(
          p[KEY_RESPONSE_STYLE] ?: com.example.model.PreferredResponseStyle.BALANCED.name
        )
      }.getOrDefault(com.example.model.PreferredResponseStyle.BALANCED),
      preferOfflineStt = p[KEY_PREFER_OFFLINE_STT] ?: false
    )
  }

  val providersFlow: Flow<List<AiProviderConfig>> = context.cuteDataStore.data.map { p ->
    AiProviderType.entries.map { type ->
      val hasKey = vault.hasProviderApiKey(type)
      val statusStr = p[stringPreferencesKey("prov_status_${type.id}")]
      val status = if (!hasKey) {
        ConnectionStatus.UNCONFIGURED
      } else {
        runCatching { ConnectionStatus.valueOf(statusStr ?: ConnectionStatus.CONNECTED.name) }
          .getOrDefault(ConnectionStatus.CONNECTED)
      }
      AiProviderConfig(
        providerType = type,
        enabled = p[booleanPreferencesKey("prov_enabled_${type.id}")] ?: (type == AiProviderType.GEMINI || type == AiProviderType.OPENAI),
        baseUrl = p[stringPreferencesKey("prov_url_${type.id}")] ?: type.defaultBaseUrl,
        selectedModel = p[stringPreferencesKey("prov_model_${type.id}")] ?: type.defaultModel,
        maxTokens = p[intPreferencesKey("prov_tokens_${type.id}")] ?: 700,
        temperature = p[floatPreferencesKey("prov_temp_${type.id}")] ?: 0.7f,
        hasApiKey = hasKey,
        maskedKey = vault.getMaskedProviderKey(type),
        status = status,
        lastError = p[stringPreferencesKey("prov_err_${type.id}")]
      )
    }
  }

  suspend fun updateSettings(transform: (AssistantSettings) -> AssistantSettings) {
    context.cuteDataStore.edit { p ->
      val current = AssistantSettings(
        themeMode = runCatching { ThemeMode.valueOf(p[KEY_THEME_MODE] ?: ThemeMode.LIGHT.name) }.getOrDefault(ThemeMode.LIGHT),
        accentPreset = runCatching { AccentPreset.valueOf(p[KEY_ACCENT] ?: AccentPreset.CRIMSON_ROSE.name) }.getOrDefault(AccentPreset.CRIMSON_ROSE),
        backgroundStyle = runCatching { BackgroundStyle.valueOf(p[KEY_BG_STYLE] ?: BackgroundStyle.PINK_AURORA.name) }.getOrDefault(BackgroundStyle.PINK_AURORA),
        edgeLightingEnabled = p[KEY_EDGE_ENABLED] ?: true,
        edgeLightingBrightness = p[KEY_EDGE_BRIGHTNESS] ?: 0.85f,
        edgeLightingSpeed = p[KEY_EDGE_SPEED] ?: 1.0f,
        animationsEnabled = p[KEY_ANIM_ENABLED] ?: true,
        coreShowCompanion = p[KEY_CORE_SHOW_COMPANION] ?: false,
        selectedCompanionId = p[KEY_COMPANION_ID] ?: "sakura_chan",
        companionScale = p[KEY_COMPANION_SCALE] ?: 1.0f,
        companionBackgroundEffect = p[KEY_COMPANION_BG] ?: "Sakura Glow",
        companionAnimStyleOverride = p[KEY_COMPANION_ANIM] ?: "Default",
        voiceLanguage = runCatching { VoiceLanguageOption.valueOf(p[KEY_VOICE_LANG] ?: VoiceLanguageOption.AUTO.name) }.getOrDefault(VoiceLanguageOption.AUTO),
        selectedVoiceName = p[KEY_VOICE_NAME] ?: "",
        speechRate = p[KEY_SPEECH_RATE] ?: 1.0f,
        speechPitch = p[KEY_SPEECH_PITCH] ?: 1.0f,
        autoSpeakResponses = p[KEY_AUTO_SPEAK] ?: true,
        wakeWordEnabled = p[KEY_WAKE_WORD_ENABLED] ?: false,
        wakeWordPhrase = p[KEY_WAKE_WORD_PHRASE] ?: "Hey Cute",
        wakeWordSensitivity = p[KEY_WAKE_SENSITIVITY] ?: 0.7f,
        defaultProvider = runCatching { AiProviderType.valueOf(p[KEY_DEFAULT_PROVIDER] ?: AiProviderType.GEMINI.name) }.getOrDefault(AiProviderType.GEMINI),
        floatingAssistantEnabled = p[KEY_FLOATING_ENABLED] ?: true,
        floatingSizeScale = p[KEY_FLOATING_SCALE] ?: 1.0f,
        floatingPosition = runCatching { FloatingPosition.valueOf(p[KEY_FLOATING_POS] ?: FloatingPosition.TOP_CENTER.name) }.getOrDefault(FloatingPosition.TOP_CENTER),
        keepRunningInBackground = p[KEY_KEEP_BG] ?: true,
        lowPowerWakeMode = p[KEY_LOW_POWER_WAKE] ?: true,
        gmailClientId = p[KEY_GMAIL_CLIENT_ID] ?: "",
        operatingMode = runCatching { com.example.model.OperatingMode.valueOf(p[KEY_OPERATING_MODE] ?: com.example.model.OperatingMode.AUTOMATIC.name) }.getOrDefault(com.example.model.OperatingMode.AUTOMATIC),
        defaultLocalModelId = p[KEY_DEFAULT_LOCAL_MODEL] ?: "smollm2_360m",
        localContextLength = p[KEY_LOCAL_CONTEXT] ?: 2048,
        localThreads = p[KEY_LOCAL_THREADS] ?: 4,
        autoLocalFallback = p[KEY_AUTO_LOCAL_FALLBACK] ?: true,
        memoryEnabled = p[KEY_MEMORY_ENABLED] ?: true,
        preferredResponseStyle = runCatching { com.example.model.PreferredResponseStyle.valueOf(p[KEY_RESPONSE_STYLE] ?: com.example.model.PreferredResponseStyle.BALANCED.name) }.getOrDefault(com.example.model.PreferredResponseStyle.BALANCED),
        preferOfflineStt = p[KEY_PREFER_OFFLINE_STT] ?: false
      )
      val next = transform(current)
      p[KEY_THEME_MODE] = next.themeMode.name
      p[KEY_ACCENT] = next.accentPreset.name
      p[KEY_BG_STYLE] = next.backgroundStyle.name
      p[KEY_EDGE_ENABLED] = next.edgeLightingEnabled
      p[KEY_EDGE_BRIGHTNESS] = next.edgeLightingBrightness
      p[KEY_EDGE_SPEED] = next.edgeLightingSpeed
      p[KEY_ANIM_ENABLED] = next.animationsEnabled
      p[KEY_CORE_SHOW_COMPANION] = next.coreShowCompanion
      p[KEY_COMPANION_ID] = next.selectedCompanionId
      p[KEY_COMPANION_SCALE] = next.companionScale
      p[KEY_COMPANION_BG] = next.companionBackgroundEffect
      p[KEY_COMPANION_ANIM] = next.companionAnimStyleOverride
      p[KEY_VOICE_LANG] = next.voiceLanguage.name
      p[KEY_VOICE_NAME] = next.selectedVoiceName
      p[KEY_SPEECH_RATE] = next.speechRate
      p[KEY_SPEECH_PITCH] = next.speechPitch
      p[KEY_AUTO_SPEAK] = next.autoSpeakResponses
      p[KEY_WAKE_WORD_ENABLED] = next.wakeWordEnabled
      p[KEY_WAKE_WORD_PHRASE] = next.wakeWordPhrase
      p[KEY_WAKE_SENSITIVITY] = next.wakeWordSensitivity
      p[KEY_DEFAULT_PROVIDER] = next.defaultProvider.name
      p[KEY_FLOATING_ENABLED] = next.floatingAssistantEnabled
      p[KEY_FLOATING_SCALE] = next.floatingSizeScale
      p[KEY_FLOATING_POS] = next.floatingPosition.name
      p[KEY_KEEP_BG] = next.keepRunningInBackground
      p[KEY_LOW_POWER_WAKE] = next.lowPowerWakeMode
      p[KEY_GMAIL_CLIENT_ID] = next.gmailClientId
      p[KEY_OPERATING_MODE] = next.operatingMode.name
      p[KEY_DEFAULT_LOCAL_MODEL] = next.defaultLocalModelId
      p[KEY_LOCAL_CONTEXT] = next.localContextLength
      p[KEY_LOCAL_THREADS] = next.localThreads
      p[KEY_AUTO_LOCAL_FALLBACK] = next.autoLocalFallback
      p[KEY_MEMORY_ENABLED] = next.memoryEnabled
      p[KEY_RESPONSE_STYLE] = next.preferredResponseStyle.name
      p[KEY_PREFER_OFFLINE_STT] = next.preferOfflineStt
    }
  }

  suspend fun saveProviderConfig(
    provider: AiProviderType,
    enabled: Boolean,
    baseUrl: String,
    model: String,
    maxTokens: Int,
    temperature: Float,
    status: ConnectionStatus? = null,
    error: String? = null
  ) {
    context.cuteDataStore.edit { p ->
      p[booleanPreferencesKey("prov_enabled_${provider.id}")] = enabled
      p[stringPreferencesKey("prov_url_${provider.id}")] = baseUrl.trim().ifBlank { provider.defaultBaseUrl }
      p[stringPreferencesKey("prov_model_${provider.id}")] = model.trim().ifBlank { provider.defaultModel }
      p[intPreferencesKey("prov_tokens_${provider.id}")] = maxTokens.coerceIn(100, 4096)
      p[floatPreferencesKey("prov_temp_${provider.id}")] = temperature.coerceIn(0f, 1.5f)
      if (status != null) {
        p[stringPreferencesKey("prov_status_${provider.id}")] = status.name
      }
      if (error != null) {
        p[stringPreferencesKey("prov_err_${provider.id}")] = error
      } else {
        p.remove(stringPreferencesKey("prov_err_${provider.id}"))
      }
    }
  }

  suspend fun updateProviderStatus(provider: AiProviderType, status: ConnectionStatus, error: String? = null) {
    context.cuteDataStore.edit { p ->
      p[stringPreferencesKey("prov_status_${provider.id}")] = status.name
      if (error.isNullOrBlank()) {
        p.remove(stringPreferencesKey("prov_err_${provider.id}"))
      } else {
        p[stringPreferencesKey("prov_err_${provider.id}")] = error
      }
    }
  }

  suspend fun clearAllSettings() {
    context.cuteDataStore.edit { it.clear() }
  }

  companion object {
    private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
    private val KEY_ACCENT = stringPreferencesKey("accent_preset")
    private val KEY_BG_STYLE = stringPreferencesKey("bg_style")
    private val KEY_EDGE_ENABLED = booleanPreferencesKey("edge_enabled")
    private val KEY_EDGE_BRIGHTNESS = floatPreferencesKey("edge_brightness")
    private val KEY_EDGE_SPEED = floatPreferencesKey("edge_speed")
    private val KEY_ANIM_ENABLED = booleanPreferencesKey("anim_enabled")
    private val KEY_CORE_SHOW_COMPANION = booleanPreferencesKey("core_show_companion")
    private val KEY_COMPANION_ID = stringPreferencesKey("companion_id")
    private val KEY_COMPANION_SCALE = floatPreferencesKey("companion_scale")
    private val KEY_COMPANION_BG = stringPreferencesKey("companion_bg")
    private val KEY_COMPANION_ANIM = stringPreferencesKey("companion_anim")
    private val KEY_VOICE_LANG = stringPreferencesKey("voice_lang")
    private val KEY_VOICE_NAME = stringPreferencesKey("voice_name")
    private val KEY_SPEECH_RATE = floatPreferencesKey("speech_rate")
    private val KEY_SPEECH_PITCH = floatPreferencesKey("speech_pitch")
    private val KEY_AUTO_SPEAK = booleanPreferencesKey("auto_speak")
    private val KEY_WAKE_WORD_ENABLED = booleanPreferencesKey("wake_word_enabled")
    private val KEY_WAKE_WORD_PHRASE = stringPreferencesKey("wake_word_phrase")
    private val KEY_WAKE_SENSITIVITY = floatPreferencesKey("wake_sensitivity")
    private val KEY_DEFAULT_PROVIDER = stringPreferencesKey("default_provider")
    private val KEY_FLOATING_ENABLED = booleanPreferencesKey("floating_enabled")
    private val KEY_FLOATING_SCALE = floatPreferencesKey("floating_scale")
    private val KEY_FLOATING_POS = stringPreferencesKey("floating_pos")
    private val KEY_KEEP_BG = booleanPreferencesKey("keep_bg")
    private val KEY_LOW_POWER_WAKE = booleanPreferencesKey("low_power_wake")
    private val KEY_GMAIL_CLIENT_ID = stringPreferencesKey("gmail_client_id")
    private val KEY_OPERATING_MODE = stringPreferencesKey("operating_mode")
    private val KEY_DEFAULT_LOCAL_MODEL = stringPreferencesKey("default_local_model")
    private val KEY_LOCAL_CONTEXT = intPreferencesKey("local_context")
    private val KEY_LOCAL_THREADS = intPreferencesKey("local_threads")
    private val KEY_AUTO_LOCAL_FALLBACK = booleanPreferencesKey("auto_local_fallback")
    private val KEY_MEMORY_ENABLED = booleanPreferencesKey("memory_enabled")
    private val KEY_RESPONSE_STYLE = stringPreferencesKey("response_style")
    private val KEY_PREFER_OFFLINE_STT = booleanPreferencesKey("prefer_offline_stt")
  }
}
