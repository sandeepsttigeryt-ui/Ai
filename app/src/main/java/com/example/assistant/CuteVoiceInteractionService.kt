package com.example.assistant

import android.content.Intent
import android.os.Bundle
import android.service.voice.VoiceInteractionService

class CuteVoiceInteractionService : VoiceInteractionService() {

  override fun onReady() {
    super.onReady()
  }

  override fun onLaunchVoiceAssistFromKeyguard() {
    val intent = Intent(this, com.example.MainActivity::class.java).apply {
      action = Intent.ACTION_ASSIST
      putExtra(EXTRA_START_VOICE, true)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }
    startActivity(intent)
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    return super.onStartCommand(intent, flags, startId)
  }

  companion object {
    const val EXTRA_START_VOICE = "com.example.EXTRA_START_VOICE"

    fun showAssistantUi(service: VoiceInteractionService, args: Bundle = Bundle()) {
      service.showSession(args, 0)
    }
  }
}
