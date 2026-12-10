package com.example.phone

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ContactEntry(
  val name: String,
  val phoneNumber: String
)

enum class VolumeAction {
  UP, DOWN, MUTE, UNMUTE, MAX, SET_PERCENT
}

enum class MediaAction {
  PLAY_PAUSE, PLAY, PAUSE, NEXT, PREVIOUS
}

sealed class ParsedAssistantIntent {
  data class OpenApp(val appName: String) : ParsedAssistantIntent()
  data class OpenSettings(val section: String) : ParsedAssistantIntent()
  data class SetAlarm(val hour: Int, val minute: Int, val label: String) : ParsedAssistantIntent()
  data object OpenCamera : ParsedAssistantIntent()
  data object OpenGallery : ParsedAssistantIntent()
  data class ToggleFlashlight(val enable: Boolean) : ParsedAssistantIntent()
  data class AdjustVolume(val action: VolumeAction, val percent: Int = 50) : ParsedAssistantIntent()
  data class ControlMedia(val action: MediaAction) : ParsedAssistantIntent()
  data object TellTime : ParsedAssistantIntent()
  data object TellDate : ParsedAssistantIntent()
  data class AddReminder(val title: String) : ParsedAssistantIntent()
  data class OpenWebsite(val url: String) : ParsedAssistantIntent()
  data class VideoSearch(val query: String) : ParsedAssistantIntent()
  data class WebSearch(val query: String) : ParsedAssistantIntent()
  data class CallContact(val query: String) : ParsedAssistantIntent()
  data object None : ParsedAssistantIntent()
}

class PhoneAssistantActions(private val context: Context) {

  fun parseVoiceOrTextIntent(rawInput: String): ParsedAssistantIntent = parseCommand(rawInput)

  companion object {
    private val KNOWN_HINDI_APP_ALIASES = mapOf(
      "यूट्यूब" to "youtube",
      "यू ट्यूब" to "youtube",
      "क्रोम" to "chrome",
      "व्हाट्सएप" to "whatsapp",
      "व्हाट्सऐप" to "whatsapp",
      "वाट्सएप" to "whatsapp",
      "मैप्स" to "maps",
      "गूगल मैप्स" to "maps",
      "जीमेल" to "gmail",
      "स्पॉटीफाई" to "spotify",
      "इंस्टाग्राम" to "instagram",
      "फोटो" to "photos",
      "फोटोज" to "photos",
      "सेटिंग्स" to "settings",
      "सेटिंग" to "settings"
    )

    fun parseCommand(rawInput: String): ParsedAssistantIntent {
      val text = rawInput.trim().trimEnd('।', '.', '?', '!', ' ')
      if (text.isBlank()) return ParsedAssistantIntent.None
      val lower = text.lowercase(Locale.getDefault())

      // 1. Flashlight / Torch (English, Hindi, Hinglish)
      val mentionsTorch = lower.contains("flashlight") || lower.contains("torch") ||
        lower.contains("flash light") || lower.contains("टॉर्च") || lower.contains("फ्लैशलाइट") ||
        lower.contains("फ्लैश लाइट") || Regex("\\bflash\\b").containsMatchIn(lower)
      if (mentionsTorch) {
        val turnOff = lower.contains("off") || lower.contains("बंद") || lower.contains("बुझा") ||
          lower.contains("band") || lower.contains("disable") || lower.contains("stop")
        val turnOn = lower.contains("on") || lower.contains("चालू") || lower.contains("जला") ||
          lower.contains("ऑन") || lower.contains("chalu") || lower.contains("jala") || lower.contains("enable")
        if (turnOff) return ParsedAssistantIntent.ToggleFlashlight(false)
        if (turnOn) return ParsedAssistantIntent.ToggleFlashlight(true)
      }

      // 2. Camera (English, Hindi, Hinglish)
      if (lower.contains("open camera") || lower == "camera" || lower.contains("take a photo") ||
        lower.contains("कैमरा खोल") || lower == "कैमरा" || lower.contains("camera khol") ||
        lower.contains("फोटो खींच") || lower.contains("photo khinch")
      ) {
        return ParsedAssistantIntent.OpenCamera
      }

      // 3. Gallery / Photos (English, Hindi, Hinglish)
      if (lower.contains("open gallery") || lower.contains("open my gallery") || lower.contains("open photos") ||
        lower.contains("गैलरी खोल") || lower == "गैलरी" || lower.contains("gallery khol") ||
        lower.contains("मेरी गैलरी") || lower.contains("फोटो दिखा")
      ) {
        return ParsedAssistantIntent.OpenGallery
      }

      // 4. Settings sections (English, Hindi, Hinglish)
      if (lower.contains("bluetooth settings") || lower.contains("open bluetooth") || lower.contains("ब्लूटूथ सेटिंग")) {
        return ParsedAssistantIntent.OpenSettings("bluetooth")
      }
      if (lower.contains("wifi settings") || lower.contains("wi-fi settings") || lower.contains("वाईफाई सेटिंग") || lower.contains("वाई-फाई सेटिंग")) {
        return ParsedAssistantIntent.OpenSettings("wifi")
      }
      if (lower.contains("display settings") || lower.contains("डिस्प्ले सेटिंग")) {
        return ParsedAssistantIntent.OpenSettings("display")
      }
      if (lower.contains("sound settings") || lower.contains("volume settings") || lower.contains("साउंड सेटिंग")) {
        return ParsedAssistantIntent.OpenSettings("sound")
      }
      if (lower.contains("open settings") || lower.contains("सेटिंग्स खोल") || lower.contains("सेटिंग खोल") || lower.contains("settings khol")) {
        return ParsedAssistantIntent.OpenSettings("main")
      }

      // 5. Volume Controls (English, Hindi, Hinglish)
      val volPctMatch = Regex("(?:volume|awaz|आवाज़|आवाज)\\s*(?:to|at|set)?\\s*(\\d{1,3})\\s*%?", RegexOption.IGNORE_CASE).find(text)
      if (volPctMatch != null && (lower.contains("set") || lower.contains("volume") || lower.contains("आवा") || lower.contains("karo"))) {
        val pct = (volPctMatch.groupValues[1].toIntOrNull() ?: 50).coerceIn(0, 100)
        return ParsedAssistantIntent.AdjustVolume(VolumeAction.SET_PERCENT, pct)
      }
      if (lower.contains("unmute") || lower.contains("अनम्यूट")) {
        return ParsedAssistantIntent.AdjustVolume(VolumeAction.UNMUTE)
      }
      if (lower.contains("mute") || lower.contains("म्यूट")) {
        return ParsedAssistantIntent.AdjustVolume(VolumeAction.MUTE)
      }
      if (lower.contains("volume up") || lower.contains("increase volume") || lower.contains("louder") ||
        lower.contains("आवाज़ बढ़ा") || lower.contains("आवाज बढ़ा") || lower.contains("awaz badha") ||
        lower.contains("volume badha")
      ) {
        return ParsedAssistantIntent.AdjustVolume(VolumeAction.UP)
      }
      if (lower.contains("volume down") || lower.contains("decrease volume") || lower.contains("lower volume") ||
        lower.contains("आवाज़ कम") || lower.contains("आवाज कम") || lower.contains("awaz kam") ||
        lower.contains("volume kam")
      ) {
        return ParsedAssistantIntent.AdjustVolume(VolumeAction.DOWN)
      }
      if (lower.contains("max volume") || lower.contains("full volume") || lower.contains("फुल वॉल्यूम")) {
        return ParsedAssistantIntent.AdjustVolume(VolumeAction.MAX)
      }

      // 6. Media Playback Controls
      if (lower.contains("next song") || lower.contains("next track") || lower.contains("अगला गाना") || lower.contains("agla gana")) {
        return ParsedAssistantIntent.ControlMedia(MediaAction.NEXT)
      }
      if (lower.contains("previous song") || lower.contains("previous track") || lower.contains("पिछला गाना") || lower.contains("pichhla gana")) {
        return ParsedAssistantIntent.ControlMedia(MediaAction.PREVIOUS)
      }
      if (lower.contains("pause music") || lower.contains("pause song") || lower.contains("गाना रोको") || lower.contains("म्यूजिक रोको")) {
        return ParsedAssistantIntent.ControlMedia(MediaAction.PAUSE)
      }
      if (lower.contains("play music") || lower.contains("resume music") || lower.contains("गाना चलाओ") || lower.contains("म्यूजिक चलाओ")) {
        return ParsedAssistantIntent.ControlMedia(MediaAction.PLAY)
      }

      // 7. Alarm (English, Hindi Devanagari, Hinglish)
      val alarmEn = Regex("(?:set\\s+(?:an\\s+)?alarm\\s+(?:for|at)\\s+)(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?", RegexOption.IGNORE_CASE)
        .find(text)
      if (alarmEn != null) {
        var hour = alarmEn.groupValues[1].toIntOrNull() ?: 7
        val minute = alarmEn.groupValues[2].toIntOrNull() ?: 0
        val amPm = alarmEn.groupValues[3].lowercase()
        if (amPm == "pm" && hour in 1..11) hour += 12
        if (amPm == "am" && hour == 12) hour = 0
        return ParsedAssistantIntent.SetAlarm(hour.coerceIn(0, 23), minute.coerceIn(0, 59), "CUTE AI Alarm")
      }

      val isHindiAlarm = lower.contains("अलार्म") || lower.contains("alarm")
      if (isHindiAlarm) {
        val hiTime = Regex("(सुबह|शाम|दोपहर|रात|subah|shaam|sham|dopahar|raat|am|pm)?\\s*(\\d{1,2})(?::(\\d{2}))?\\s*(?:बजे|baje)?\\s*(am|pm)?", RegexOption.IGNORE_CASE)
          .find(text)
        if (hiTime != null && hiTime.groupValues[2].isNotBlank()) {
          var hour = hiTime.groupValues[2].toIntOrNull() ?: 7
          val minute = hiTime.groupValues[3].toIntOrNull() ?: 0
          val period = (hiTime.groupValues[1] + " " + hiTime.groupValues[4]).lowercase()
          val isPm = period.contains("pm") || period.contains("शाम") || period.contains("shaam") ||
            period.contains("sham") || period.contains("रात") || period.contains("raat") || period.contains("दोपहर") || period.contains("dopahar")
          val isAm = period.contains("am") || period.contains("सुबह") || period.contains("subah")
          if (isPm && hour in 1..11) hour += 12
          if (isAm && hour == 12) hour = 0
          return ParsedAssistantIntent.SetAlarm(hour.coerceIn(0, 23), minute.coerceIn(0, 59), "CUTE AI Alarm")
        }
      }

      // 8. Local Offline Reminders (English / Hindi / Hinglish)
      if (lower.startsWith("remind me to ")) {
        val task = text.substring(13).trim()
        if (task.isNotBlank()) return ParsedAssistantIntent.AddReminder(task)
      }
      if (lower.startsWith("मुझे याद दिलाओ ") || lower.startsWith("याद दिलाओ ")) {
        val task = text.replace(Regex("^(मुझे\\s+)?याद\\s+दिलाओ\\s*(कि\\s+)?"), "").trim()
        if (task.isNotBlank()) return ParsedAssistantIntent.AddReminder(task)
      }
      if (lower.startsWith("yaad dilao ") || lower.startsWith("mujhe yaad dilao ")) {
        val task = text.replace(Regex("^(mujhe\\s+)?yaad\\s+dilao\\s*(ki\\s+)?", RegexOption.IGNORE_CASE), "").trim()
        if (task.isNotBlank()) return ParsedAssistantIntent.AddReminder(task)
      }

      // 9. Time & Date (offline)
      if (lower.contains("what time is it") || lower.contains("current time") || lower == "time" ||
        lower.contains("समय क्या") || lower.contains("कितने बजे") || lower.contains("टाइम क्या") ||
        lower.contains("kitne baje") || lower.contains("time kya")
      ) {
        return ParsedAssistantIntent.TellTime
      }
      if (lower.contains("what is the date") || lower.contains("today's date") ||
        lower.contains("what day is today") || lower.contains("what day is it") ||
        lower.contains("आज की तारीख") || lower.contains("कौन सा दिन") || lower.contains("aaj ki tarikh")
      ) {
        return ParsedAssistantIntent.TellDate
      }

      // 10. Search / Website / Calls
      if (lower.startsWith("search videos") || (lower.startsWith("search for") && (lower.contains("tutorial") || lower.contains("video")))) {
        val q = text.replace(Regex("^(search\\s+(?:for\\s+)?(?:videos\\s+(?:about|for)\\s+)?)", RegexOption.IGNORE_CASE), "").trim()
        if (q.isNotBlank()) return ParsedAssistantIntent.VideoSearch(q)
      }

      if (lower.startsWith("search ") || lower.startsWith("find information about ") || lower.startsWith("look up ")) {
        val q = text
          .replace(Regex("^(search\\s+(?:for\\s+)?|find\\s+information\\s+about\\s+|look\\s+up\\s+)", RegexOption.IGNORE_CASE), "")
          .trim()
        if (q.isNotBlank()) return ParsedAssistantIntent.WebSearch(q)
      }

      if (lower.startsWith("open website ") || lower.startsWith("go to ")) {
        val target = text.replace(Regex("^(open\\s+website\\s+|go\\s+to\\s+)", RegexOption.IGNORE_CASE), "").trim()
        if (target.contains(".")) return ParsedAssistantIntent.OpenWebsite(target)
      }

      if (lower.startsWith("call ")) {
        val target = text.removeRange(0, 5).trim()
        if (target.isNotBlank()) return ParsedAssistantIntent.CallContact(target)
      }
      val hindiCall = Regex("^(.+?)\\s*(?:को\\s+कॉल\\s+करो|को\\s+फोन\\s+करो|ko\\s+call\\s+karo)$", RegexOption.IGNORE_CASE).find(text)
      if (hindiCall != null) {
        val target = hindiCall.groupValues[1].trim()
        if (target.isNotBlank()) return ParsedAssistantIntent.CallContact(target)
      }

      // 11. Open App (English / Hindi / Hinglish)
      if (lower.startsWith("open ")) {
        val app = text.substring(5).trim()
        if (app.isNotBlank()) return ParsedAssistantIntent.OpenApp(mapAppAlias(app))
      }
      val hindiOpen = Regex("^(.+?)\\s*(?:ऐप\\s+)?(?:खोलो|खोल\\s+दो|kholo|khol\\s+do)$", RegexOption.IGNORE_CASE).find(text)
      if (hindiOpen != null) {
        val rawApp = hindiOpen.groupValues[1]
          .replace(Regex("^(?:मेरे\\s+फोन\\s+का|मेरा|मेरी|mera|meri)\\s*", RegexOption.IGNORE_CASE), "")
          .trim()
        if (rawApp.isNotBlank()) {
          val mapped = mapAppAlias(rawApp)
          return when (mapped.lowercase()) {
            "camera", "कैमरा" -> ParsedAssistantIntent.OpenCamera
            "gallery", "गैलरी", "photos" -> ParsedAssistantIntent.OpenGallery
            "settings", "सेटिंग्स", "सेटिंग" -> ParsedAssistantIntent.OpenSettings("main")
            else -> ParsedAssistantIntent.OpenApp(mapped)
          }
        }
      }

      return ParsedAssistantIntent.None
    }

    private fun mapAppAlias(raw: String): String {
      val clean = raw.trim().lowercase(Locale.getDefault())
      return KNOWN_HINDI_APP_ALIASES[clean] ?: raw.trim()
    }
  }

  fun toggleFlashlight(enable: Boolean): Result<String> {
    return runCatching {
      val camManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
      val torchCameraId = camManager.cameraIdList.firstOrNull { id ->
        val chars = camManager.getCameraCharacteristics(id)
        chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
      } ?: throw IllegalStateException("No camera flash hardware is available on this device.")

      camManager.setTorchMode(torchCameraId, enable)
      if (enable) "Flashlight turned ON." else "Flashlight turned OFF."
    }
  }

  fun adjustVolume(action: VolumeAction, percent: Int = 50): Result<String> {
    return runCatching {
      val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
      val stream = AudioManager.STREAM_MUSIC
      val max = audio.getStreamMaxVolume(stream).coerceAtLeast(1)
      val current = audio.getStreamVolume(stream)

      when (action) {
        VolumeAction.UP -> {
          audio.adjustStreamVolume(stream, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
          "Media volume increased."
        }
        VolumeAction.DOWN -> {
          audio.adjustStreamVolume(stream, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
          "Media volume decreased."
        }
        VolumeAction.MUTE -> {
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            audio.adjustStreamVolume(stream, AudioManager.ADJUST_MUTE, AudioManager.FLAG_SHOW_UI)
          } else {
            audio.setStreamVolume(stream, 0, AudioManager.FLAG_SHOW_UI)
          }
          "Media volume muted."
        }
        VolumeAction.UNMUTE -> {
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            audio.adjustStreamVolume(stream, AudioManager.ADJUST_UNMUTE, AudioManager.FLAG_SHOW_UI)
          } else if (current == 0) {
            audio.setStreamVolume(stream, (max / 3).coerceAtLeast(1), AudioManager.FLAG_SHOW_UI)
          }
          "Media volume unmuted."
        }
        VolumeAction.MAX -> {
          audio.setStreamVolume(stream, max, AudioManager.FLAG_SHOW_UI)
          "Media volume set to maximum (100%)."
        }
        VolumeAction.SET_PERCENT -> {
          val target = ((percent.coerceIn(0, 100) / 100f) * max).toInt().coerceIn(0, max)
          audio.setStreamVolume(stream, target, AudioManager.FLAG_SHOW_UI)
          "Media volume set to $percent%."
        }
      }
    }
  }

  fun controlMediaPlayback(action: MediaAction): Result<String> {
    return runCatching {
      val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
      val keyCode = when (action) {
        MediaAction.PLAY_PAUSE -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
        MediaAction.PLAY -> KeyEvent.KEYCODE_MEDIA_PLAY
        MediaAction.PAUSE -> KeyEvent.KEYCODE_MEDIA_PAUSE
        MediaAction.NEXT -> KeyEvent.KEYCODE_MEDIA_NEXT
        MediaAction.PREVIOUS -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
      }
      audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
      audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
      when (action) {
        MediaAction.PLAY -> "Sent play media command."
        MediaAction.PAUSE -> "Sent pause media command."
        MediaAction.PLAY_PAUSE -> "Toggled media playback."
        MediaAction.NEXT -> "Skipped to next track."
        MediaAction.PREVIOUS -> "Returned to previous track."
      }
    }
  }

  fun getFormattedTime(): String {
    val now = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
    return "The current device time is $now."
  }

  fun getFormattedDate(): String {
    val date = SimpleDateFormat("EEEE, MMM d, yyyy", Locale.getDefault()).format(Date())
    return "Today is $date."
  }

  fun openAppByName(appName: String): Result<String> {
    val clean = appName.trim().lowercase(Locale.getDefault())
    val knownPackages = mapOf(
      "youtube" to "com.google.android.youtube",
      "chrome" to "com.android.chrome",
      "gmail" to "com.google.android.gm",
      "maps" to "com.google.android.apps.maps",
      "google maps" to "com.google.android.apps.maps",
      "whatsapp" to "com.whatsapp",
      "spotify" to "com.spotify.music",
      "instagram" to "com.instagram.android",
      "photos" to "com.google.android.apps.photos",
      "gallery" to "com.google.android.apps.photos",
      "settings" to "com.android.settings"
    )

    val pm = context.packageManager
    val mappedPkg = knownPackages[clean]
    if (mappedPkg != null) {
      val launch = pm.getLaunchIntentForPackage(mappedPkg)
      if (launch != null) {
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launch)
        return Result.success("Opening $appName.")
      }
    }

    val launcherIntent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
    val resolved = pm.queryIntentActivities(launcherIntent, 0)
    val match = resolved.firstOrNull {
      it.loadLabel(pm).toString().lowercase(Locale.getDefault()).contains(clean)
    }
    if (match != null) {
      val intent = pm.getLaunchIntentForPackage(match.activityInfo.packageName)
      if (intent != null) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return Result.success("Opening ${match.loadLabel(pm)}.")
      }
    }

    return Result.failure(IllegalStateException("Could not find installed app \"$appName\" on this device."))
  }

  fun openSystemSettings(section: String): Result<String> {
    val action = when (section.lowercase()) {
      "bluetooth" -> Settings.ACTION_BLUETOOTH_SETTINGS
      "wifi", "wi-fi" -> Settings.ACTION_WIFI_SETTINGS
      "display" -> Settings.ACTION_DISPLAY_SETTINGS
      "sound" -> Settings.ACTION_SOUND_SETTINGS
      "battery" -> Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS
      else -> Settings.ACTION_SETTINGS
    }
    return runCatching {
      val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      context.startActivity(intent)
      "Opened ${section.replaceFirstChar { it.uppercase() }} settings."
    }
  }

  fun setAlarm(hour: Int, minute: Int, label: String): Result<String> {
    return runCatching {
      val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
        putExtra(AlarmClock.EXTRA_HOUR, hour)
        putExtra(AlarmClock.EXTRA_MINUTES, minute)
        putExtra(AlarmClock.EXTRA_MESSAGE, label)
        putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
      "Opening Clock to confirm alarm for %02d:%02d.".format(hour, minute)
    }
  }

  fun openCamera(): Result<String> {
    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
      PackageManager.PERMISSION_GRANTED
    if (!granted) {
      return Result.failure(SecurityException("Camera permission is required before opening camera."))
    }
    return runCatching {
      val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      context.startActivity(intent)
      "Opening Camera."
    }
  }

  fun openGallery(): Result<String> {
    return runCatching {
      val intent = Intent(Intent.ACTION_VIEW).apply {
        type = "image/*"
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
      "Opening Gallery."
    }
  }

  fun openWebsite(rawUrl: String): Result<String> {
    val normalized = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
      rawUrl
    } else {
      "https://$rawUrl"
    }
    return runCatching {
      val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      context.startActivity(intent)
      "Opening $normalized"
    }
  }

  fun shareText(text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_TEXT, text)
    }
    val chooser = Intent.createChooser(send, "Share from CUTE AI").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(chooser)
  }

  fun copyText(label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
  }

  fun searchContacts(query: String): Result<List<ContactEntry>> {
    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
      PackageManager.PERMISSION_GRANTED
    if (!granted) {
      return Result.failure(SecurityException("Contacts permission is required to search contacts."))
    }
    val results = mutableListOf<ContactEntry>()
    val clean = query.trim()
    val selection = if (clean.isNotBlank()) "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?" else null
    val args = if (clean.isNotBlank()) arrayOf("%$clean%") else null
    context.contentResolver.query(
      ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
      arrayOf(
        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
        ContactsContract.CommonDataKinds.Phone.NUMBER
      ),
      selection,
      args,
      "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
    )?.use { cursor ->
      val nameIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
      val numIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
      while (cursor.moveToNext() && results.size < 25) {
        val n = cursor.getString(nameIdx).orEmpty()
        val num = cursor.getString(numIdx).orEmpty()
        if (n.isNotBlank() && num.isNotBlank()) {
          results += ContactEntry(n, num)
        }
      }
    }
    return Result.success(results.distinctBy { it.phoneNumber })
  }

  fun launchDialerWithConfirmation(phoneNumber: String): Result<String> {
    return runCatching {
      val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phoneNumber)}")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
      "Opening phone dialer for $phoneNumber."
    }
  }
}
