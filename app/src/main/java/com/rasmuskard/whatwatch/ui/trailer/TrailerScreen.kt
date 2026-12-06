package com.rasmuskard.whatwatch.ui.trailer

import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.core.view.children
import androidx.core.view.doOnLayout
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.tv.material3.MaterialTheme
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.ui.StatusMessage
import com.rasmuskard.whatwatch.ui.component.ChoicePanel
import com.rasmuskard.whatwatch.ui.component.Choices
import com.rasmuskard.whatwatch.ui.component.DialogLauncher
import com.rasmuskard.whatwatch.ui.openUrl
import com.rasmuskard.whatwatch.ui.theme.ScreenFrame
import kotlinx.coroutines.delay

private const val CONTROLS_TIMEOUT_MILLIS = 3_000L
private const val TRACKS_ATTEMPTS = 10
private const val TRACKS_RETRY_MILLIS = 1_000L

class TrailerActions(
    val onPlayPause: () -> Unit,
    val onSeek: (seconds: Float) -> Unit,
    val onWatchAgain: () -> Unit,
    val onBack: () -> Unit,
    /** Null turns subtitles off. */
    val onSubtitles: (SubtitleTrack?) -> Unit,
)

/**
 * Plays [trailer] full screen under the app's own controls. When the player can't play it, hands
 * its link to the app that opens YouTube links and calls [onDone], or says no app can when none
 * does.
 */
@Composable
fun TrailerRoute(
    trailer: Trailer,
    warmPlayer: WarmPlayer,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val videoId = remember(trailer.url) { youtubeVideoId(trailer.url) }
  var noYoutubeApp by rememberSaveable { mutableStateOf(false) }
  val handOff = { if (context.openUrl(trailer.url)) onDone() else noYoutubeApp = true }
  when {
    noYoutubeApp ->
        ScreenFrame(modifier) { StatusMessage(stringResource(R.string.result_no_youtube_app)) }
    videoId == null -> LaunchedEffect(Unit) { handOff() }
    else -> TrailerPlayer(trailer, warmPlayer, onError = handOff, onDone, modifier)
  }
}

/**
 * Any key but Back shows the controls over [video]: the trailer's name and year, a Subtitles button
 * when the video has subtitle tracks, and the progress bar, which takes focus. On the bar, left and
 * right skip 10 seconds and centre plays or pauses. The controls hide 3 seconds after the last key
 * while the trailer plays, and stay while it is paused. The media keys play and pause at any time.
 */
@Composable
fun TrailerScreen(
    trailer: Trailer,
    state: TrailerUiState,
    actions: TrailerActions,
    modifier: Modifier = Modifier,
    video: @Composable () -> Unit = {},
) {
  val status = state.status
  val controls = remember { ControlsState() }
  ControlsEffects(controls, status)
  val description = stringResource(R.string.trailer_player)
  ScreenFrame(
      modifier
          .then(controls.keys(status, actions))
          .semantics { contentDescription = description }
          .focusable(),
      backdrop = {
        video()
        if (status == PlaybackStatus.Loading || status == PlaybackStatus.Ended) {
          Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        }
      },
  ) {
    when (status) {
      PlaybackStatus.Loading -> LoadingMessage(trailer)
      PlaybackStatus.Ended -> EndMessage(trailer, actions)
      PlaybackStatus.Playing,
      PlaybackStatus.Paused ->
          if (controls.visible(status)) {
            Controls(
                trailer,
                state,
                actions,
                controls.subtitlesPanel,
                Modifier.align(Alignment.BottomCenter),
            )
          }
    }
  }
  if (controls.subtitlesPanel.isOpen) SubtitlesPanel(state, actions, controls.subtitlesPanel)
}

/** Whether the viewer has called up the controls, and what they need to hide again. */
@Stable
private class ControlsState {
  var shown by mutableStateOf(false)
  var keyPresses by mutableIntStateOf(0)
  val subtitlesPanel = DialogLauncher()
  val screenFocus = FocusRequester()

  fun visible(status: PlaybackStatus) =
      status == PlaybackStatus.Paused || (shown && status == PlaybackStatus.Playing)

  /** Counts every key, sends the media keys, and shows the controls on any other key but Back. */
  fun keys(status: PlaybackStatus, actions: TrailerActions): Modifier =
      Modifier.onPreviewKeyEvent { event ->
            if (event.type == KeyEventType.KeyDown) keyPresses++
            mediaKey(event, status, actions)
          }
          .focusRequester(screenFocus)
          .onKeyEvent { event ->
            val showsControls =
                event.type == KeyEventType.KeyDown &&
                    event.key != Key.Back &&
                    status == PlaybackStatus.Playing &&
                    !visible(status)
            if (showsControls) shown = true
            showsControls
          }
}

/**
 * Gives focus back to the screen while nothing on it can take focus, and hides the controls 3
 * seconds after the last key while the trailer plays and the subtitles panel is closed.
 */
@Composable
private fun ControlsEffects(controls: ControlsState, status: PlaybackStatus) {
  val visible = controls.visible(status)
  val ended = status == PlaybackStatus.Ended
  LaunchedEffect(visible, ended) { if (!visible && !ended) controls.screenFocus.requestFocus() }
  val hides = controls.shown && status == PlaybackStatus.Playing && !controls.subtitlesPanel.isOpen
  LaunchedEffect(hides, controls.keyPresses) {
    if (hides) {
      delay(CONTROLS_TIMEOUT_MILLIS)
      controls.shown = false
    }
  }
}

@Composable
private fun SubtitlesPanel(state: TrailerUiState, actions: TrailerActions, panel: DialogLauncher) {
  val off = stringResource(R.string.trailer_subtitles_off)
  ChoicePanel(
      title = stringResource(R.string.trailer_subtitles),
      icon = R.drawable.ic_subtitles,
      choices = Choices(listOf(null) + state.tracks, state.subtitles) { it?.name ?: off },
      onChoose = {
        actions.onSubtitles(it)
        panel.close()
      },
      panel = panel,
  )
}

@Composable
private fun TrailerPlayer(
    trailer: Trailer,
    warmPlayer: WarmPlayer,
    onError: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
  val videoId = remember(trailer.url) { youtubeVideoId(trailer.url) } ?: return
  val lifecycle = LocalLifecycleOwner.current.lifecycle
  val currentOnError by rememberUpdatedState(onError)
  val playback = remember { Playback() }
  val started = playback.state.status != PlaybackStatus.Loading
  LaunchedEffect(started) {
    if (!started) return@LaunchedEffect
    repeat(TRACKS_ATTEMPTS) {
      if (playback.loadTracks()) return@LaunchedEffect
      delay(TRACKS_RETRY_MILLIS)
    }
  }
  val actions =
      remember(playback, onDone) {
        TrailerActions(
            onPlayPause = playback::playPause,
            onSeek = playback::seekBy,
            onWatchAgain = playback::watchAgain,
            onBack = onDone,
            onSubtitles = playback::showSubtitles,
        )
      }
  TrailerScreen(trailer, playback.state, actions, modifier) {
    AndroidView(
        factory = {
          val t0 = android.os.SystemClock.elapsedRealtime()
          warmPlayer.take().apply {
            addYouTubePlayerListener(playback)
            playback.subtitles = findWebView()?.let(::Subtitles)
            addYouTubePlayerListener(
                object : AbstractYouTubePlayerListener() {
                  override fun onStateChange(
                      youTubePlayer: YouTubePlayer,
                      state: PlayerConstants.PlayerState,
                  ) {
                    if (state == PlayerConstants.PlayerState.PLAYING) {
                      Log.i(TAG, "playing +${android.os.SystemClock.elapsedRealtime() - t0}ms")
                      youTubePlayer.removeListener(this)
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
            )
            doOnLayout {
              whenReady { player ->
                Log.i(
                    TAG,
                    "laid out ${width}x$height, screen got player +${android.os.SystemClock.elapsedRealtime() - t0}ms",
                )
                playback.onReady(player)
                findWebView()?.evaluateJavascript(
                    "document.visibilityState + ' ' + navigator.userActivation.hasBeenActive",
                ) {
                  Log.i(TAG, "page: $it")
                }
                if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                  player.loadVideo(videoId, 0f)
                } else {
                  player.cueVideo(videoId, 0f)
                }
              }
            }
          }
        },
        modifier = Modifier.fillMaxSize(),
        onRelease = {
          it.removeYouTubePlayerListener(playback)
          warmPlayer.giveBack()
          it.whenReady { player -> player.pause() }
        },
    )
  }
}

fun youtubeVideoId(url: String): String? = url.toUri().getQueryParameter("v")

private fun View.findWebView(): WebView? =
    this as? WebView ?: (this as? ViewGroup)?.children?.firstNotNullOfOrNull { it.findWebView() }

private fun mediaKey(event: KeyEvent, status: PlaybackStatus, actions: TrailerActions): Boolean {
  val toggles =
      when (event.key) {
        Key.MediaPlayPause -> true
        Key.MediaPlay -> status == PlaybackStatus.Paused
        Key.MediaPause -> status == PlaybackStatus.Playing
        else -> return false
      }
  if (toggles && event.type == KeyEventType.KeyDown) actions.onPlayPause()
  return true
}
