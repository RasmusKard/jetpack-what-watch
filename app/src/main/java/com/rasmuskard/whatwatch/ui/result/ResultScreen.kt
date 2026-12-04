package com.rasmuskard.whatwatch.ui.result

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.Genre
import com.rasmuskard.whatwatch.data.Title
import com.rasmuskard.whatwatch.data.TitleId
import com.rasmuskard.whatwatch.data.TitleType
import com.rasmuskard.whatwatch.ui.StatusMessage
import com.rasmuskard.whatwatch.ui.component.AppButton
import com.rasmuskard.whatwatch.ui.component.Poster
import com.rasmuskard.whatwatch.ui.component.TitleText
import com.rasmuskard.whatwatch.ui.openUrl
import com.rasmuskard.whatwatch.ui.problem
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import com.rasmuskard.whatwatch.ui.theme.ScreenFrame
import com.rasmuskard.whatwatch.ui.theme.Spacing

private val PosterWidth = 280.dp
private val ArrowSize = 32.dp

data class ResultActions(
    val onRollAgain: () -> Unit,
    val onPrevious: () -> Unit,
    val onNext: () -> Unit,
    val onOpenLink: (ResultLink, url: String) -> Unit,
)

enum class ResultLink(@StringRes val label: Int, @StringRes val noAppMessage: Int) {
  Trailer(R.string.result_watch_trailer, R.string.result_no_youtube_app),
  Plex(R.string.result_open_in_plex, R.string.result_no_plex_app),
}

@Composable
fun ResultRoute(
    filters: Filters,
    onWatchTrailer: (url: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ResultViewModel =
        hiltViewModel<ResultViewModel, ResultViewModel.Factory> { it.create(filters) },
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  var failedLink by remember(state.index) { mutableStateOf<ResultLink?>(null) }
  var openedLink by rememberSaveable(state.index) { mutableStateOf<ResultLink?>(null) }
  ResultScreen(
      state = state,
      openedLink = openedLink,
      failedLink = failedLink,
      actions =
          ResultActions(
              onRollAgain = viewModel::rollAgain,
              onPrevious = viewModel::showPrevious,
              onNext = viewModel::showNext,
              onOpenLink = { link, url ->
                openedLink = link
                when (link) {
                  ResultLink.Trailer -> onWatchTrailer(url)
                  ResultLink.Plex -> failedLink = link.takeUnless { context.openUrl(url) }
                }
              },
          ),
      modifier = modifier,
  )
}

/**
 * Left and right only call [ResultActions.onPrevious] and [ResultActions.onNext]. Each page starts
 * with focus on the button of [openedLink] when it shows one, and on its first button otherwise.
 */
@Composable
fun ResultScreen(
    state: ResultUiState,
    openedLink: ResultLink?,
    failedLink: ResultLink?,
    actions: ResultActions,
    modifier: Modifier = Modifier,
) {
  ScreenFrame(
      modifier
          .onPreviewKeyEvent { event ->
            val step =
                when (event.key) {
                  Key.DirectionLeft -> actions.onPrevious
                  Key.DirectionRight -> actions.onNext
                  else -> return@onPreviewKeyEvent false
                }
            if (event.type == KeyEventType.KeyDown) step()
            true
          }
          .focusable(),
  ) {
    Row(
        Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
      HistoryArrow(R.drawable.result_arrow_previous, R.string.result_previous, state.hasPrevious)
      Box(Modifier.weight(1f)) {
        key(state.index) { Page(state.page, openedLink, failedLink, actions) }
      }
      HistoryArrow(R.drawable.result_arrow_next, R.string.result_next, state.hasNext)
    }
  }
}

@Composable
private fun HistoryArrow(
    @DrawableRes icon: Int,
    @StringRes description: Int,
    shown: Boolean,
) {
  Box(Modifier.size(ArrowSize)) {
    if (shown) {
      Icon(
          painterResource(icon),
          contentDescription = stringResource(description),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun Page(
    page: ResultPage,
    openedLink: ResultLink?,
    failedLink: ResultLink?,
    actions: ResultActions,
) {
  when (page) {
    ResultPage.Loading -> StatusMessage(stringResource(R.string.loading_titles))
    ResultPage.NoMatch -> StatusMessage(stringResource(R.string.result_no_match))
    is ResultPage.Failed ->
        StatusMessage(stringResource(page.error.problem)) {
          InitiallyFocusedButton(stringResource(R.string.result_try_again), actions.onRollAgain)
        }
    is ResultPage.Showing -> ShownTitle(page, openedLink, failedLink, actions)
  }
}

@Composable
private fun ShownTitle(
    page: ResultPage.Showing,
    openedLink: ResultLink?,
    failedLink: ResultLink?,
    actions: ResultActions,
) {
  val title = page.title
  val links =
      listOfNotNull(
          page.trailerUrl?.let { ResultLink.Trailer to it },
          page.plexUrl?.let { ResultLink.Plex to it },
      )
  val focused = openedLink.takeIf { opened -> links.any { it.first == opened } }
  val focusRequester = remember { FocusRequester() }
  LaunchedEffect(Unit) { focusRequester.requestFocus() }
  fun Modifier.initialFocus(link: ResultLink?) =
      if (link == focused) focusRequester(focusRequester) else this
  Row(
      Modifier.fillMaxSize(),
      horizontalArrangement = Arrangement.spacedBy(Spacing.xxl),
      verticalAlignment = Alignment.CenterVertically,
  ) {
    Poster(
        title.posterUrl,
        stringResource(R.string.result_poster, title.name),
        Modifier.width(PosterWidth),
    )
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xl)) {
      TitleText(title, Modifier.weight(1f, fill = false))
      Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        AppButton(
            stringResource(R.string.result_roll_again),
            actions.onRollAgain,
            Modifier.initialFocus(null),
        )
        links.forEach { (link, url) ->
          key(link) {
            AppButton(
                stringResource(link.label),
                onClick = { actions.onOpenLink(link, url) },
                modifier = Modifier.initialFocus(link),
            )
          }
        }
      }
      failedLink?.let {
        Text(
            stringResource(it.noAppMessage),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
      }
    }
  }
}

@Composable
private fun InitiallyFocusedButton(text: String, onClick: () -> Unit) {
  val focusRequester = remember { FocusRequester() }
  LaunchedEffect(Unit) { focusRequester.requestFocus() }
  AppButton(text, onClick, Modifier.focusRequester(focusRequester))
}

@Preview(device = Devices.TV_1080p)
@Composable
internal fun ResultScreenPreview() {
  AppTheme {
    ResultScreen(
        ResultUiState(
            listOf(
                ResultPage.Showing(
                    Title(
                        id = TitleId("tt0111161"),
                        name = "The Shawshank Redemption",
                        type = TitleType.Movie,
                        year = 1994,
                        runtimeMinutes = 142,
                        rating = 9.3,
                        votes = 3_100_000,
                        genres = listOf(Genre.Drama),
                        plot =
                            "A banker sentenced to life for a murder he says he did not commit " +
                                "befriends a fellow prisoner over two decades.",
                        posterUrl = null,
                        plexUrl = null,
                    ),
                    plexUrl = null,
                    trailerUrl = "https://www.youtube.com/watch?v=example",
                ),
            ),
            last = null,
            index = 0,
        ),
        openedLink = null,
        failedLink = null,
        actions =
            ResultActions(onRollAgain = {}, onPrevious = {}, onNext = {}, onOpenLink = { _, _ -> }),
    )
  }
}
