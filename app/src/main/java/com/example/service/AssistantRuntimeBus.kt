package com.example.service

import com.example.model.AiCoreState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

object AssistantRuntimeBus {
  private val _coreState = MutableStateFlow(AiCoreState.IDLE)
  val coreState = _coreState.asStateFlow()

  private val _voiceAmplitude = MutableStateFlow(0f)
  val voiceAmplitude = _voiceAmplitude.asStateFlow()

  private val _captionText = MutableStateFlow("Hello! How can I help you today?")
  val captionText = _captionText.asStateFlow()

  private val _isServiceRunning = MutableStateFlow(false)
  val isServiceRunning = _isServiceRunning.asStateFlow()

  private val _isFloatingVisible = MutableStateFlow(false)
  val isFloatingVisible = _isFloatingVisible.asStateFlow()

  private val _isWakeListening = MutableStateFlow(false)
  val isWakeListening = _isWakeListening.asStateFlow()

  private val _wakeTriggeredEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
  val wakeTriggeredEvents = _wakeTriggeredEvents.asSharedFlow()

  private val _stopAllRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 2)
  val stopAllRequests = _stopAllRequests.asSharedFlow()

  fun setCoreState(state: AiCoreState) {
    _coreState.value = state
  }

  fun setVoiceAmplitude(amp: Float) {
    _voiceAmplitude.value = amp.coerceIn(0f, 1f)
  }

  fun setCaption(caption: String) {
    if (caption.isNotBlank()) _captionText.value = caption
  }

  fun setServiceRunning(running: Boolean) {
    _isServiceRunning.value = running
  }

  fun setFloatingVisible(visible: Boolean) {
    _isFloatingVisible.value = visible
  }

  fun setWakeListening(active: Boolean) {
    _isWakeListening.value = active
  }

  fun emitWakeTriggered(commandAfterWake: String) {
    _wakeTriggeredEvents.tryEmit(commandAfterWake)
  }

  fun emitStopAll() {
    _stopAllRequests.tryEmit(Unit)
  }
}
