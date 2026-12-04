package com.rasmuskard.whatwatch.ui.trailer

import androidx.compose.ui.input.key.Key
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.BooleanProvider
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants.PlayerState
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.YouTubePlayerListener
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class PlaybackTest {
  private val player = RecordingPlayer()
  private val playback = Playback()

  @Test
  fun `seeks 10 s further on each Right press while paused`() {
    ready(PlayerState.PAUSED, second = 0f)

    repeat(3) { playback.handle(Key.DirectionRight) }

    assertEquals(listOf("seekTo 10.0", "seekTo 20.0", "seekTo 30.0"), player.calls)
  }

  @Test
  fun `seeks back no further than the start`() {
    ready(PlayerState.PLAYING, second = 5f)

    playback.handle(Key.DirectionLeft)

    assertEquals(listOf("seekTo 0.0"), player.calls)
  }

  @Test
  fun `center pauses while playing`() {
    ready(PlayerState.PLAYING, second = 0f)

    playback.handle(Key.DirectionCenter)

    assertEquals(listOf("pause"), player.calls)
  }

  @Test
  fun `center plays while paused`() {
    ready(PlayerState.PAUSED, second = 0f)

    playback.handle(Key.DirectionCenter)

    assertEquals(listOf("play"), player.calls)
  }

  @Test
  fun `leaves keys it does not handle to others`() {
    ready(PlayerState.PLAYING, second = 0f)

    assertFalse(playback.handle(Key.Back))
    assertEquals(emptyList<String>(), player.calls)
  }

  @Test
  fun `handles no key before the player is ready`() {
    assertFalse(playback.handle(Key.DirectionCenter))
  }

  private fun ready(state: PlayerState, second: Float) {
    playback.onReady(player)
    playback.onStateChange(player, state)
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
