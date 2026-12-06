package com.rasmuskard.whatwatch.ui.trailer

import android.content.ComponentCallbacks2
import android.content.Context
import android.content.res.Configuration
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.YouTubePlayerCallback
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView

/**
 * One YouTube player for the activity, kept attached and cued before the trailer screen opens, so
 * the trailer starts at once. Memory pressure or leaving the app releases it, unless it is on
 * screen.
 */
class WarmPlayer(private val context: Context, private val lifecycle: Lifecycle) :
    ComponentCallbacks2 {
  private var slot: Slot by mutableStateOf(Slot.Empty)

  internal val parkedView: YouTubePlayerView?
    get() = (slot as? Slot.Parked)?.view

  /** Starts the player off screen and cues [videoId] in it. Does nothing while it is on screen. */
  fun prepare(videoId: String) {
    var parked =
        when (val current = slot) {
          Slot.Empty -> Slot.Parked(create(), cue = null)
          is Slot.Parked -> current
          is Slot.Showing -> return
        }
    if (parked.cue?.videoId != videoId) {
      parked.view.whenReady { it.cueVideo(videoId, 0f) }
      parked = parked.copy(cue = Cue(videoId, playable = true))
    }
    slot = parked
  }

  /** The player, taken out of its parking spot, for a screen to show until it calls [hide]. */
  fun show(): YouTubePlayerView {
    val showing =
        when (val current = slot) {
          Slot.Empty -> Slot.Showing(create(), cue = null)
          is Slot.Parked -> Slot.Showing(current.view, current.cue)
          is Slot.Showing -> current
        }
    slot = showing
    return showing.view.detached()
  }

  fun hide() {
    val showing = slot as? Slot.Showing ?: return
    slot = Slot.Parked(showing.view, showing.cue)
  }

  /** Whether cueing [videoId] made the player report an error, such as a ban on embedding it. */
  fun isUnplayable(videoId: String) = (slot as? Slot.Player)?.cue == Cue(videoId, playable = false)

  override fun onTrimMemory(level: Int) {
    if (slot is Slot.Parked && level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) release()
  }

  override fun onConfigurationChanged(newConfig: Configuration) = Unit

  @Deprecated("Deprecated in Java") override fun onLowMemory() = Unit

  internal fun release() {
    val view = (slot as? Slot.Player)?.view ?: return
    slot = Slot.Empty
    lifecycle.removeObserver(view)
    view.release()
  }

  private fun create(): YouTubePlayerView =
      YouTubePlayerView(context).apply {
        enableAutomaticInitialization = false
        descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        lifecycle.addObserver(this)
        initialize(
            object : AbstractYouTubePlayerListener() {
              override fun onError(
                  youTubePlayer: YouTubePlayer,
                  error: PlayerConstants.PlayerError,
              ) {
                val parked = slot as? Slot.Parked ?: return
                parked.cue?.let { slot = parked.copy(cue = it.copy(playable = false)) }
              }
            },
            IFramePlayerOptions.Builder(context).controls(0).build(),
        )
      }
}

private sealed interface Slot {
  data object Empty : Slot

  sealed interface Player : Slot {
    val view: YouTubePlayerView
    val cue: Cue?
  }

  data class Parked(override val view: YouTubePlayerView, override val cue: Cue?) : Player

  data class Showing(override val view: YouTubePlayerView, override val cue: Cue?) : Player
}

private data class Cue(val videoId: String, val playable: Boolean)

/** A [WarmPlayer] for this activity, released with the composition. */
@Composable
fun rememberWarmPlayer(): WarmPlayer {
  val context = LocalContext.current
  val lifecycle = LocalLifecycleOwner.current.lifecycle
  val warmPlayer = remember(context, lifecycle) { WarmPlayer(context, lifecycle) }
  DisposableEffect(warmPlayer) {
    context.registerComponentCallbacks(warmPlayer)
    onDispose {
      context.unregisterComponentCallbacks(warmPlayer)
      warmPlayer.release()
    }
  }
  return warmPlayer
}

/** Keeps the parked player attached, full size, for the app to draw its screens over. */
@Composable
fun ParkedPlayer(warmPlayer: WarmPlayer, modifier: Modifier = Modifier) {
  val view = warmPlayer.parkedView ?: return
  key(view) { AndroidView(factory = { view.detached() }, modifier = modifier.fillMaxSize()) }
}

/** Prepares trailers ahead of the trailer screen; null where no player is kept, as in previews. */
val LocalWarmPlayer = staticCompositionLocalOf<WarmPlayer?> { null }

internal fun YouTubePlayerView.whenReady(block: (YouTubePlayer) -> Unit) =
    getYouTubePlayerWhenReady(
        object : YouTubePlayerCallback {
          override fun onYouTubePlayer(youTubePlayer: YouTubePlayer) = block(youTubePlayer)
        },
    )

private fun YouTubePlayerView.detached() = apply { (parent as? ViewGroup)?.removeView(this) }
