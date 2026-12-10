package com.example.assistant

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings

data class DefaultAssistantStatus(
  val isCuteDefault: Boolean,
  val currentAssistantComponent: String,
  val supportsRoleManager: Boolean,
  val statusMessage: String
)

object DefaultAssistantHelper {

  fun inspectStatus(context: Context): DefaultAssistantStatus {
    val roleHeld = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val rm = context.getSystemService(RoleManager::class.java)
      rm != null && rm.isRoleAvailable(RoleManager.ROLE_ASSISTANT) && rm.isRoleHeld(RoleManager.ROLE_ASSISTANT)
    } else false

    val secureAssistant = runCatching {
      Settings.Secure.getString(context.contentResolver, "assistant").orEmpty()
    }.getOrDefault("")

    val isDefault = roleHeld || secureAssistant.contains(context.packageName, ignoreCase = true)
    val supportsRole = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && runCatching {
      val rm = context.getSystemService(RoleManager::class.java)
      rm != null && rm.isRoleAvailable(RoleManager.ROLE_ASSISTANT)
    }.getOrDefault(false)

    val statusText = when {
      isDefault -> "CUTE AI is currently set as your device's Default Digital Assistant."
      secureAssistant.isNotBlank() -> "Current system assistant: ${secureAssistant.substringBefore("/")}"
      else -> "No default digital assistant role held yet. Tap below to set CUTE AI."
    }

    return DefaultAssistantStatus(
      isCuteDefault = isDefault,
      currentAssistantComponent = secureAssistant,
      supportsRoleManager = supportsRole,
      statusMessage = statusText
    )
  }

  fun createRequestRoleOrSettingsIntent(context: Context): Intent {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val rm = context.getSystemService(RoleManager::class.java)
      if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_ASSISTANT) && !rm.isRoleHeld(RoleManager.ROLE_ASSISTANT)) {
        return rm.createRequestRoleIntent(RoleManager.ROLE_ASSISTANT)
      }
    }
    return Intent(Settings.ACTION_VOICE_INPUT_SETTINGS).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
  }

  fun openSystemAssistantSettings(context: Context): Result<String> {
    return runCatching {
      val intent = Intent(Settings.ACTION_VOICE_INPUT_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
      "Opened Android Default Digital Assistant settings."
    }.recoverCatching {
      val fallback = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(fallback)
      "Opened Default Apps settings."
    }
  }
}
