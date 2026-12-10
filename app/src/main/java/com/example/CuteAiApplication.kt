package com.example

import android.app.Application
import com.example.data.SettingsDataStore
import com.example.data.local.CuteDatabase
import com.example.data.local.LocalDataRepository
import com.example.localai.LocalLlmEngine
import com.example.localai.LocalModelRepository
import com.example.network.AiProviderRepository
import com.example.network.GmailRepository
import com.example.network.NetworkMonitor
import com.example.network.SearchAndVideoRepository
import com.example.phone.PhoneAssistantActions
import com.example.security.KeystoreVault
import com.example.voice.VoiceManager

class CuteAiApplication : Application() {
  lateinit var vault: KeystoreVault
    private set
  lateinit var settingsStore: SettingsDataStore
    private set
  lateinit var database: CuteDatabase
    private set
  lateinit var localRepository: LocalDataRepository
    private set
  lateinit var networkMonitor: NetworkMonitor
    private set
  lateinit var aiRepository: AiProviderRepository
    private set
  lateinit var searchAndVideoRepository: SearchAndVideoRepository
    private set
  lateinit var gmailRepository: GmailRepository
    private set
  lateinit var phoneActions: PhoneAssistantActions
    private set
  lateinit var voiceManager: VoiceManager
    private set
  lateinit var localModelRepository: LocalModelRepository
    private set
  lateinit var localLlmEngine: LocalLlmEngine
    private set

  override fun onCreate() {
    super.onCreate()
    vault = KeystoreVault(this)
    settingsStore = SettingsDataStore(this, vault)
    database = CuteDatabase.getInstance(this)
    localRepository = LocalDataRepository(database)
    networkMonitor = NetworkMonitor(this)
    aiRepository = AiProviderRepository()
    searchAndVideoRepository = SearchAndVideoRepository()
    gmailRepository = GmailRepository(this, vault)
    phoneActions = PhoneAssistantActions(this)
    voiceManager = VoiceManager(this)
    localModelRepository = LocalModelRepository(this)
    localLlmEngine = LocalLlmEngine(this)
  }
}
