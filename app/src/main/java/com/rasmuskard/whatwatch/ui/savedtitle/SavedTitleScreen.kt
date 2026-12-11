package com.rasmuskard.whatwatch.ui.savedtitle

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rasmuskard.whatwatch.data.Mark
import com.rasmuskard.whatwatch.data.Title
import com.rasmuskard.whatwatch.ui.result.ResultPage
import com.rasmuskard.whatwatch.ui.result.TitleActions
import com.rasmuskard.whatwatch.ui.result.TitleMarks
import com.rasmuskard.whatwatch.ui.result.TitleView
import com.rasmuskard.whatwatch.ui.result.rememberLinkOpener
import com.rasmuskard.whatwatch.ui.result.titleMarks
import com.rasmuskard.whatwatch.ui.theme.ScreenFrame
import com.rasmuskard.whatwatch.ui.trailer.Trailer

@Composable
fun SavedTitleRoute(
    title: Title,
    onWatchTrailer: (Trailer) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SavedTitleViewModel = hiltViewModel(),
) {
  val marks by viewModel.marks.collectAsStateWithLifecycle()
  SavedTitleScreen(
      title,
      marks.titleMarks(title.id),
      onToggle = { viewModel.toggle(it, title.id) },
      onWatchTrailer = onWatchTrailer,
      modifier = modifier,
  )
}

/** [title] with the links it has, and nothing to step to: Up and Down do nothing. */
@Composable
internal fun SavedTitleScreen(
    title: Title,
    marks: TitleMarks,
    onToggle: (Mark) -> Unit,
    onWatchTrailer: (Trailer) -> Unit,
    modifier: Modifier = Modifier,
) {
  val links = rememberLinkOpener(title.id, title.trailerUrl, onWatchTrailer)
  ScreenFrame(
      modifier.onPreviewKeyEvent { it.key == Key.DirectionUp || it.key == Key.DirectionDown },
  ) {
    TitleView(
        ResultPage.Showing(title, title.plexUrl, title.trailerUrl),
        marks,
        links.status,
        TitleActions(
            onOpenLink = links.open,
            onToggleWatchlist = { onToggle(Mark.Watchlist) },
            onToggleNotSuggested = { onToggle(Mark.NotSuggested) },
        ),
    )
  }
}
