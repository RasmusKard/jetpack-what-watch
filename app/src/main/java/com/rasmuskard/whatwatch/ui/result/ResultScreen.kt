package com.rasmuskard.whatwatch.ui.result

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.Genre
import com.rasmuskard.whatwatch.data.Mark
import com.rasmuskard.whatwatch.data.Title
import com.rasmuskard.whatwatch.data.TitleId
import com.rasmuskard.whatwatch.data.TitleType
import com.rasmuskard.whatwatch.ui.advice
import com.rasmuskard.whatwatch.ui.component.ButtonKind
import com.rasmuskard.whatwatch.ui.component.LargeButton
import com.rasmuskard.whatwatch.ui.component.PosterSlot
import com.rasmuskard.whatwatch.ui.component.TitleFactsPlaceholder
import com.rasmuskard.whatwatch.ui.problem
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import com.rasmuskard.whatwatch.ui.theme.Palette
import com.rasmuskard.whatwatch.ui.theme.ScreenFrame
import com.rasmuskard.whatwatch.ui.theme.Spacing
import com.rasmuskard.whatwatch.ui.trailer.Trailer
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

data class ResultActions(
    val onRollAgain: () -> Unit,
    val onPrevious: () -> Unit,
    val onNext: () -> Unit,
    val onChangeFilters: () -> Unit,
    val title: TitleActions,
)

enum class ResultLink(
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
    val tint: Color? = null,
) {
  Trailer(R.string.result_watch_trailer, R.drawable.ic_play),
  Plex(R.string.result_open_in_plex, R.drawable.ic_plex, Palette.PlexGold),
}

@Composable
fun ResultRoute(
    filters: Filters,
    onWatchTrailer: (Trailer) -> Unit,
    onChangeFilters: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ResultViewModel =
        hiltViewModel<ResultViewModel, ResultViewModel.Factory> { it.create(filters) },
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val latestOnChangeFilters by rememberUpdatedState(onChangeFilters)
  if (state.last == ResultPage.SessionFull) LaunchedEffect(Unit) { latestOnChangeFilters() }
  val links =
      rememberLinkOpener(
          state.index,
          (state.page as? ResultPage.Showing)?.trailerUrl,
          onWatchTrailer,
      )
  ResultScreen(
      state = state,
      links = links.status,
      actions =
          ResultActions(
              onRollAgain = viewModel::rollAgain,
              onPrevious = { viewModel.step(-1) },
              onNext = { viewModel.step(1) },
              onChangeFilters = onChangeFilters,
              title =
                  TitleActions(
                      onOpenLink = links.open,
                      onToggleWatchlist = { viewModel.toggle(Mark.Watchlist, it.id) },
                      onToggleNotSuggested = { viewModel.toggle(Mark.NotSuggested, it.id) },
                  ),
          ),
      modifier = modifier,
  )
}

/**
 * Up and down only call [ResultActions.onPrevious] and [ResultActions.onNext]; left and right move
 * between the buttons. Each page starts with focus on the button of the link [links] last opened
 * when it shows one, and on its first button otherwise.
 */
@Composable
fun ResultScreen(
    state: ResultUiState,
    links: LinkStatus,
    actions: ResultActions,
    modifier: Modifier = Modifier,
) {
  PreloadPoster(state.upcomingPosterUrl)
  ScreenFrame(
      modifier.onPreviewKeyEvent { event ->
        val step =
            when (event.key) {
              Key.DirectionUp -> actions.onPrevious
              Key.DirectionDown -> actions.onNext
              else -> return@onPreviewKeyEvent false
            }
        if (event.type == KeyEventType.KeyDown) step()
        true
      },
  ) {
    key(state.index) {
      Page(state, links, actions) { History(state) }
    }
  }
}

@Composable
private fun PreloadPoster(url: String?) {
  val context = LocalPlatformContext.current
  LaunchedEffect(url) {
    if (url != null) {
      SingletonImageLoader.get(context).enqueue(ImageRequest.Builder(context).data(url).build())
    }
  }
}

@Composable
private fun Page(
    state: ResultUiState,
    links: LinkStatus,
    actions: ResultActions,
    history: @Composable () -> Unit,
) {
  when (val page = state.page) {
    is ResultPage.Showing ->
        TitleView(
            page,
            state.marks.titleMarks(page.title.id),
            links,
            actions.title,
            lead = {
              LargeButton(
                  stringResource(R.string.result_roll_again),
                  actions.onRollAgain,
                  it,
                  kind = ButtonKind.Main,
                  icon = R.drawable.ic_roll_die,
              )
            },
            footer = history,
        )
    is ResultPage.Status -> StatusPage(page, actions, history)
  }
}

private val StrayPressTime = 500.milliseconds

@Composable
private fun StatusPage(
    page: ResultPage.Status,
    actions: ResultActions,
    history: @Composable () -> Unit,
) {
  val settled by
      produceState(false, page) {
        delay(StrayPressTime)
        value = true
      }
  val changeFilters: @Composable (Modifier) -> Unit = {
    LargeButton(
        stringResource(R.string.result_change_filters),
        { if (settled) actions.onChangeFilters() },
        it,
    )
  }
  PageLayout(
      poster = {
        when (page) {
          ResultPage.Loading,
          ResultPage.SessionFull -> PosterSlot(R.drawable.ic_roll_die, dashed = false)
          ResultPage.NoMatch -> PosterSlot(R.drawable.ic_roll_die, dashed = true)
          is ResultPage.Failed -> PosterSlot(R.drawable.ic_wifi_off, dashed = true)
        }
      },
      details = { StatusDetails(page) },
      buttons = {
        if (page is ResultPage.Failed) {
          InitiallyFocused {
            LargeButton(
                stringResource(R.string.result_try_again),
                actions.onRollAgain,
                it,
                kind = ButtonKind.Main,
            )
          }
          changeFilters(Modifier)
        } else {
          InitiallyFocused(changeFilters)
        }
      },
      history = history,
  )
}

@Composable
private fun StatusDetails(page: ResultPage.Status) {
  Column {
    when (page) {
      ResultPage.Loading,
      ResultPage.SessionFull -> {
        Headline(stringResource(R.string.loading_titles), MaterialTheme.typography.displayMedium)
        Spacer(Modifier.height(Spacing.md))
        TitleFactsPlaceholder()
      }
      ResultPage.NoMatch -> Headline(stringResource(R.string.result_no_match))
      is ResultPage.Failed -> {
        Headline(stringResource(page.error.problem))
        page.error.advice?.let {
          Spacer(Modifier.height(Spacing.xs))
          Text(
              stringResource(it),
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun Headline(text: String, style: TextStyle = MaterialTheme.typography.headlineLarge) {
  Text(
      text,
      modifier =
          Modifier.padding(top = Spacing.lg).semantics { liveRegion = LiveRegionMode.Polite },
      style = style,
  )
}

@Composable
private fun InitiallyFocused(button: @Composable (Modifier) -> Unit) {
  val focusRequester = remember { FocusRequester() }
  LaunchedEffect(Unit) { focusRequester.requestFocus() }
  button(Modifier.focusRequester(focusRequester))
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
            upcomingPosterUrl = null,
        ),
        links = LinkStatus(),
        actions =
            ResultActions(
                onRollAgain = {},
                onPrevious = {},
                onNext = {},
                onChangeFilters = {},
                title =
                    TitleActions(
                        onOpenLink = { _, _, _ -> },
                        onToggleWatchlist = {},
                        onToggleNotSuggested = {},
                    ),
            ),
    )
  }
}
