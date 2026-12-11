package com.rasmuskard.whatwatch.ui.savedtitle

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import com.rasmuskard.whatwatch.navigation.Route
import com.rasmuskard.whatwatch.ui.result.ResultPage
import com.rasmuskard.whatwatch.ui.result.TitleActions
import com.rasmuskard.whatwatch.ui.result.TitleMarks
import com.rasmuskard.whatwatch.ui.result.TitleView
import com.rasmuskard.whatwatch.ui.result.rememberLinkOpener
import com.rasmuskard.whatwatch.ui.theme.ScreenFrame
import com.rasmuskard.whatwatch.ui.trailer.Trailer

/**
 * The saved title of [route] with the links it has, and nothing to step to: Up and Down do nothing.
 * Its watchlist and Don't suggest again buttons toggle marks kept on this screen only.
 */
@Composable
fun SavedTitleScreen(
    route: Route.SavedTitle,
    onWatchTrailer: (Trailer) -> Unit,
    modifier: Modifier = Modifier,
) {
  val title = route.title
  var watchlisted by rememberSaveable { mutableStateOf(route.watchlisted) }
  var notSuggested by rememberSaveable { mutableStateOf(route.notSuggested) }
  val links = rememberLinkOpener(title.id, title.trailerUrl, onWatchTrailer)
  ScreenFrame(
      modifier.onPreviewKeyEvent { it.key == Key.DirectionUp || it.key == Key.DirectionDown },
  ) {
    TitleView(
        ResultPage.Showing(title, title.plexUrl, title.trailerUrl),
        TitleMarks(watchlisted, notSuggested),
        links.status,
        TitleActions(
            onOpenLink = links.open,
            onToggleWatchlist = { watchlisted = !watchlisted },
            onToggleNotSuggested = { notSuggested = !notSuggested },
        ),
    )
  }
}
