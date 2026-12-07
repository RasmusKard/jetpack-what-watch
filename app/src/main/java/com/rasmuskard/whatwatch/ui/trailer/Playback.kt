package com.rasmuskard.whatwatch.ui.trailer

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants.PlayerState
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener

enum class PlaybackStatus {
  /** Before the trailer first plays or is paused. */
  Loading,
  Playing,
  Paused,
  Ended,
}

/** What the trailer screen shows of the player: [second] and [duration] count seconds. */
data class TrailerUiState(
    val status: PlaybackStatus = PlaybackStatus.Loading,
    /** Reads the playing position, which changes many times a second. */
    val second: () -> Float = { 0f },
    val duration: Float = 0f,
    val tracks: List<SubtitleTrack> = emptyList(),
    /** The track shown, or null for no subtitles. */
    val subtitles: SubtitleTrack? = null,
)

/** Follows the player's events as a [TrailerUiState] and sends the viewer's commands to it. */
@Stable
internal class Playback : AbstractYouTubePlayerListener() {
  var second by mutableFloatStateOf(0f)
    private set

  var state by mutableStateOf(TrailerUiState(second = { second }))
    private set

  private var player: YouTubePlayer? = null

  /** Set once the player's page exists. */
  var subtitles: Subtitles? = null

  override fun onReady(youTubePlayer: YouTubePlayer) {
    player = youTubePlayer
  }

  override fun onStateChange(youTubePlayer: YouTubePlayer, state: PlayerState) {
    val status =
        when (state) {
          PlayerState.PLAYING -> PlaybackStatus.Playing
          PlayerState.PAUSED,
          PlayerState.VIDEO_CUED -> PlaybackStatus.Paused
          PlayerState.ENDED -> PlaybackStatus.Ended
          PlayerState.UNKNOWN,
          PlayerState.UNSTARTED,
          PlayerState.BUFFERING -> return
        }
    this.state = this.state.copy(status = status)
  }

  override fun onCurrentSecond(youTubePlayer: YouTubePlayer, second: Float) {
    this.second = second
  }

  override fun onVideoDuration(youTubePlayer: YouTubePlayer, duration: Float) {
    state = state.copy(duration = duration)
  }

  fun playPause() {
    val player = player ?: return
    if (state.status == PlaybackStatus.Playing) player.pause() else player.play()
  }

  /** Moves [seconds] forward, or back when negative, no further than the trailer's ends. */
  fun seekBy(seconds: Float) {
    val player = player ?: return
    val end = state.duration.takeIf { it > 0f } ?: Float.MAX_VALUE
    second = (second + seconds).coerceIn(0f, end)
    player.seekTo(second)
  }

  fun watchAgain() {
    val player = player ?: return
    second = 0f
    player.seekTo(0f)
    player.play()
  }

  /**
   * Asks the player for the video's subtitle tracks, which are empty until YouTube sends them. Once
   * they come, shows the chosen subtitles, as YouTube may have turned on others itself.
   */
  suspend fun loadTracks(): Boolean {
    val subtitles = subtitles ?: return false
    val tracks = subtitles.tracks()
    state = state.copy(tracks = tracks)
    if (tracks.isNotEmpty()) subtitles.show(state.subtitles)
    return tracks.isNotEmpty()
  }

  fun showSubtitles(track: SubtitleTrack?) {
    subtitles?.show(track)
    state = state.copy(subtitles = track)
  }
}
