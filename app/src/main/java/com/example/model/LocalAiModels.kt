package com.example.model

enum class OperatingMode(val label: String, val shortLabel: String) {
  AUTOMATIC("Automatic (Online → Local Fallback)", "Auto"),
  ONLINE("Online Mode (Cloud Providers)", "Online"),
  OFFLINE("Offline Mode (Local AI Brain)", "Offline")
}

enum class PreferredResponseStyle(val label: String) {
  CONCISE("Concise"),
  BALANCED("Balanced"),
  DETAILED("Detailed")
}

enum class LocalModelStatus {
  NOT_DOWNLOADED,
  DOWNLOADING,
  PAUSED,
  VERIFYING,
  DOWNLOADED,
  LOADING,
  LOADED,
  ERROR
}

data class LocalModelSpec(
  val id: String,
  val name: String,
  val family: String,
  val quantization: String,
  val description: String,
  val licenseName: String,
  val downloadUrl: String,
  val fileName: String,
  val expectedSizeBytes: Long,
  val minRamGb: Float,
  val recommendedContext: Int,
  val strengths: List<String>
)

data class LocalModelItemState(
  val spec: LocalModelSpec,
  val status: LocalModelStatus = LocalModelStatus.NOT_DOWNLOADED,
  val downloadedBytes: Long = 0L,
  val totalBytes: Long = spec.expectedSizeBytes,
  val progressFraction: Float = 0f,
  val isCompatibleWithDevice: Boolean = true,
  val compatibilityReason: String = "Compatible",
  val localFilePath: String? = null,
  val errorMessage: String? = null
)

data class DeviceCapabilities(
  val totalRamGb: Float,
  val availableRamGb: Float,
  val freeStorageGb: Float,
  val is64BitSupported: Boolean,
  val cpuCores: Int,
  val abiSummary: String
)

data class LocalEngineMetrics(
  val loadedModelId: String? = null,
  val loadedModelName: String? = null,
  val isGenerating: Boolean = false,
  val tokensPerSecond: Float = 0f,
  val estimatedRamMb: Int = 0,
  val contextLength: Int = 2048,
  val gpuAccelerated: Boolean = false,
  val backendDetail: String = "CPU (ARM64 NEON)"
)
