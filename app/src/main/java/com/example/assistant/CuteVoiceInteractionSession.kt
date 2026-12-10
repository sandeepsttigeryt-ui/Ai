package com.example.assistant

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.service.voice.VoiceInteractionSession
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.example.MainActivity

class CuteVoiceInteractionSession(private val appContext: Context) : VoiceInteractionSession(appContext) {

  override fun onCreateContentView(): View {
    val root = LinearLayout(appContext).apply {
      orientation = LinearLayout.VERTICAL
      gravity = Gravity.CENTER
      setBackgroundColor(Color.parseColor("#CC0C070B"))
      setPadding(40, 28, 40, 28)
    }
    val label = TextView(appContext).apply {
      text = "CUTE AI is listening…"
      setTextColor(Color.WHITE)
      textSize = 15f
    }
    root.addView(label)
    return root
  }

  override fun onShow(args: Bundle?, showFlags: Int) {
    super.onShow(args, showFlags)
    launchCuteAssistantActivity()
  }

  override fun onHandleAssist(state: AssistState) {
    super.onHandleAssist(state)
    launchCuteAssistantActivity()
  }

  private fun launchCuteAssistantActivity() {
    val launchIntent = Intent(appContext, MainActivity::class.java).apply {
      action = Intent.ACTION_ASSIST
      putExtra(CuteVoiceInteractionService.EXTRA_START_VOICE, true)
      addFlags(
        Intent.FLAG_ACTIVITY_NEW_TASK or
          Intent.FLAG_ACTIVITY_SINGLE_TOP or
          Intent.FLAG_ACTIVITY_CLEAR_TOP
      )
    }
    runCatching { appContext.startActivity(launchIntent) }
    finish()
  }
}
