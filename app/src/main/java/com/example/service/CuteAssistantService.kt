package com.example.service

import android.Manifest
import android.animation.ValueAnimator
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.AiCoreState
import com.example.model.FloatingPosition
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class CuteAssistantService : Service() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var windowManager: WindowManager? = null
  private var floatingView: View? = null
  private var borderAnimator: ValueAnimator? = null
  private var captionTextView: TextView? = null
  private var stateDotView: View? = null
  private var titleTextView: TextView? = null
  private var isMinimized = false

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onCreate() {
    super.onCreate()
    ensureNotificationChannel()
    windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    AssistantRuntimeBus.setServiceRunning(true)

    serviceScope.launch {
      combine(
        AssistantRuntimeBus.coreState,
        AssistantRuntimeBus.captionText
      ) { state, caption -> state to caption }.collect { (state, caption) ->
        updateFloatingContent(state, caption)
      }
    }
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_CLOSE_FLOATING -> {
        removeFloatingOverlay()
        updateNotification("CUTE AI running silently")
        return START_NOT_STICKY
      }
      ACTION_STOP_ASSISTANT -> {
        AssistantRuntimeBus.emitStopAll()
        removeFloatingOverlay()
        AssistantRuntimeBus.setServiceRunning(false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        return START_NOT_STICKY
      }
    }

    val notification = buildNotification("CUTE AI is active in Dynamic Island")
    val hasMic = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
      PackageManager.PERMISSION_GRANTED
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        if (hasMic && intent?.getBooleanExtra(EXTRA_WITH_MIC, false) == true) {
          ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
        } else {
          ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        }
      } else {
        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
      }
      startForeground(NOTIFICATION_ID, notification, fgsType)
    } else {
      startForeground(NOTIFICATION_ID, notification)
    }

    val showFloating = intent?.getBooleanExtra(EXTRA_SHOW_FLOATING, true) ?: true
    val scale = intent?.getFloatExtra(EXTRA_SCALE, 1.0f) ?: 1.0f
    val posName = intent?.getStringExtra(EXTRA_POSITION) ?: FloatingPosition.TOP_CENTER.name
    val position = runCatching { FloatingPosition.valueOf(posName) }.getOrDefault(FloatingPosition.TOP_CENTER)

    if (showFloating && Settings.canDrawOverlays(this)) {
      showFloatingDynamicIsland(scale, position)
    }

    return START_STICKY
  }

  private fun showFloatingDynamicIsland(scale: Float, position: FloatingPosition) {
    if (floatingView != null) {
      AssistantRuntimeBus.setFloatingVisible(true)
      return
    }
    val wm = windowManager ?: return

    val density = resources.displayMetrics.density
    fun dp(v: Float): Int = (v * density * scale.coerceIn(0.8f, 1.35f)).toInt()

    val bgDrawable = GradientDrawable().apply {
      shape = GradientDrawable.RECTANGLE
      cornerRadius = dp(28f).toFloat()
      setColor(Color.parseColor("#EE0B0509"))
      setStroke(dp(2.5f), Color.parseColor("#FFFF4D79"))
    }

    val container = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_VERTICAL
      background = bgDrawable
      setPadding(dp(12f), dp(8f), dp(10f), dp(8f))
      elevation = dp(12f).toFloat()
    }

    // Glowing State Orb Dot
    val orbDrawable = GradientDrawable().apply {
      shape = GradientDrawable.OVAL
      setColor(Color.parseColor("#FFE11D48"))
      setStroke(dp(2f), Color.parseColor("#FF2EF2A0"))
    }
    val orbView = View(this).apply {
      background = orbDrawable
      layoutParams = LinearLayout.LayoutParams(dp(24f), dp(24f)).apply {
        marginEnd = dp(8f)
      }
    }
    stateDotView = orbView

    // Text Column (CUTE AI + live caption)
    val textCol = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
    }
    val titleTv = TextView(this).apply {
      text = "CUTE AI"
      setTextColor(Color.WHITE)
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
      setTypeface(typeface, android.graphics.Typeface.BOLD)
    }
    titleTextView = titleTv

    val captionTv = TextView(this).apply {
      text = AssistantRuntimeBus.captionText.value
      setTextColor(Color.parseColor("#FFFFC2D6"))
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
      maxLines = 1
      ellipsize = TextUtils.TruncateAt.END
    }
    captionTextView = captionTv

    textCol.addView(titleTv)
    textCol.addView(captionTv)

    // Minimize / Expand pill button
    val minBtn = ImageButton(this).apply {
      setImageResource(android.R.drawable.arrow_down_float)
      setColorFilter(Color.WHITE)
      setBackgroundColor(Color.TRANSPARENT)
      contentDescription = "Minimize floating assistant"
      layoutParams = LinearLayout.LayoutParams(dp(30f), dp(30f))
      setOnClickListener {
        isMinimized = !isMinimized
        textCol.visibility = if (isMinimized) View.GONE else View.VISIBLE
      }
    }

    // Close Floating Assistant button
    val closeBtn = ImageButton(this).apply {
      setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
      setColorFilter(Color.parseColor("#FFFF85A2"))
      setBackgroundColor(Color.TRANSPARENT)
      contentDescription = "Close floating assistant"
      layoutParams = LinearLayout.LayoutParams(dp(30f), dp(30f))
      setOnClickListener {
        startService(
          Intent(this@CuteAssistantService, CuteAssistantService::class.java).apply {
            action = ACTION_CLOSE_FLOATING
          }
        )
      }
    }

    container.addView(orbView)
    container.addView(textCol)
    container.addView(minBtn)
    container.addView(closeBtn)

    val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
    } else {
      @Suppress("DEPRECATION")
      WindowManager.LayoutParams.TYPE_PHONE
    }

    val params = WindowManager.LayoutParams(
      dp(286f),
      WindowManager.LayoutParams.WRAP_CONTENT,
      overlayType,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
      PixelFormat.TRANSLUCENT
    ).apply {
      gravity = when (position) {
        FloatingPosition.TOP_LEFT -> Gravity.TOP or Gravity.START
        FloatingPosition.TOP_RIGHT -> Gravity.TOP or Gravity.END
        FloatingPosition.TOP_CENTER -> Gravity.TOP or Gravity.CENTER_HORIZONTAL
      }
      x = if (position == FloatingPosition.TOP_CENTER) 0 else dp(12f)
      y = dp(38f)
    }

    // Tap to reopen CUTE AI + smooth drag support
    var initX = 0
    var initY = 0
    var downRawX = 0f
    var downRawY = 0f
    var moved = false
    container.setOnTouchListener { _, event ->
      when (event.action) {
        MotionEvent.ACTION_DOWN -> {
          initX = params.x
          initY = params.y
          downRawX = event.rawX
          downRawY = event.rawY
          moved = false
          true
        }
        MotionEvent.ACTION_MOVE -> {
          val dx = (event.rawX - downRawX).toInt()
          val dy = (event.rawY - downRawY).toInt()
          if (kotlin.math.abs(dx) > 10 || kotlin.math.abs(dy) > 10) moved = true
          params.x = if (position == FloatingPosition.TOP_RIGHT) initX - dx else initX + dx
          params.y = (initY + dy).coerceAtLeast(0)
          runCatching { wm.updateViewLayout(container, params) }
          true
        }
        MotionEvent.ACTION_UP -> {
          if (!moved) {
            val openIntent = Intent(this, MainActivity::class.java).apply {
              addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            startActivity(openIntent)
          }
          true
        }
        else -> false
      }
    }

    // Animated border color pulse around Dynamic Island
    borderAnimator = ValueAnimator.ofArgb(
      Color.parseColor("#FFFF4D79"),
      Color.parseColor("#FF2EF2A0"),
      Color.parseColor("#FFE11D48"),
      Color.parseColor("#FFFF4D79")
    ).apply {
      duration = 2800L
      repeatCount = ValueAnimator.INFINITE
      addUpdateListener { anim ->
        bgDrawable.setStroke(dp(2.5f), anim.animatedValue as Int)
      }
      start()
    }

    runCatching {
      wm.addView(container, params)
      floatingView = container
      AssistantRuntimeBus.setFloatingVisible(true)
    }
  }

  private fun updateFloatingContent(state: AiCoreState, caption: String) {
    titleTextView?.text = "CUTE AI · ${state.label}"
    captionTextView?.text = caption
    val orbBg = stateDotView?.background as? GradientDrawable ?: return
    val fillColor = when (state) {
      AiCoreState.LISTENING -> Color.parseColor("#FF2EF2A0")
      AiCoreState.SPEAKING -> Color.parseColor("#FFFF4D79")
      AiCoreState.THINKING, AiCoreState.SEARCHING -> Color.parseColor("#FFF472B6")
      AiCoreState.ERROR -> Color.parseColor("#FFFF3D00")
      else -> Color.parseColor("#FFE11D48")
    }
    orbBg.setColor(fillColor)
  }

  private fun removeFloatingOverlay() {
    borderAnimator?.cancel()
    borderAnimator = null
    floatingView?.let { v ->
      runCatching { windowManager?.removeView(v) }
    }
    floatingView = null
    AssistantRuntimeBus.setFloatingVisible(false)
  }

  override fun onDestroy() {
    removeFloatingOverlay()
    AssistantRuntimeBus.setServiceRunning(false)
    serviceScope.cancel()
    super.onDestroy()
  }

  private fun ensureNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = getSystemService(NotificationManager::class.java)
      val channel = NotificationChannel(
        CHANNEL_ID,
        "CUTE AI Assistant",
        NotificationManager.IMPORTANCE_LOW
      ).apply {
        description = "Keeps CUTE AI Dynamic Island and voice assistant active."
      }
      manager.createNotificationChannel(channel)
    }
  }

  private fun updateNotification(content: String) {
    val manager = getSystemService(NotificationManager::class.java)
    manager.notify(NOTIFICATION_ID, buildNotification(content))
  }

  private fun buildNotification(content: String): Notification {
    val openPending = PendingIntent.getActivity(
      this,
      0,
      Intent(this, MainActivity::class.java).apply {
        addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val closeFloatingPending = PendingIntent.getService(
      this,
      1,
      Intent(this, CuteAssistantService::class.java).apply { action = ACTION_CLOSE_FLOATING },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val stopPending = PendingIntent.getService(
      this,
      2,
      Intent(this, CuteAssistantService::class.java).apply { action = ACTION_STOP_ASSISTANT },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.mipmap.ic_launcher_round)
      .setContentTitle("CUTE AI")
      .setContentText(content)
      .setOngoing(true)
      .setContentIntent(openPending)
      .addAction(0, "Close Floating", closeFloatingPending)
      .addAction(0, "Stop Assistant", stopPending)
      .build()
  }

  companion object {
    private const val CHANNEL_ID = "cute_ai_assistant_channel"
    private const val NOTIFICATION_ID = 4091
    const val ACTION_CLOSE_FLOATING = "com.example.action.CLOSE_FLOATING"
    const val ACTION_STOP_ASSISTANT = "com.example.action.STOP_ASSISTANT"
    const val EXTRA_SHOW_FLOATING = "extra_show_floating"
    const val EXTRA_WITH_MIC = "extra_with_mic"
    const val EXTRA_SCALE = "extra_scale"
    const val EXTRA_POSITION = "extra_position"

    fun start(
      context: Context,
      showFloating: Boolean,
      withMic: Boolean,
      scale: Float,
      position: FloatingPosition
    ) {
      val intent = Intent(context, CuteAssistantService::class.java).apply {
        putExtra(EXTRA_SHOW_FLOATING, showFloating)
        putExtra(EXTRA_WITH_MIC, withMic)
        putExtra(EXTRA_SCALE, scale)
        putExtra(EXTRA_POSITION, position.name)
      }
      ContextCompat.startForegroundService(context, intent)
    }

    fun closeFloating(context: Context) {
      if (!AssistantRuntimeBus.isServiceRunning.value) return
      context.startService(
        Intent(context, CuteAssistantService::class.java).apply { action = ACTION_CLOSE_FLOATING }
      )
    }

    fun stopAssistant(context: Context) {
      context.stopService(Intent(context, CuteAssistantService::class.java))
      AssistantRuntimeBus.setFloatingVisible(false)
      AssistantRuntimeBus.setServiceRunning(false)
    }
  }
}
