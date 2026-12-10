package com.example.ui.components

import android.media.MediaPlayer
import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.network.VideoSearchResult
import kotlinx.coroutines.delay

@Composable
fun VideoPlayerModal(
  video: VideoSearchResult,
  onDismiss: () -> Unit,
  onOpenExternal: (String) -> Unit
) {
  var isFullscreen by remember { mutableStateOf(false) }
  var isPlaying by remember { mutableStateOf(false) }
  var isBuffering by remember { mutableStateOf(video.playableStreamUrl != null) }
  var playerError by remember { mutableStateOf<String?>(null) }
  var durationMs by remember { mutableIntStateOf(0) }
  var positionMs by remember { mutableIntStateOf(0) }
  var volume by remember { mutableFloatStateOf(0.85f) }
  var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }
  var videoViewRef by remember { mutableStateOf<VideoView?>(null) }

  LaunchedEffect(isPlaying, videoViewRef) {
    while (true) {
      delay(400L)
      val vv = videoViewRef
      if (vv != null && isPlaying) {
        runCatching {
          positionMs = vv.currentPosition
          if (durationMs <= 0 && vv.duration > 0) durationMs = vv.duration
        }
      }
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = !isFullscreen)
  ) {
    Surface(
      modifier = if (isFullscreen) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
      shape = if (isFullscreen) RoundedCornerShape(0.dp) else RoundedCornerShape(24.dp),
      color = Color(0xFF0E080C)
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = video.title,
              style = MaterialTheme.typography.titleMedium,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "${video.channel} · ${video.sourceLabel}",
              style = MaterialTheme.typography.labelSmall,
              color = Color(0xFFFFB7CE)
            )
          }
          IconButton(onClick = { isFullscreen = !isFullscreen }) {
            Icon(
              imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
              contentDescription = "Toggle fullscreen",
              tint = Color.White
            )
          }
          IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_video_player")) {
            Icon(Icons.Rounded.Close, contentDescription = "Close player", tint = Color.White)
          }
        }

        Spacer(Modifier.height(10.dp))

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .then(if (isFullscreen) Modifier.weight(1f) else Modifier.aspectRatio(16f / 9f))
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black),
          contentAlignment = Alignment.Center
        ) {
          val streamUrl = video.playableStreamUrl
          if (streamUrl != null && playerError == null) {
            AndroidView(
              modifier = Modifier.fillMaxSize(),
              factory = { ctx ->
                VideoView(ctx).apply {
                  videoViewRef = this
                  setVideoURI(Uri.parse(streamUrl))
                  setOnPreparedListener { mp ->
                    mediaPlayerRef = mp
                    mp.setVolume(volume, volume)
                    durationMs = mp.duration.coerceAtLeast(1)
                    isBuffering = false
                    start()
                    isPlaying = true
                  }
                  setOnCompletionListener {
                    isPlaying = false
                  }
                  setOnErrorListener { _, what, extra ->
                    isBuffering = false
                    playerError = "Stream error ($what/$extra). Open external link instead."
                    true
                  }
                }
              }
            )
            if (isBuffering) {
              CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
          } else {
            AsyncImage(
              model = video.thumbnailUrl,
              contentDescription = video.title,
              modifier = Modifier.fillMaxSize(),
              contentScale = ContentScale.Crop
            )
            Surface(
              color = Color(0xCC150A10),
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier.padding(16.dp)
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
              ) {
                Text(
                  text = playerError ?: "Hosted externally on ${video.sourceLabel}. Open the official watch page to stream.",
                  color = Color.White,
                  style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(10.dp))
                Button(onClick = { onOpenExternal(video.watchUrl) }) {
                  Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null)
                  Spacer(Modifier.size(6.dp))
                  Text("Watch Video")
                }
              }
            }
          }
        }

        if (video.playableStreamUrl != null && playerError == null) {
          Spacer(Modifier.height(12.dp))

          // Seekbar
          val maxDur = durationMs.coerceAtLeast(1)
          Slider(
            value = positionMs.coerceIn(0, maxDur).toFloat(),
            onValueChange = { target ->
              positionMs = target.toInt()
              videoViewRef?.seekTo(positionMs)
            },
            valueRange = 0f..maxDur.toFloat(),
            modifier = Modifier.fillMaxWidth()
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "${formatMs(positionMs)} / ${formatMs(durationMs)}",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.8f)
            )
            Surface(
              shape = CircleShape,
              color = MaterialTheme.colorScheme.primary,
              onClick = {
                val vv = videoViewRef ?: return@Surface
                if (isPlaying) {
                  vv.pause()
                  isPlaying = false
                } else {
                  vv.start()
                  isPlaying = true
                }
              }
            ) {
              Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = Color.White,
                modifier = Modifier.padding(10.dp)
              )
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(0.55f)) {
              Icon(
                Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = "Volume",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
              )
              Slider(
                value = volume,
                onValueChange = { v ->
                  volume = v
                  runCatching { mediaPlayerRef?.setVolume(v, v) }
                },
                valueRange = 0f..1f
              )
            }
          }
        }
      }
    }
  }
}

private fun formatMs(ms: Int): String {
  val totalSec = (ms / 1000).coerceAtLeast(0)
  return "%d:%02d".format(totalSec / 60, totalSec % 60)
}
