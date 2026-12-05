package com.rasmuskard.whatwatch.ui.trailer

import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.BooleanProvider
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants.PlayerState
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.YouTubePlayerListener
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackTest {
  private val player = RecordingPlayer()
  private val playback = Playback()

  @Test
  fun `seeks 10 s further each time, no further than the end`() {
    ready(PlayerState.PAUSED, second = 125f, duration = 151f)

    repeat(3) { playback.seekBy(10f) }

    assertEquals(listOf("seekTo 135.0", "seekTo 145.0", "seekTo 151.0"), player.calls)
    assertEquals(151f, playback.state.second)
  }

  @Test
  fun `seeks back no further than the start`() {
    ready(PlayerState.PLAYING, second = 5f, duration = 151f)

    playback.seekBy(-10f)

    assertEquals(listOf("seekTo 0.0"), player.calls)
  }

  @Test
  fun `pauses while playing and plays while paused`() {
    ready(PlayerState.PLAYING, second = 0f, duration = 151f)
    playback.playPause()
    playback.onStateChange(player, PlayerState.PAUSED)
    playback.playPause()

    assertEquals(listOf("pause", "play"), player.calls)
  }

  @Test
  fun `stays loading until the trailer first plays, then keeps playing while it buffers`() {
    playback.onReady(player)
    listOf(PlayerState.UNSTARTED, PlayerState.BUFFERING).forEach {
      playback.onStateChange(player, it)
      assertEquals(PlaybackStatus.Loading, playback.state.status)
    }

    playback.onStateChange(player, PlayerState.PLAYING)
    playback.onStateChange(player, PlayerState.BUFFERING)

    assertEquals(PlaybackStatus.Playing, playback.state.status)
  }

  @Test
  fun `a cued trailer waits as paused`() {
    playback.onStateChange(player, PlayerState.VIDEO_CUED)

    assertEquals(PlaybackStatus.Paused, playback.state.status)
  }

  @Test
  fun `watch again plays from the start`() {
    ready(PlayerState.ENDED, second = 151f, duration = 151f)

    playback.watchAgain()

    assertEquals(listOf("seekTo 0.0", "play"), player.calls)
    assertEquals(0f, playback.state.second)
  }

  @Test
  fun `sends nothing before the player is ready`() {
    playback.playPause()
    playback.seekBy(10f)
    playback.watchAgain()

    assertEquals(emptyList<String>(), player.calls)
  }

  private fun ready(state: PlayerState, second: Float, duration: Float) {
    playback.onReady(player)
    playback.onStateChange(player, state)
    playback.onVideoDuration(player, duration)
    playback.onCurrentSecond(player, second)
  }
}

private class RecordingPlayer : YouTubePlayer {
  val calls = mutableListOf<String>()

  override fun play() {
    calls += "play"
  }

  override fun pause() {
    calls += "pause"
  }

  override fun seekTo(time: Float) {
    calls += "seekTo $time"
  }

  override fun loadVideo(videoId: String, startSeconds: Float) = error("not used")

  override fun cueVideo(videoId: String, startSeconds: Float) = error("not used")

  override fun nextVideo() = error("not used")

  override fun previousVideo() = error("not used")

  override fun playVideoAt(index: Int) = error("not used")

  override fun setLoop(loop: Boolean) = error("not used")

  override fun setShuffle(shuffle: Boolean) = error("not used")

  override fun mute() = error("not used")

  override fun unMute() = error("not used")

  override fun isMutedAsync(callback: BooleanProvider) = error("not used")

  override fun setVolume(volumePercent: Int) = error("not used")

  override fun setPlaybackRate(playbackRate: PlayerConstants.PlaybackRate) = error("not used")

  override fun addListener(listener: YouTubePlayerListener) = error("not used")

  override fun removeListener(listener: YouTubePlayerListener) = error("not used")
}
