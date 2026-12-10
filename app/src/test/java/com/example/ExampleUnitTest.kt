package com.example

import com.example.data.AnimeCatalog
import com.example.data.LocalModelCatalog
import com.example.model.AiCoreState
import com.example.model.AiProviderType
import com.example.model.AnimeCategory
import com.example.model.CompanionExpression
import com.example.model.OperatingMode
import com.example.model.PreferredResponseStyle
import com.example.phone.MediaAction
import com.example.phone.ParsedAssistantIntent
import com.example.phone.PhoneAssistantActions
import com.example.phone.VolumeAction
import com.example.security.KeystoreVault
import com.example.voice.VoiceManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun animeCatalogContainsAtLeast30UniqueCompanionsAcrossAllCategories() {
    val list = AnimeCatalog.companions
    assertTrue("Expected at least 30 anime companions", list.size >= 30)
    assertEquals("Companion IDs must be unique", list.size, list.map { it.id }.toSet().size)
    assertEquals(AnimeCategory.entries.toSet(), list.map { it.category }.toSet())
  }

  @Test
  fun localModelStoreCatalogContainsFourValidGgufModels() {
    val models = LocalModelCatalog.models
    assertEquals(4, models.size)
    assertEquals(setOf("Gemma", "Qwen", "Phi", "SmolLM"), models.map { it.family }.toSet())
    models.forEach { spec ->
      assertTrue(spec.downloadUrl.startsWith("https://huggingface.co/"))
      assertTrue(spec.fileName.endsWith(".gguf"))
      assertTrue(spec.expectedSizeBytes > 100_000_000L)
      assertNotNull(LocalModelCatalog.findById(spec.id))
    }
  }

  @Test
  fun phoneCommandParserHandlesEnglishHindiAndHinglishOfflineActions() {
    assertEquals(ParsedAssistantIntent.OpenApp("YouTube"), PhoneAssistantActions.parseCommand("open YouTube"))
    assertEquals(ParsedAssistantIntent.OpenApp("youtube"), PhoneAssistantActions.parseCommand("यूट्यूब खोलो।"))
    assertEquals(ParsedAssistantIntent.OpenCamera, PhoneAssistantActions.parseCommand("मेरे फोन का कैमरा खोलो।"))
    assertEquals(ParsedAssistantIntent.OpenCamera, PhoneAssistantActions.parseCommand("camera kholo"))
    assertEquals(ParsedAssistantIntent.OpenGallery, PhoneAssistantActions.parseCommand("open my gallery"))
    assertEquals(ParsedAssistantIntent.OpenGallery, PhoneAssistantActions.parseCommand("मेरी गैलरी खोलो।"))
    assertEquals(ParsedAssistantIntent.ToggleFlashlight(true), PhoneAssistantActions.parseCommand("टॉर्च चालू कर दो।"))
    assertEquals(ParsedAssistantIntent.ToggleFlashlight(false), PhoneAssistantActions.parseCommand("turn off flashlight"))
    assertEquals(ParsedAssistantIntent.AdjustVolume(VolumeAction.UP), PhoneAssistantActions.parseCommand("आवाज़ बढ़ाओ"))
    assertEquals(ParsedAssistantIntent.AdjustVolume(VolumeAction.SET_PERCENT, 70), PhoneAssistantActions.parseCommand("set volume to 70%"))
    assertEquals(ParsedAssistantIntent.ControlMedia(MediaAction.NEXT), PhoneAssistantActions.parseCommand("अगला गाना"))
    assertEquals(
      ParsedAssistantIntent.SetAlarm(7, 0, "CUTE AI Alarm"),
      PhoneAssistantActions.parseCommand("set an alarm for 7 AM")
    )
    assertEquals(
      ParsedAssistantIntent.SetAlarm(7, 0, "CUTE AI Alarm"),
      PhoneAssistantActions.parseCommand("मुझे सुबह 7 बजे का अलार्म लगाना है।")
    )
    assertEquals(
      ParsedAssistantIntent.SetAlarm(19, 30, "CUTE AI Alarm"),
      PhoneAssistantActions.parseCommand("set an alarm at 7:30 pm")
    )
    assertEquals(
      ParsedAssistantIntent.OpenSettings("bluetooth"),
      PhoneAssistantActions.parseCommand("open Bluetooth settings")
    )
    assertEquals(
      ParsedAssistantIntent.VideoSearch("Android tutorials"),
      PhoneAssistantActions.parseCommand("search for Android tutorials")
    )
    assertEquals(
      ParsedAssistantIntent.WebSearch("today's technology news"),
      PhoneAssistantActions.parseCommand("search for today's technology news")
    )
    assertEquals(
      ParsedAssistantIntent.CallContact("Mom"),
      PhoneAssistantActions.parseCommand("call Mom")
    )
    assertEquals(
      ParsedAssistantIntent.AddReminder("drink water"),
      PhoneAssistantActions.parseCommand("remind me to drink water")
    )
  }

  @Test
  fun wakePhraseExtractorHandlesCuteAiVariants() {
    assertEquals("open camera", VoiceManager.extractAfterWakePhrase("Hey Cute AI open camera"))
    assertEquals("what time is it", VoiceManager.extractAfterWakePhrase("Hello Cute AI, what time is it?"))
    assertEquals("टॉर्च चालू करो", VoiceManager.extractAfterWakePhrase("Hey Cute टॉर्च चालू करो"))
    assertNull(VoiceManager.extractAfterWakePhrase("just talking normally without wake word"))
  }

  @Test
  fun keystoreVaultMasksApiKeysSafely() {
    assertEquals("sk-1••••cdef", KeystoreVault.maskKey("sk-1234567890abcdef"))
    assertEquals("••••••••", KeystoreVault.maskKey("short"))
  }

  @Test
  fun enumsCoverAllRequiredStatesAndModes() {
    assertEquals(9, AiCoreState.entries.size)
    assertEquals(7, CompanionExpression.entries.size)
    assertEquals(3, OperatingMode.entries.size)
    assertEquals(3, PreferredResponseStyle.entries.size)
    assertTrue(AiProviderType.entries.contains(AiProviderType.GEMINI))
    assertTrue(AiProviderType.entries.contains(AiProviderType.OPENAI))
    assertTrue(AiProviderType.entries.contains(AiProviderType.CUSTOM))
  }

  @Test
  fun settingsHubCoversAllRequiredSectionsWithUniqueRoutes() {
    val sections = com.example.navigation.SettingsSection.entries
    assertTrue("Expected at least 15 settings sections", sections.size >= 15)
    assertEquals("Settings keys must be unique", sections.size, sections.map { it.key }.toSet().size)
    assertEquals("Settings routes must be unique", sections.size, sections.map { it.route }.toSet().size)
    sections.forEach { sec ->
      assertTrue(
        "Route ${sec.route} missing from CuteRoutes.allRoutes",
        com.example.navigation.CuteRoutes.allRoutes.contains(sec.route)
      )
    }
    val requiredTitles = listOf(
      "Cute AI Model Store",
      "Local AI Model Manager",
      "Active AI Model",
      "Offline AI Mode",
      "Online AI Mode",
      "Automatic AI Switching",
      "Conversation History & Memory",
      "Voice & Language Settings",
      "Offline Voice Recognition",
      "Default Digital Assistant",
      "Background Assistant",
      "Wake Word Settings",
      "AI Performance & RAM Usage",
      "Storage Management",
      "Privacy & Permissions"
    )
    val titles = sections.map { it.title }.toSet()
    requiredTitles.forEach { expected ->
      assertTrue("Missing required settings section: $expected", titles.contains(expected))
    }
    com.example.navigation.SettingsGroup.entries.forEach { group ->
      assertTrue(com.example.navigation.SettingsSection.byGroup(group).isNotEmpty())
    }
  }
}
