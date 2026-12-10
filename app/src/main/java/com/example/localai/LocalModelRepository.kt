package com.example.localai

import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.StatFs
import com.example.data.LocalModelCatalog
import com.example.model.DeviceCapabilities
import com.example.model.LocalModelItemState
import com.example.model.LocalModelSpec
import com.example.model.LocalModelStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.nehuatl.llamacpp.LlamaAndroid
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class LocalModelRepository(private val context: Context) {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val httpClient = OkHttpClient.Builder()
    .connectTimeout(30, TimeUnit.SECONDS)
    .readTimeout(60, TimeUnit.SECONDS)
    .followRedirects(true)
    .followSslRedirects(true)
    .build()

  private val modelsDir: File by lazy {
    val external = context.getExternalFilesDir("cute_models")
    val dir = external ?: File(context.filesDir, "cute_models")
    if (!dir.exists()) dir.mkdirs()
    dir
  }

  private val activeJobs = ConcurrentHashMap<String, Job>()
  private val llamaChecker by lazy { LlamaAndroid(context.contentResolver) }

  private val _modelStates = MutableStateFlow<List<LocalModelItemState>>(emptyList())
  val modelStates: StateFlow<List<LocalModelItemState>> = _modelStates.asStateFlow()

  init {
    refreshInventory()
  }

  fun readDeviceCapabilities(): DeviceCapabilities {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val memInfo = ActivityManager.MemoryInfo()
    am.getMemoryInfo(memInfo)

    val totalRamGb = memInfo.totalMem / (1024f * 1024f * 1024f)
    val availRamGb = memInfo.availMem / (1024f * 1024f * 1024f)

    val stat = StatFs(modelsDir.absolutePath)
    val freeStorageGb = (stat.availableBlocksLong * stat.blockSizeLong) / (1024f * 1024f * 1024f)

    val is64Bit = Build.SUPPORTED_64_BIT_ABIS.isNotEmpty()
    val cores = Runtime.getRuntime().availableProcessors()
    val abis = Build.SUPPORTED_ABIS.joinToString(", ")

    return DeviceCapabilities(
      totalRamGb = totalRamGb,
      availableRamGb = availRamGb,
      freeStorageGb = freeStorageGb,
      is64BitSupported = is64Bit,
      cpuCores = cores,
      abiSummary = abis
    )
  }

  fun refreshInventory(loadedModelId: String? = null, loadingModelId: String? = null) {
    val caps = readDeviceCapabilities()
    val currentMap = _modelStates.value.associateBy { it.spec.id }

    _modelStates.value = LocalModelCatalog.models.map { spec ->
      val finalFile = File(modelsDir, spec.fileName)
      val partFile = File(modelsDir, "${spec.fileName}.part")
      val prev = currentMap[spec.id]
      val (compat, reason) = evaluateCompatibility(spec, caps, finalFile.exists())

      when {
        loadedModelId == spec.id && finalFile.exists() -> LocalModelItemState(
          spec = spec,
          status = LocalModelStatus.LOADED,
          downloadedBytes = finalFile.length(),
          totalBytes = finalFile.length(),
          progressFraction = 1f,
          isCompatibleWithDevice = compat,
          compatibilityReason = reason,
          localFilePath = finalFile.absolutePath
        )
        loadingModelId == spec.id && finalFile.exists() -> LocalModelItemState(
          spec = spec,
          status = LocalModelStatus.LOADING,
          downloadedBytes = finalFile.length(),
          totalBytes = finalFile.length(),
          progressFraction = 1f,
          isCompatibleWithDevice = compat,
          compatibilityReason = reason,
          localFilePath = finalFile.absolutePath
        )
        finalFile.exists() && isValidGgufHeader(finalFile) -> LocalModelItemState(
          spec = spec,
          status = LocalModelStatus.DOWNLOADED,
          downloadedBytes = finalFile.length(),
          totalBytes = finalFile.length(),
          progressFraction = 1f,
          isCompatibleWithDevice = compat,
          compatibilityReason = reason,
          localFilePath = finalFile.absolutePath
        )
        activeJobs[spec.id]?.isActive == true && prev != null -> prev.copy(
          isCompatibleWithDevice = compat,
          compatibilityReason = reason
        )
        partFile.exists() && partFile.length() > 0L -> {
          val bytes = partFile.length()
          LocalModelItemState(
            spec = spec,
            status = LocalModelStatus.PAUSED,
            downloadedBytes = bytes,
            totalBytes = spec.expectedSizeBytes,
            progressFraction = (bytes.toFloat() / spec.expectedSizeBytes.coerceAtLeast(1L)).coerceIn(0f, 0.99f),
            isCompatibleWithDevice = compat,
            compatibilityReason = reason
          )
        }
        else -> LocalModelItemState(
          spec = spec,
          status = prev?.status?.takeIf { it == LocalModelStatus.ERROR } ?: LocalModelStatus.NOT_DOWNLOADED,
          downloadedBytes = 0L,
          totalBytes = spec.expectedSizeBytes,
          progressFraction = 0f,
          isCompatibleWithDevice = compat,
          compatibilityReason = reason,
          errorMessage = prev?.errorMessage
        )
      }
    }
  }

  private fun evaluateCompatibility(
    spec: LocalModelSpec,
    caps: DeviceCapabilities,
    alreadyDownloaded: Boolean
  ): Pair<Boolean, String> {
    if (!caps.is64BitSupported) {
      return false to "Requires 64-bit Android device (arm64-v8a / x86_64)"
    }
    if (caps.totalRamGb < spec.minRamGb - 0.3f) {
      return false to "Needs ~${spec.minRamGb} GB RAM (device has ${"%.1f".format(caps.totalRamGb)} GB)"
    }
    val requiredGb = spec.expectedSizeBytes / (1024f * 1024f * 1024f)
    if (!alreadyDownloaded && caps.freeStorageGb < requiredGb + 0.35f) {
      return false to "Insufficient storage (${"%.2f".format(caps.freeStorageGb)} GB free, needs ${"%.2f".format(requiredGb)} GB)"
    }
    return true to "Compatible (${"%.1f".format(caps.totalRamGb)} GB RAM · ${"%.1f".format(caps.freeStorageGb)} GB free)"
  }

  fun startOrResumeDownload(modelId: String) {
    val spec = LocalModelCatalog.findById(modelId) ?: return
    if (activeJobs[modelId]?.isActive == true) return

    val finalFile = File(modelsDir, spec.fileName)
    if (finalFile.exists() && isValidGgufHeader(finalFile)) {
      refreshInventory()
      return
    }

    val caps = readDeviceCapabilities()
    val (compat, reason) = evaluateCompatibility(spec, caps, alreadyDownloaded = false)
    if (!compat && caps.freeStorageGb < (spec.expectedSizeBytes / (1024f * 1024f * 1024f))) {
      updateSingleState(modelId) {
        it.copy(status = LocalModelStatus.ERROR, errorMessage = reason)
      }
      return
    }

    val job = scope.launch {
      val partFile = File(modelsDir, "${spec.fileName}.part")
      try {
        var existingBytes = if (partFile.exists()) partFile.length() else 0L
        val reqBuilder = Request.Builder()
          .url(spec.downloadUrl)
          .header("User-Agent", "CUTE-AI-Android/1.0")
        if (existingBytes > 0L) {
          reqBuilder.header("Range", "bytes=$existingBytes-")
        }

        updateSingleState(modelId) {
          it.copy(
            status = LocalModelStatus.DOWNLOADING,
            downloadedBytes = existingBytes,
            errorMessage = null
          )
        }

        httpClient.newCall(reqBuilder.build()).execute().use { resp ->
          if (!resp.isSuccessful && resp.code != 206) {
            if (resp.code == 416) {
              // Range not satisfiable -> restart cleanly
              partFile.delete()
              existingBytes = 0L
            } else {
              throw IllegalStateException("Download failed (HTTP ${resp.code}: ${resp.message})")
            }
          }

          val body = resp.body ?: throw IllegalStateException("Empty download body from model repository.")
          val append = resp.code == 206 && existingBytes > 0L
          if (!append) existingBytes = 0L

          val contentLength = body.contentLength()
          val totalBytes = if (contentLength > 0L) {
            existingBytes + contentLength
          } else {
            spec.expectedSizeBytes
          }

          body.byteStream().use { input ->
            FileOutputStream(partFile, append).use { output ->
              val buffer = ByteArray(64 * 1024)
              var downloaded = existingBytes
              var lastUiUpdateMs = 0L

              while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                output.write(buffer, 0, read)
                downloaded += read

                val now = System.currentTimeMillis()
                if (now - lastUiUpdateMs >= 250L) {
                  lastUiUpdateMs = now
                  val frac = (downloaded.toFloat() / totalBytes.coerceAtLeast(1L)).coerceIn(0f, 1f)
                  updateSingleState(modelId) {
                    it.copy(
                      status = LocalModelStatus.DOWNLOADING,
                      downloadedBytes = downloaded,
                      totalBytes = totalBytes,
                      progressFraction = frac
                    )
                  }
                }
              }
              output.flush()
            }
          }
        }

        // Verify GGUF integrity
        updateSingleState(modelId) {
          it.copy(status = LocalModelStatus.VERIFYING, progressFraction = 1f)
        }

        val sizeOk = partFile.exists() && partFile.length() > 10_000_000L
        val magicOk = isValidGgufHeader(partFile)
        val llamaCheckOk = runCatching { llamaChecker.isGGUF(Uri.fromFile(partFile)) }.getOrDefault(magicOk)

        if (!sizeOk || !magicOk || !llamaCheckOk) {
          partFile.delete()
          throw IllegalStateException("Integrity check failed: downloaded file is not a valid GGUF model.")
        }

        if (finalFile.exists()) finalFile.delete()
        if (!partFile.renameTo(finalFile)) {
          partFile.copyTo(finalFile, overwrite = true)
          partFile.delete()
        }

        updateSingleState(modelId) {
          it.copy(
            status = LocalModelStatus.DOWNLOADED,
            downloadedBytes = finalFile.length(),
            totalBytes = finalFile.length(),
            progressFraction = 1f,
            localFilePath = finalFile.absolutePath,
            errorMessage = null
          )
        }
      } catch (ce: CancellationException) {
        // Paused or cancelled intentionally
        val bytes = if (partFile.exists()) partFile.length() else 0L
        if (bytes > 0L) {
          updateSingleState(modelId) {
            it.copy(
              status = LocalModelStatus.PAUSED,
              downloadedBytes = bytes,
              progressFraction = (bytes.toFloat() / spec.expectedSizeBytes.coerceAtLeast(1L)).coerceIn(0f, 0.99f)
            )
          }
        } else {
          updateSingleState(modelId) {
            it.copy(status = LocalModelStatus.NOT_DOWNLOADED, downloadedBytes = 0L, progressFraction = 0f)
          }
        }
        throw ce
      } catch (t: Throwable) {
        val bytes = if (partFile.exists()) partFile.length() else 0L
        updateSingleState(modelId) {
          it.copy(
            status = LocalModelStatus.ERROR,
            downloadedBytes = bytes,
            errorMessage = t.message ?: "Download error"
          )
        }
      } finally {
        activeJobs.remove(modelId)
      }
    }

    activeJobs[modelId] = job
  }

  fun pauseDownload(modelId: String) {
    activeJobs[modelId]?.cancel()
    activeJobs.remove(modelId)
  }

  fun cancelDownload(modelId: String) {
    activeJobs[modelId]?.cancel()
    activeJobs.remove(modelId)
    val spec = LocalModelCatalog.findById(modelId) ?: return
    File(modelsDir, "${spec.fileName}.part").delete()
    updateSingleState(modelId) {
      it.copy(
        status = LocalModelStatus.NOT_DOWNLOADED,
        downloadedBytes = 0L,
        progressFraction = 0f,
        errorMessage = null
      )
    }
  }

  suspend fun deleteModel(modelId: String) = withContext(Dispatchers.IO) {
    activeJobs[modelId]?.cancel()
    activeJobs.remove(modelId)
    val spec = LocalModelCatalog.findById(modelId) ?: return@withContext
    File(modelsDir, spec.fileName).delete()
    File(modelsDir, "${spec.fileName}.part").delete()
    refreshInventory()
  }

  fun getDownloadedFile(modelId: String): File? {
    val spec = LocalModelCatalog.findById(modelId) ?: return null
    val f = File(modelsDir, spec.fileName)
    return if (f.exists() && isValidGgufHeader(f)) f else null
  }

  fun totalStorageUsedBytes(): Long {
    val files = modelsDir.listFiles() ?: return 0L
    return files.sumOf { it.length() }
  }

  fun isValidGgufHeader(file: File): Boolean {
    if (!file.exists() || file.length() < 4) return false
    return runCatching {
      FileInputStream(file).use { fis ->
        val header = ByteArray(4)
        val read = fis.read(header)
        read == 4 &&
          header[0] == 'G'.code.toByte() &&
          header[1] == 'G'.code.toByte() &&
          header[2] == 'U'.code.toByte() &&
          header[3] == 'F'.code.toByte()
      }
    }.getOrDefault(false)
  }

  private fun updateSingleState(modelId: String, transform: (LocalModelItemState) -> LocalModelItemState) {
    _modelStates.value = _modelStates.value.map {
      if (it.spec.id == modelId) transform(it) else it
    }
  }
}
