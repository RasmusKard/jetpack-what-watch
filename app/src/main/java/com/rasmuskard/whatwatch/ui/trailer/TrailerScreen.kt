package com.rasmuskard.whatwatch.ui.trailer

import android.util.Log
import android.view.ViewGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.ui.StatusMessage
import com.rasmuskard.whatwatch.ui.openUrl
import com.rasmuskard.whatwatch.ui.theme.ScreenFrame

private const val SEEK_STEP_SECONDS = 10f

/**
 * Plays the YouTube trailer at [url] full screen. When the player can't play it, hands [url] to the
 * app that opens YouTube links and calls [onDone], or says no app can when none does.
 */
@Composable
fun TrailerRoute(url: String, onDone: () -> Unit, modifier: Modifier = Modifier) {
  val context = LocalContext.current
  val videoId = remember(url) { url.toUri().getQueryParameter("v") }
  var noYoutubeApp by rememberSaveable { mutableStateOf(false) }
  val handOff = { if (context.openUrl(url)) onDone() else noYoutubeApp = true }
  when {
    noYoutubeApp ->
        ScreenFrame(modifier) { StatusMessage(stringResource(R.string.result_no_youtube_app)) }
    videoId == null -> LaunchedEffect(Unit) { handOff() }
    else -> TrailerPlayer(videoId, onError = handOff, modifier)
  }
}

@Composable
private fun TrailerPlayer(videoId: String, onError: () -> Unit, modifier: Modifier = Modifier) {
  val lifecycle = LocalLifecycleOwner.current.lifecycle
  val currentOnError by rememberUpdatedState(onError)
  val playback = remember { Playback() }
  val focusRequester = remember { FocusRequester() }
  LaunchedEffect(Unit) { focusRequester.requestFocus() }
  val description = stringResource(R.string.trailer_player)
  Box(
      modifier
          .fillMaxSize()
          .semantics { contentDescription = description }
          .focusRequester(focusRequester)
          .onKeyEvent { event -> event.type == KeyEventType.KeyDown && playback.handle(event.key) }
          .focusable(),
  ) {
    AndroidView(
        factory = { context ->
          YouTubePlayerView(context).apply {
            enableAutomaticInitialization = false
            descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
            lifecycle.addObserver(this)
            addYouTubePlayerListener(playback)
            initialize(
                object : AbstractYouTubePlayerListener() {
                  override fun onReady(youTubePlayer: YouTubePlayer) {
                    if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                      youTubePlayer.loadVideo(videoId, 0f)
                    } else {
                      youTubePlayer.cueVideo(videoId, 0f)
                    }
                  }

                  override fun onError(
                      youTubePlayer: YouTubePlayer,
                      error: PlayerConstants.PlayerError,
                  ) {
                    Log.i("Trailer", "Player error $error for $videoId")
                    youTubePlayer.removeListener(this)
                    currentOnError()
                  }
                },
                IFramePlayerOptions.getDefault(context),
            )
          }
        },
        modifier = Modifier.fillMaxSize(),
        onRelease = {
          lifecycle.removeObserver(it)
          it.release()
        },
    )
  }
}

internal class Playback : AbstractYouTubePlayerListener() {
  private var player: YouTubePlayer? = null
  private var state = PlayerConstants.PlayerState.UNKNOWN
  private var second = 0f

  override fun onReady(youTubePlayer: YouTubePlayer) {
    player = youTubePlayer
  }

  override fun onStateChange(youTubePlayer: YouTubePlayer, state: PlayerConstants.PlayerState) {
    this.state = state
  }

  override fun onCurrentSecond(youTubePlayer: YouTubePlayer, second: Float) {
    this.second = second
  }

  fun handle(key: Key): Boolean = player?.handle(key) ?: false

  private fun YouTubePlayer.handle(key: Key): Boolean {
    when (key) {
      Key.DirectionCenter,
      Key.Enter,
      Key.MediaPlayPause -> if (state == PlayerConstants.PlayerState.PLAYING) pause() else play()
      Key.MediaPlay -> play()
      Key.MediaPause -> pause()
      Key.DirectionLeft -> seekBy(-SEEK_STEP_SECONDS)
      Key.DirectionRight -> seekBy(SEEK_STEP_SECONDS)
      else -> return false
    }
    return true
  }

  private fun YouTubePlayer.seekBy(seconds: Float) {
    second = (second + seconds).coerceAtLeast(0f)
    seekTo(second)
  }
}
