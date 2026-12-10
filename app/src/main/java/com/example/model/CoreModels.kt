package com.example.model

enum class AiCoreState(val label: String) {
  IDLE("Ready"),
  LISTENING("Listening…"),
  THINKING("Thinking…"),
  SPEAKING("Speaking…"),
  PROCESSING("Processing…"),
  SEARCHING("Searching online…"),
  PLAYING_MEDIA("Playing media"),
  ERROR("Attention needed"),
  SLEEPING("Sleeping")
}

enum class CompanionExpression(val label: String) {
  IDLE("Idle"),
  TALKING("Talking"),
  LISTENING("Listening"),
  THINKING("Thinking"),
  HAPPY("Happy"),
  SURPRISED("Surprised"),
  SLEEP("Sleep")
}

enum class ThemeMode(val label: String) {
  AUTO("Automatic"),
  LIGHT("Light"),
  DARK("Dark")
}

enum class AccentPreset(val label: String, val primaryHex: Long, val secondaryHex: Long) {
  CRIMSON_ROSE("Crimson Rose", 0xFFE11D48, 0xFFFF5C8D),
  SAKURA_PINK("Sakura Pink", 0xFFEC4899, 0xFFF472B6),
  CYBER_MINT("Cyber Mint", 0xFF10B981, 0xFF34D399),
  VIOLET_NEBULA("Violet Nebula", 0xFF8B5CF6, 0xFFC084FC),
  ROYAL_RUBY("Royal Ruby", 0xFFB91C1C, 0xFFFB7185)
}

enum class BackgroundStyle(val label: String) {
  PINK_AURORA("White + Pink Aurora"),
  PEARL_FROST("Pearl Frost"),
  SAKURA_SILK("Sakura Silk"),
  OBSIDIAN_GLOW("Obsidian Glow")
}

enum class AiProviderType(
  val id: String,
  val displayName: String,
  val defaultBaseUrl: String,
  val defaultModel: String,
  val availableModels: List<String>,
  val supportsTemperature: Boolean = true
) {
  GEMINI(
    id = "gemini",
    displayName = "Google Gemini",
    defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
    defaultModel = "gemini-2.5-flash",
    availableModels = listOf("gemini-2.5-flash", "gemini-2.5-pro", "gemini-2.0-flash")
  ),
  OPENAI(
    id = "openai",
    displayName = "OpenAI / ChatGPT",
    defaultBaseUrl = "https://api.openai.com/v1",
    defaultModel = "gpt-4o-mini",
    availableModels = listOf("gpt-4o-mini", "gpt-4o", "gpt-4.1-mini", "o4-mini")
  ),
  GROQ(
    id = "groq",
    displayName = "Groq (Llama / Mixtral)",
    defaultBaseUrl = "https://api.groq.com/openai/v1",
    defaultModel = "llama-3.3-70b-versatile",
    availableModels = listOf("llama-3.3-70b-versatile", "llama-3.1-8b-instant", "mixtral-8x7b-32768")
  ),
  OPENROUTER(
    id = "openrouter",
    displayName = "OpenRouter Compatible",
    defaultBaseUrl = "https://openrouter.ai/api/v1",
    defaultModel = "openai/gpt-4o-mini",
    availableModels = listOf("openai/gpt-4o-mini", "anthropic/claude-3.5-sonnet", "google/gemini-2.5-flash")
  ),
  CUSTOM(
    id = "custom",
    displayName = "Custom OpenAI-Compatible Endpoint",
    defaultBaseUrl = "https://api.openai.com/v1",
    defaultModel = "gpt-4o-mini",
    availableModels = listOf("gpt-4o-mini", "custom-model")
  )
}

enum class VoiceLanguageOption(val label: String, val localeTag: String) {
  AUTO("Auto (EN / HI / Hinglish)", "en-IN"),
  ENGLISH_US("English (US)", "en-US"),
  ENGLISH_IN("English (India)", "en-IN"),
  HINDI("Hindi (हिन्दी)", "hi-IN"),
  HINGLISH("Hinglish (Mixed)", "en-IN")
}

enum class ConnectionStatus(val label: String) {
  UNCONFIGURED("Not Configured"),
  CONNECTED("Connected"),
  TESTING("Testing…"),
  ERROR("Connection Error")
}

data class AiProviderConfig(
  val providerType: AiProviderType,
  val enabled: Boolean = providerType == AiProviderType.GEMINI || providerType == AiProviderType.OPENAI,
  val baseUrl: String = providerType.defaultBaseUrl,
  val selectedModel: String = providerType.defaultModel,
  val maxTokens: Int = 700,
  val temperature: Float = 0.7f,
  val hasApiKey: Boolean = false,
  val maskedKey: String = "",
  val status: ConnectionStatus = ConnectionStatus.UNCONFIGURED,
  val lastError: String? = null
)

enum class FloatingPosition(val label: String) {
  TOP_CENTER("Top Center (Dynamic Island)"),
  TOP_LEFT("Top Left"),
  TOP_RIGHT("Top Right")
}

data class AssistantSettings(
  val themeMode: ThemeMode = ThemeMode.LIGHT,
  val accentPreset: AccentPreset = AccentPreset.CRIMSON_ROSE,
  val backgroundStyle: BackgroundStyle = BackgroundStyle.PINK_AURORA,
  val edgeLightingEnabled: Boolean = true,
  val edgeLightingBrightness: Float = 0.85f,
  val edgeLightingSpeed: Float = 1.0f,
  val animationsEnabled: Boolean = true,
  val coreShowCompanion: Boolean = false,
  val selectedCompanionId: String = "sakura_chan",
  val companionScale: Float = 1.0f,
  val companionBackgroundEffect: String = "Sakura Glow",
  val companionAnimStyleOverride: String = "Default",
  val voiceLanguage: VoiceLanguageOption = VoiceLanguageOption.AUTO,
  val selectedVoiceName: String = "",
  val speechRate: Float = 1.0f,
  val speechPitch: Float = 1.0f,
  val autoSpeakResponses: Boolean = true,
  val wakeWordEnabled: Boolean = false,
  val wakeWordPhrase: String = "Hey Cute",
  val wakeWordSensitivity: Float = 0.7f,
  val defaultProvider: AiProviderType = AiProviderType.GEMINI,
  val floatingAssistantEnabled: Boolean = true,
  val floatingSizeScale: Float = 1.0f,
  val floatingPosition: FloatingPosition = FloatingPosition.TOP_CENTER,
  val keepRunningInBackground: Boolean = true,
  val lowPowerWakeMode: Boolean = true,
  val gmailClientId: String = "",
  val operatingMode: OperatingMode = OperatingMode.AUTOMATIC,
  val defaultLocalModelId: String = "smollm2_360m",
  val localContextLength: Int = 2048,
  val localThreads: Int = 4,
  val autoLocalFallback: Boolean = true,
  val memoryEnabled: Boolean = true,
  val preferredResponseStyle: PreferredResponseStyle = PreferredResponseStyle.BALANCED,
  val preferOfflineStt: Boolean = false
)

data class NetworkStatus(
  val isOnline: Boolean = true,
  val transportLabel: String = "Online"
)
