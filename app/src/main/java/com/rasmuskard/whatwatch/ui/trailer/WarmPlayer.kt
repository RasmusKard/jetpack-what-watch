package com.rasmuskard.whatwatch.ui.trailer

import android.content.Context
import android.net.TrafficStats
import android.os.Process
import android.os.SystemClock
import android.util.Log
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView

enum class WarmMode {
  Off,
  Ready,
  Cued,
}

var warmMode = WarmMode.Cued

/** One YouTube player for the activity, started before the trailer screen opens. */
class WarmPlayer(private val context: Context, private val lifecycle: Lifecycle) {
  private var view: YouTubePlayerView? = null

  /** True while no screen shows the player, so the app keeps it attached out of sight. */
  var parked by mutableStateOf(false)
    private set

  internal fun park() {
    if (view != null) parked = true
  }

  private var cued: String? = null

  fun prepare(videoId: String) {
    if (warmMode == WarmMode.Off) return
    val view = view ?: create().also { view = it }
    parked = takenBy == 0
    if (warmMode != WarmMode.Cued || cued == videoId) return
    cued = videoId
    view.whenReady { player ->
      val rx = rxBytes()
      val t0 = SystemClock.elapsedRealtime()
      Log.i(TAG, "cue $videoId")
      player.cueVideo(videoId, 0f)
      player.addListener(
          object : AbstractYouTubePlayerListener() {
            override fun onStateChange(
                youTubePlayer: YouTubePlayer,
                state: PlayerConstants.PlayerState,
            ) {
              if (state == PlayerConstants.PlayerState.VIDEO_CUED) {
                Log.i(TAG, "cued +${SystemClock.elapsedRealtime() - t0}ms")
                youTubePlayer.removeListener(this)
                logBytesLater(rx, "cue $videoId")
              }
            }
          },
      )
    }
  }

  /** The player view, taken out of any parent it had. */
  internal fun view(): YouTubePlayerView {
    val view = view ?: create().also { view = it }
    (view.parent as? ViewGroup)?.removeView(view)
    return view
  }

  internal var takenBy = 0

  internal fun take(): YouTubePlayerView {
    takenBy++
    parked = false
    return if (warmMode == WarmMode.Off) create() else view()
  }

  internal fun giveBack() {
    takenBy--
    if (takenBy == 0) park()
  }

  private fun create(): YouTubePlayerView {
    val t0 = SystemClock.elapsedRealtime()
    val rx = rxBytes()
    return YouTubePlayerView(context).apply {
      Log.i(TAG, "view created +${SystemClock.elapsedRealtime() - t0}ms")
      enableAutomaticInitialization = false
      descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
      lifecycle.addObserver(this)
      initialize(
          object : AbstractYouTubePlayerListener() {
            override fun onReady(youTubePlayer: YouTubePlayer) {
              Log.i(
                  TAG,
                  "ready +${SystemClock.elapsedRealtime() - t0}ms (attached=$isAttachedToWindow)",
              )
              logBytesLater(rx, "init")
            }

            override fun onError(
                youTubePlayer: YouTubePlayer,
                error: PlayerConstants.PlayerError,
            ) {
              Log.i(TAG, "warm player error $error")
            }
          },
          IFramePlayerOptions.Builder(context).controls(0).build(),
      )
    }
  }

  private fun logBytesLater(before: Long, what: String) {
    android.os
        .Handler(android.os.Looper.getMainLooper())
        .postDelayed(
            { Log.i(TAG, "$what: ${(rxBytes() - before) / BYTES_PER_KIB} KiB in 5 s") },
            BYTES_WINDOW_MILLIS,
        )
  }

  private fun rxBytes() = TrafficStats.getUidRxBytes(Process.myUid())
}

/** Prepares trailers ahead of the trailer screen; null where no player is kept, as in previews. */
val LocalWarmPlayer = androidx.compose.runtime.staticCompositionLocalOf<WarmPlayer?> { null }

internal fun YouTubePlayerView.logFirstPlaying(t0: Long) =
    addYouTubePlayerListener(
        object : AbstractYouTubePlayerListener() {
          override fun onStateChange(
              youTubePlayer: YouTubePlayer,
              state: PlayerConstants.PlayerState,
          ) {
            if (state == PlayerConstants.PlayerState.PLAYING) {
              Log.i(TAG, "playing +${SystemClock.elapsedRealtime() - t0}ms")
              youTubePlayer.removeListener(this)
            }
          }
        },
    )

internal const val TAG = "TrailerTiming"
private const val BYTES_PER_KIB = 1024
private const val BYTES_WINDOW_MILLIS = 5_000L

internal fun YouTubePlayerView.whenReady(block: (YouTubePlayer) -> Unit) =
    getYouTubePlayerWhenReady(
        object :
            com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.YouTubePlayerCallback {
          override fun onYouTubePlayer(youTubePlayer: YouTubePlayer) = block(youTubePlayer)
        },
    )
