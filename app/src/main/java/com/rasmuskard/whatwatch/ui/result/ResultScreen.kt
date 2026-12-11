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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.Genre
import com.rasmuskard.whatwatch.data.Title
import com.rasmuskard.whatwatch.data.TitleId
import com.rasmuskard.whatwatch.data.TitleType
import com.rasmuskard.whatwatch.ui.advice
import com.rasmuskard.whatwatch.ui.component.ButtonKind
import com.rasmuskard.whatwatch.ui.component.LargeButton
import com.rasmuskard.whatwatch.ui.component.Poster
import com.rasmuskard.whatwatch.ui.component.PosterSlot
import com.rasmuskard.whatwatch.ui.component.RoundIconButton
import com.rasmuskard.whatwatch.ui.component.TitleFactsPlaceholder
import com.rasmuskard.whatwatch.ui.component.TitleText
import com.rasmuskard.whatwatch.ui.openUrl
import com.rasmuskard.whatwatch.ui.problem
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import com.rasmuskard.whatwatch.ui.theme.Palette
import com.rasmuskard.whatwatch.ui.theme.ScreenFrame
import com.rasmuskard.whatwatch.ui.theme.Spacing
import com.rasmuskard.whatwatch.ui.trailer.LocalWarmPlayer
import com.rasmuskard.whatwatch.ui.trailer.Trailer
import com.rasmuskard.whatwatch.ui.trailer.youtubeVideoId
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

data class ResultActions(
    val onRollAgain: () -> Unit,
    val onPrevious: () -> Unit,
    val onNext: () -> Unit,
    val onOpenLink: (ResultLink, url: String, Title) -> Unit,
    val onChangeFilters: () -> Unit,
    val onToggleWatchlist: (Title) -> Unit,
    val onToggleNotSuggested: (Title) -> Unit,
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
  val context = LocalContext.current
  var plexFailed by remember(state.index) { mutableStateOf(false) }
  var openedLink by rememberSaveable(state.index) { mutableStateOf<ResultLink?>(null) }
  val latestOnChangeFilters by rememberUpdatedState(onChangeFilters)
  if (state.last == ResultPage.SessionFull) LaunchedEffect(Unit) { latestOnChangeFilters() }
  val warmPlayer = LocalWarmPlayer.current
  val lifecycle = LocalLifecycleOwner.current.lifecycle
  val trailerUrl = (state.page as? ResultPage.Showing)?.trailerUrl
  LaunchedEffect(warmPlayer, trailerUrl) {
    val videoId = trailerUrl?.let(::youtubeVideoId)
    if (warmPlayer == null || videoId == null) return@LaunchedEffect
    delay(TrailerWarmDelay)
    lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { warmPlayer.prepare(videoId) }
  }
  ResultScreen(
      state = state,
      openedLink = openedLink,
      plexFailed = plexFailed,
      actions =
          ResultActions(
              onRollAgain = viewModel::rollAgain,
              onPrevious = { viewModel.step(-1) },
              onNext = { viewModel.step(1) },
              onOpenLink = { link, url, title ->
                openedLink = link
                when (link) {
                  ResultLink.Trailer -> onWatchTrailer(Trailer(url, title.name, title.year))
                  ResultLink.Plex -> plexFailed = !context.openUrl(url)
                }
              },
              onChangeFilters = onChangeFilters,
              onToggleWatchlist = { viewModel.toggleWatchlist(it.id) },
              onToggleNotSuggested = { viewModel.toggleNotSuggested(it.id) },
          ),
      modifier = modifier,
  )
}

/**
 * Up and down only call [ResultActions.onPrevious] and [ResultActions.onNext]; left and right move
 * between the buttons. Each page starts with focus on the button of [openedLink] when it shows one,
 * and on its first button otherwise.
 */
@Composable
fun ResultScreen(
    state: ResultUiState,
    openedLink: ResultLink?,
    plexFailed: Boolean,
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
      Page(state, openedLink, plexFailed, actions) { History(state) }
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
    openedLink: ResultLink?,
    plexFailed: Boolean,
    actions: ResultActions,
    history: @Composable () -> Unit,
) {
  when (val page = state.page) {
    is ResultPage.Showing ->
        ShownTitle(page, openedLink, state.marksOf(page.title), actions) {
          if (plexFailed) {
            Text(
                stringResource(R.string.result_no_plex_app),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.labelMedium,
            )
          } else {
            history()
          }
        }
    is ResultPage.Status -> StatusPage(page, actions, history)
  }
}

@Composable
private fun ShownTitle(
    page: ResultPage.Showing,
    openedLink: ResultLink?,
    marks: TitleMarks,
    actions: ResultActions,
    history: @Composable () -> Unit,
) {
  val title = page.title
  var named by remember { mutableStateOf<ButtonName?>(null) }
  PageLayout(
      poster = {
        Poster(title.posterUrl, stringResource(R.string.result_poster, title.name))
      },
      details = { TitleText(title, Modifier.weight(1f, fill = false)) },
      buttons = {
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
        fun Modifier.naming(name: ButtonName?) = onFocusChanged { if (it.isFocused) named = name }
        LargeButton(
            stringResource(R.string.result_roll_again),
            actions.onRollAgain,
            Modifier.initialFocus(null).naming(null),
            kind = ButtonKind.Main,
            icon = R.drawable.ic_roll_die,
        )
        links.forEach { (link, url) ->
          key(link) {
            RoundIconButton(
                link.icon,
                stringResource(link.label),
                onClick = { actions.onOpenLink(link, url, title) },
                modifier = Modifier.initialFocus(link).naming(ButtonName.Link(link)),
                tint = link.tint,
            )
          }
        }
        RoundIconButton(
            if (marks.watchlisted) R.drawable.ic_bookmark_added else R.drawable.ic_bookmark_add,
            stringResource(ButtonName.Watchlist.label(marks)),
            onClick = { actions.onToggleWatchlist(title) },
            modifier = Modifier.naming(ButtonName.Watchlist),
        )
        RoundIconButton(
            if (marks.notSuggested) R.drawable.ic_eye_off_filled else R.drawable.ic_eye_off,
            stringResource(ButtonName.DontSuggest.label(marks)),
            onClick = { actions.onToggleNotSuggested(title) },
            modifier = Modifier.naming(ButtonName.DontSuggest),
        )
      },
      history = {
        Column {
          ButtonCaption(named?.label(marks))
          Spacer(Modifier.height(Spacing.xs))
          history()
        }
      },
  )
}

private val StrayPressTime = 500.milliseconds
private val TrailerWarmDelay = 500.milliseconds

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
        openedLink = null,
        plexFailed = false,
        actions =
            ResultActions(
                onRollAgain = {},
                onPrevious = {},
                onNext = {},
                onOpenLink = { _, _, _ -> },
                onChangeFilters = {},
                onToggleWatchlist = {},
                onToggleNotSuggested = {},
            ),
    )
  }
}
