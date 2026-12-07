package com.alexlive.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay

@Composable
internal fun Media3ScenePlayerV3(
    uri: String,
    type: String,
    modifier: Modifier = Modifier,
    startMs: Long,
    durationMs: Long,
    sourceStartMs: Long,
    timelinePositionMs: Long,
    isPlaying: Boolean,
    seekToken: Long
) {
    val context = LocalContext.current
    var error by remember(uri) { mutableStateOf<String?>(null) }
    val exoPlayer = remember(uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
            playWhenReady = false
            addListener(object : Player.Listener {
                override fun onPlayerError(playbackError: PlaybackException) {
                    error = playbackError.errorCodeName
                }
            })
        }
    }
    DisposableEffect(exoPlayer) { onDispose { exoPlayer.release() } }
    val inRange = timelinePositionMs >= startMs && timelinePositionMs < startMs + durationMs
    LaunchedEffect(seekToken) {
        exoPlayer.seekTo((sourceStartMs + timelinePositionMs - startMs).coerceAtLeast(0L))
    }
    LaunchedEffect(isPlaying, inRange) {
        if (isPlaying && inRange) {
            exoPlayer.seekTo((sourceStartMs + timelinePositionMs - startMs).coerceAtLeast(0L))
        }
        exoPlayer.playWhenReady = isPlaying && inRange
    }
    if (type == "Video") {
        if (error != null) {
            Box(modifier.background(Color.Black), contentAlignment=Alignment.Center) {
                Text("Video playback error: $error", color=Color.White)
            }
        } else {
            AndroidView(
                modifier=modifier,
                factory={ viewContext ->
                    PlayerView(viewContext).apply {
                        useController = false
                        player = exoPlayer
                        setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                    }
                },
                update={ it.player = exoPlayer }
            )
        }
    } else {
        // Audio is decoded and played by Media3 without adding a visible surface.
        Box(modifier)
    }
}
