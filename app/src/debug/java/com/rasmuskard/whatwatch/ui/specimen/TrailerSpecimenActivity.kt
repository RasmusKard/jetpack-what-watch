package com.rasmuskard.whatwatch.ui.specimen

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.rasmuskard.whatwatch.ui.trailer.Trailer
import com.rasmuskard.whatwatch.ui.trailer.TrailerRoute
import com.rasmuskard.whatwatch.ui.trailer.WarmMode
import com.rasmuskard.whatwatch.ui.trailer.WarmPlayer
import com.rasmuskard.whatwatch.ui.trailer.warmMode
import com.rasmuskard.whatwatch.ui.trailer.youtubeVideoId
import kotlinx.coroutines.delay

/**
 * Plays the trailer at the intent's `url` extra, titled by its `name` and `year` extras. With a
 * `mode` extra (Off, Ready, Cued), warms the player that way for `warmMs` before opening it.
 */
class TrailerSpecimenActivity :
    SpecimenActivity(
        {
          val activity = requireNotNull(LocalActivity.current) as ComponentActivity
          val intent = activity.intent
          val trailer =
              Trailer(
                  intent.getStringExtra("url").orEmpty(),
                  intent.getStringExtra("name") ?: SAMPLE_NAME,
                  intent.getIntExtra("year", SAMPLE_YEAR),
              )
          val warmPlayer = remember {
            warmMode = WarmMode.valueOf(intent.getStringExtra("mode") ?: "Off")
            WarmPlayer(activity, activity.lifecycle)
          }
          var open by remember { mutableStateOf(warmMode == WarmMode.Off) }
          LaunchedEffect(Unit) {
            if (open) return@LaunchedEffect
            youtubeVideoId(trailer.url)?.let(warmPlayer::prepare)
            delay(intent.getLongExtra("warmMs", DEFAULT_WARM_MILLIS))
            open = true
          }
          Box {
            if (warmPlayer.parked) {
              AndroidView(factory = { warmPlayer.view() }, modifier = Modifier.fillMaxSize())
            }
            if (open) TrailerRoute(trailer, warmPlayer, onDone = activity::finish)
          }
        },
    )

private const val SAMPLE_NAME = "The Shawshank Redemption"
private const val SAMPLE_YEAR = 1994
private const val DEFAULT_WARM_MILLIS = 5_000L
