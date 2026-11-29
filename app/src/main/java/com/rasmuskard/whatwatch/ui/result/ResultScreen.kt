package com.rasmuskard.whatwatch.ui.result

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.Title
import com.rasmuskard.whatwatch.data.TitleId
import com.rasmuskard.whatwatch.data.TitleType
import com.rasmuskard.whatwatch.ui.StatusMessage
import com.rasmuskard.whatwatch.ui.component.AppButton
import com.rasmuskard.whatwatch.ui.component.Poster
import com.rasmuskard.whatwatch.ui.component.TitleText
import com.rasmuskard.whatwatch.ui.problem
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import com.rasmuskard.whatwatch.ui.theme.ScreenFrame
import com.rasmuskard.whatwatch.ui.theme.Spacing

private val PosterWidth = 280.dp

enum class ResultLink(@StringRes val noAppMessage: Int) {
  Trailer(R.string.result_no_youtube_app),
  Plex(R.string.result_no_plex_app),
}

@Composable
fun ResultRoute(
    filters: Filters,
    modifier: Modifier = Modifier,
    viewModel: ResultViewModel =
        hiltViewModel<ResultViewModel, ResultViewModel.Factory> { it.create(filters) },
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  var failedLink by remember { mutableStateOf<ResultLink?>(null) }
  ResultScreen(
      state = state,
      failedLink = failedLink,
      onRollAgain = {
        failedLink = null
        viewModel.rollAgain()
      },
      onOpenLink = { link, url -> failedLink = link.takeUnless { context.openUrl(url) } },
      modifier = modifier,
  )
}

private fun Context.openUrl(url: String): Boolean =
    try {
      startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
      true
    } catch (_: ActivityNotFoundException) {
      false
    }

@Composable
fun ResultScreen(
    state: ResultUiState,
    failedLink: ResultLink?,
    onRollAgain: () -> Unit,
    onOpenLink: (ResultLink, url: String) -> Unit,
    modifier: Modifier = Modifier,
) {
  ScreenFrame(modifier) {
    when (state) {
      ResultUiState.Loading -> StatusMessage(stringResource(R.string.loading_titles))
      ResultUiState.NoMatch -> StatusMessage(stringResource(R.string.result_no_match))
      is ResultUiState.Failed ->
          StatusMessage(stringResource(state.error.problem)) {
            InitiallyFocusedButton(stringResource(R.string.result_try_again), onRollAgain)
          }
      is ResultUiState.Showing -> ShownTitle(state, failedLink, onRollAgain, onOpenLink)
    }
  }
}

@Composable
private fun ShownTitle(
    state: ResultUiState.Showing,
    failedLink: ResultLink?,
    onRollAgain: () -> Unit,
    onOpenLink: (ResultLink, url: String) -> Unit,
) {
  val title = state.title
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
      TitleText(title)
      Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
        InitiallyFocusedButton(stringResource(R.string.result_roll_again), onRollAgain)
        state.trailerUrl?.let {
          AppButton(
              stringResource(R.string.result_watch_trailer),
              onClick = { onOpenLink(ResultLink.Trailer, it) },
          )
        }
        state.plexUrl?.let {
          AppButton(
              stringResource(R.string.result_open_in_plex),
              onClick = { onOpenLink(ResultLink.Plex, it) },
          )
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
        ResultUiState.Showing(
            Title(
                id = TitleId("tt0111161"),
                name = "The Shawshank Redemption",
                type = TitleType.Movie,
                year = 1994,
                runtimeMinutes = 142,
                rating = 9.3,
                votes = 3_100_000,
                genres = listOf("Drama"),
                plot =
                    "A banker sentenced to life for a murder he says he did not commit " +
                        "befriends a fellow prisoner over two decades.",
                posterUrl = null,
                plexUrl = null,
            ),
            plexUrl = null,
            trailerUrl = "https://www.youtube.com/watch?v=example",
        ),
        failedLink = null,
        onRollAgain = {},
        onOpenLink = { _, _ -> },
    )
  }
}
