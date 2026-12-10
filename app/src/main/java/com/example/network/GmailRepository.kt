package com.example.network

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import com.example.security.KeystoreVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.TimeUnit

data class GmailMessageItem(
  val id: String,
  val threadId: String,
  val subject: String,
  val from: String,
  val date: String,
  val snippet: String,
  val bodyText: String,
  val isUnread: Boolean
)

class GmailRepository(
  private val context: Context,
  private val vault: KeystoreVault
) {
  private val client = OkHttpClient.Builder()
    .connectTimeout(20, TimeUnit.SECONDS)
    .readTimeout(25, TimeUnit.SECONDS)
    .build()

  private var pendingCodeVerifier: String? = null
  private var pendingClientId: String? = null

  fun isConnected(): Boolean = !vault.getGmailAccessToken().isNullOrBlank()
  fun connectedEmail(): String = vault.getGmailEmail()

  fun launchOAuthConsent(clientId: String): Result<Unit> {
    val cleanClientId = clientId.trim()
    if (cleanClientId.isBlank()) {
      return Result.failure(
        IllegalArgumentException("Enter your Google OAuth 2.0 Android/Installed Client ID first (no password is ever entered in CUTE AI).")
      )
    }

    val verifierBytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
    val codeVerifier = Base64.encodeToString(verifierBytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    val digest = MessageDigest.getInstance("SHA-256").digest(codeVerifier.toByteArray(StandardCharsets.US_ASCII))
    val codeChallenge = Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)

    pendingCodeVerifier = codeVerifier
    pendingClientId = cleanClientId

    val authUri = Uri.parse("https://accounts.google.com/o/oauth2/v2/auth").buildUpon()
      .appendQueryParameter("client_id", cleanClientId)
      .appendQueryParameter("redirect_uri", REDIRECT_URI)
      .appendQueryParameter("response_type", "code")
      .appendQueryParameter("scope", GMAIL_SCOPES)
      .appendQueryParameter("code_challenge", codeChallenge)
      .appendQueryParameter("code_challenge_method", "S256")
      .appendQueryParameter("access_type", "offline")
      .appendQueryParameter("prompt", "consent")
      .build()

    return runCatching {
      val intent = Intent(Intent.ACTION_VIEW, authUri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
    }
  }

  suspend fun handleOAuthRedirect(uri: Uri, fallbackClientId: String): Result<String> =
    withContext(Dispatchers.IO) {
      val error = uri.getQueryParameter("error")
      if (!error.isNullOrBlank()) {
        return@withContext Result.failure(IllegalStateException("Google OAuth declined: $error"))
      }
      val code = uri.getQueryParameter("code")
        ?: return@withContext Result.failure(IllegalStateException("Missing OAuth authorization code."))
      val verifier = pendingCodeVerifier
        ?: return@withContext Result.failure(IllegalStateException("OAuth session expired. Please tap Connect Gmail again."))
      val clientId = (pendingClientId ?: fallbackClientId).trim()

      val form = FormBody.Builder()
        .add("code", code)
        .add("client_id", clientId)
        .add("redirect_uri", REDIRECT_URI)
        .add("grant_type", "authorization_code")
        .add("code_verifier", verifier)
        .build()

      val req = Request.Builder()
        .url("https://oauth2.googleapis.com/token")
        .post(form)
        .build()

      client.newCall(req).execute().use { resp ->
        val raw = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          return@withContext Result.failure(IllegalStateException("Token exchange failed: ${raw.take(200)}"))
        }
        val json = JSONObject(raw)
        val accessToken = json.optString("access_token")
        val refreshToken = json.optString("refresh_token").takeIf { it.isNotBlank() }
        val expiresIn = json.optLong("expires_in", 3600L)
        if (accessToken.isBlank()) {
          return@withContext Result.failure(IllegalStateException("OAuth did not return an access token."))
        }
        val email = fetchUserProfileEmail(accessToken)
        vault.saveGmailTokens(
          accessToken = accessToken,
          refreshToken = refreshToken,
          expiresAtMs = System.currentTimeMillis() + expiresIn * 1000L,
          userEmail = email
        )
        pendingCodeVerifier = null
        Result.success(email.ifBlank { "Connected" })
      }
    }

  private fun fetchUserProfileEmail(accessToken: String): String {
    return runCatching {
      val req = Request.Builder()
        .url("https://gmail.googleapis.com/gmail/v1/users/me/profile")
        .addHeader("Authorization", "Bearer $accessToken")
        .build()
      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) "" else JSONObject(resp.body?.string().orEmpty()).optString("emailAddress")
      }
    }.getOrDefault("")
  }

  private suspend fun validAccessToken(clientId: String): String? = withContext(Dispatchers.IO) {
    val token = vault.getGmailAccessToken() ?: return@withContext null
    if (System.currentTimeMillis() < vault.getGmailExpiresAt() - 60_000L) {
      return@withContext token
    }
    val refresh = vault.getGmailRefreshToken() ?: return@withContext token
    if (clientId.isBlank()) return@withContext token

    val form = FormBody.Builder()
      .add("client_id", clientId.trim())
      .add("grant_type", "refresh_token")
      .add("refresh_token", refresh)
      .build()
    val req = Request.Builder().url("https://oauth2.googleapis.com/token").post(form).build()
    runCatching {
      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return@use token
        val json = JSONObject(resp.body?.string().orEmpty())
        val newAccess = json.optString("access_token").takeIf { it.isNotBlank() } ?: return@use token
        val expiresIn = json.optLong("expires_in", 3600L)
        vault.saveGmailTokens(newAccess, null, System.currentTimeMillis() + expiresIn * 1000L, vault.getGmailEmail())
        newAccess
      }
    }.getOrDefault(token)
  }

  suspend fun fetchInbox(clientId: String, searchQuery: String = ""): Result<List<GmailMessageItem>> =
    withContext(Dispatchers.IO) {
      val token = validAccessToken(clientId)
        ?: return@withContext Result.failure(IllegalStateException("Gmail is not connected."))

      val qParam = if (searchQuery.isNotBlank()) {
        "&q=${Uri.encode(searchQuery.trim())}"
      } else ""
      val listReq = Request.Builder()
        .url("https://gmail.googleapis.com/gmail/v1/users/me/messages?maxResults=15$qParam")
        .addHeader("Authorization", "Bearer $token")
        .build()

      try {
        client.newCall(listReq).execute().use { resp ->
          val raw = resp.body?.string().orEmpty()
          if (!resp.isSuccessful) {
            return@withContext Result.failure(IllegalStateException("Gmail API error (${resp.code}): ${raw.take(180)}"))
          }
          val msgRefs = JSONObject(raw).optJSONArray("messages") ?: JSONArray()
          val items = mutableListOf<GmailMessageItem>()
          for (i in 0 until minOf(msgRefs.length(), 15)) {
            val id = msgRefs.optJSONObject(i)?.optString("id") ?: continue
            fetchSingleMessage(token, id)?.let { items += it }
          }
          Result.success(items)
        }
      } catch (t: Throwable) {
        Result.failure(t)
      }
    }

  private fun fetchSingleMessage(token: String, messageId: String): GmailMessageItem? {
    val req = Request.Builder()
      .url("https://gmail.googleapis.com/gmail/v1/users/me/messages/$messageId?format=full")
      .addHeader("Authorization", "Bearer $token")
      .build()
    return runCatching {
      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return@use null
        val json = JSONObject(resp.body?.string().orEmpty())
        val threadId = json.optString("threadId")
        val snippet = json.optString("snippet")
        val labels = json.optJSONArray("labelIds") ?: JSONArray()
        var unread = false
        for (i in 0 until labels.length()) {
          if (labels.optString(i) == "UNREAD") unread = true
        }
        val payload = json.optJSONObject("payload")
        val headers = payload?.optJSONArray("headers") ?: JSONArray()
        var subject = "(No subject)"
        var from = "Unknown sender"
        var date = ""
        for (i in 0 until headers.length()) {
          val h = headers.optJSONObject(i) ?: continue
          when (h.optString("name").lowercase()) {
            "subject" -> subject = h.optString("value").ifBlank { "(No subject)" }
            "from" -> from = h.optString("value")
            "date" -> date = h.optString("value").take(22)
          }
        }
        val bodyText = extractPlainBody(payload).ifBlank { snippet }
        GmailMessageItem(messageId, threadId, subject, from, date, snippet, bodyText, unread)
      }
    }.getOrNull()
  }

  private fun extractPlainBody(payload: JSONObject?): String {
    if (payload == null) return ""
    val mimeType = payload.optString("mimeType")
    val bodyData = payload.optJSONObject("body")?.optString("data").orEmpty()
    if (mimeType == "text/plain" && bodyData.isNotBlank()) {
      return decodeBase64Url(bodyData)
    }
    val parts = payload.optJSONArray("parts")
    if (parts != null) {
      for (i in 0 until parts.length()) {
        val nested = extractPlainBody(parts.optJSONObject(i))
        if (nested.isNotBlank()) return nested
      }
    }
    return if (bodyData.isNotBlank()) decodeBase64Url(bodyData) else ""
  }

  private fun decodeBase64Url(encoded: String): String {
    return runCatching {
      val bytes = Base64.decode(encoded, Base64.URL_SAFE or Base64.NO_WRAP)
      String(bytes, StandardCharsets.UTF_8)
    }.getOrDefault("")
  }

  suspend fun createDraft(clientId: String, to: String, subject: String, body: String): Result<String> =
    withContext(Dispatchers.IO) {
      val token = validAccessToken(clientId)
        ?: return@withContext Result.failure(IllegalStateException("Gmail is not connected."))
      val rawMime = encodeMimeEmail(to, subject, body)
      val payload = JSONObject().put("message", JSONObject().put("raw", rawMime))
      val req = Request.Builder()
        .url("https://gmail.googleapis.com/gmail/v1/users/me/drafts")
        .addHeader("Authorization", "Bearer $token")
        .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
        .build()
      client.newCall(req).execute().use { resp ->
        if (resp.isSuccessful) Result.success("Draft saved to Gmail.")
        else Result.failure(IllegalStateException("Failed to create draft (${resp.code})"))
      }
    }

  suspend fun sendMessage(
    clientId: String,
    to: String,
    subject: String,
    body: String,
    threadId: String? = null
  ): Result<String> = withContext(Dispatchers.IO) {
    val token = validAccessToken(clientId)
      ?: return@withContext Result.failure(IllegalStateException("Gmail is not connected."))
    val rawMime = encodeMimeEmail(to, subject, body)
    val payload = JSONObject().apply {
      put("raw", rawMime)
      if (!threadId.isNullOrBlank()) put("threadId", threadId)
    }
    val req = Request.Builder()
      .url("https://gmail.googleapis.com/gmail/v1/users/me/messages/send")
      .addHeader("Authorization", "Bearer $token")
      .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
      .build()
    client.newCall(req).execute().use { resp ->
      if (resp.isSuccessful) Result.success("Email sent successfully.")
      else Result.failure(IllegalStateException("Failed to send email (${resp.code})"))
    }
  }

  suspend fun archiveMessage(clientId: String, messageId: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      val token = validAccessToken(clientId)
        ?: return@withContext Result.failure(IllegalStateException("Gmail is not connected."))
      val payload = JSONObject().put("removeLabelIds", JSONArray().put("INBOX"))
      val req = Request.Builder()
        .url("https://gmail.googleapis.com/gmail/v1/users/me/messages/$messageId/modify")
        .addHeader("Authorization", "Bearer $token")
        .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
        .build()
      client.newCall(req).execute().use { resp ->
        if (resp.isSuccessful) Result.success(Unit)
        else Result.failure(IllegalStateException("Failed to archive message (${resp.code})"))
      }
    }

  suspend fun disconnect() = withContext(Dispatchers.IO) {
    val token = vault.getGmailAccessToken()
    if (!token.isNullOrBlank()) {
      runCatching {
        val req = Request.Builder()
          .url("https://oauth2.googleapis.com/revoke?token=$token")
          .post("".toRequestBody(null))
          .build()
        client.newCall(req).execute().close()
      }
    }
    vault.clearGmailTokens()
  }

  private fun encodeMimeEmail(to: String, subject: String, body: String): String {
    val mime = "To: $to\r\nSubject: $subject\r\nContent-Type: text/plain; charset=\"UTF-8\"\r\n\r\n$body"
    return Base64.encodeToString(
      mime.toByteArray(StandardCharsets.UTF_8),
      Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
    )
  }

  companion object {
    const val REDIRECT_URI = "com.aistudio.cuteai.vrmxkp:/oauth2redirect"
    private const val GMAIL_SCOPES =
      "https://www.googleapis.com/auth/gmail.readonly https://www.googleapis.com/auth/gmail.compose https://www.googleapis.com/auth/gmail.modify openid email"
  }
}
