package com.rasmuskard.whatwatch.ui.trailer

import android.webkit.WebView
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** A subtitle track of the playing video, named as YouTube names it. */
@Serializable
data class SubtitleTrack(
    val languageCode: String,
    @SerialName("displayName") val name: String,
    val kind: String = "",
)

/**
 * Lists and shows the subtitle tracks of the video playing in [web]. The player library offers no
 * subtitles API, so these call YouTube's IFrame player object, which the library's player page
 * keeps in its global `player`, through the WebView.
 */
internal class Subtitles(private val web: WebView) {
  /** The tracks of the playing video; empty while YouTube has not sent them, or it has none. */
  suspend fun tracks(): List<SubtitleTrack> = suspendCancellableCoroutine { continuation ->
    web.evaluateJavascript(TRACKS_SCRIPT) { continuation.resume(parseTracks(it)) }
  }

  /** Shows [track], or no subtitles when it is null. */
  fun show(track: SubtitleTrack?) {
    web.evaluateJavascript(showScript(track), null)
  }
}

private const val TRACKS_SCRIPT =
    "(function(){try{return JSON.stringify(player.getOption('captions','tracklist')||[])}" +
        "catch(e){return '[]'}})()"

internal fun showScript(track: SubtitleTrack?): String =
    if (track == null) {
      "player.unloadModule('captions')"
    } else {
      "player.loadModule('captions');" +
          "player.setOption('captions','track',${json.encodeToString(track)})"
    }

/**
 * Reads the tracks from what [TRACKS_SCRIPT] returns through `evaluateJavascript`: a JSON string
 * that holds the track list as JSON. Anything else gives no tracks.
 */
internal fun parseTracks(result: String?): List<SubtitleTrack> =
    try {
      json.decodeFromString<List<SubtitleTrack>>(json.decodeFromString<String>(result ?: "null"))
    } catch (_: SerializationException) {
      emptyList()
    } catch (_: IllegalArgumentException) {
      emptyList()
    }

private val json = Json { ignoreUnknownKeys = true }
