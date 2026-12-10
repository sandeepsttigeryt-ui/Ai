package com.example.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.model.AiProviderType
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class KeystoreVault(context: Context) {

  private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private fun getOrCreateAesKey(): SecretKey {
    val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
    if (existing != null) return existing

    val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
    val spec = KeyGenParameterSpec.Builder(
      KEY_ALIAS,
      KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
    )
      .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
      .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
      .setKeySize(256)
      .build()
    generator.init(spec)
    return generator.generateKey()
  }

  fun putSecret(key: String, value: String) {
    if (value.isBlank()) {
      removeSecret(key)
      return
    }
    try {
      val cipher = Cipher.getInstance(TRANSFORMATION)
      cipher.init(Cipher.ENCRYPT_MODE, getOrCreateAesKey())
      val iv = cipher.iv
      val encrypted = cipher.doFinal(value.toByteArray(StandardCharsets.UTF_8))
      val payload = Base64.encodeToString(iv, Base64.NO_WRAP) + ":" +
        Base64.encodeToString(encrypted, Base64.NO_WRAP)
      prefs.edit().putString(key, payload).apply()
    } catch (_: Throwable) {
      // If Keystore is unavailable in a test JVM environment, avoid silent plaintext leaks on device
      // by only storing nothing if encryption fails, except explicit fallback isn't used on device.
    }
  }

  fun getSecret(key: String): String? {
    val stored = prefs.getString(key, null) ?: return null
    val parts = stored.split(":")
    if (parts.size != 2) return null
    return try {
      val iv = Base64.decode(parts[0], Base64.NO_WRAP)
      val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
      val cipher = Cipher.getInstance(TRANSFORMATION)
      cipher.init(Cipher.DECRYPT_MODE, getOrCreateAesKey(), GCMParameterSpec(128, iv))
      String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
    } catch (_: Throwable) {
      null
    }
  }

  fun removeSecret(key: String) {
    prefs.edit().remove(key).apply()
  }

  fun clearAll() {
    prefs.edit().clear().apply()
  }

  fun saveProviderApiKey(provider: AiProviderType, apiKey: String) {
    putSecret("api_key_${provider.id}", apiKey.trim())
  }

  fun getProviderApiKey(provider: AiProviderType): String? =
    getSecret("api_key_${provider.id}")

  fun removeProviderApiKey(provider: AiProviderType) {
    removeSecret("api_key_${provider.id}")
  }

  fun hasProviderApiKey(provider: AiProviderType): Boolean =
    !getProviderApiKey(provider).isNullOrBlank()

  fun getMaskedProviderKey(provider: AiProviderType): String {
    val key = getProviderApiKey(provider) ?: return ""
    return maskKey(key)
  }

  fun saveGmailTokens(
    accessToken: String,
    refreshToken: String?,
    expiresAtMs: Long,
    userEmail: String?
  ) {
    putSecret("gmail_access_token", accessToken)
    if (!refreshToken.isNullOrBlank()) {
      putSecret("gmail_refresh_token", refreshToken)
    }
    prefs.edit()
      .putLong("gmail_expires_at", expiresAtMs)
      .putString("gmail_user_email", userEmail ?: "")
      .apply()
  }

  fun getGmailAccessToken(): String? = getSecret("gmail_access_token")
  fun getGmailRefreshToken(): String? = getSecret("gmail_refresh_token")
  fun getGmailExpiresAt(): Long = prefs.getLong("gmail_expires_at", 0L)
  fun getGmailEmail(): String = prefs.getString("gmail_user_email", "") ?: ""

  fun clearGmailTokens() {
    removeSecret("gmail_access_token")
    removeSecret("gmail_refresh_token")
    prefs.edit()
      .remove("gmail_expires_at")
      .remove("gmail_user_email")
      .apply()
  }

  companion object {
    private const val PREFS_NAME = "cute_ai_keystore_vault"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "cute_ai_master_aes_gcm_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    fun maskKey(raw: String): String {
      val trimmed = raw.trim()
      if (trimmed.length <= 8) return "••••••••"
      return "${trimmed.take(4)}••••${trimmed.takeLast(4)}"
    }
  }
}
