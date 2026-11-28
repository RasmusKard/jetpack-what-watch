package com.rasmuskard.whatwatch.ui.home

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.ApiError
import com.rasmuskard.whatwatch.data.Title
import com.rasmuskard.whatwatch.data.TitleType
import com.rasmuskard.whatwatch.ui.StatusMessage
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import com.rasmuskard.whatwatch.ui.theme.ScreenFrame
import com.rasmuskard.whatwatch.ui.theme.Spacing

@Composable
fun HomeRoute(modifier: Modifier = Modifier, viewModel: HomeViewModel = hiltViewModel()) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  HomeScreen(state = state, modifier = modifier)
}

@Composable
fun HomeScreen(state: HomeUiState, modifier: Modifier = Modifier) {
  ScreenFrame(modifier) {
    when (state) {
      HomeUiState.Loading -> StatusMessage(stringResource(R.string.loading_titles))
      is HomeUiState.Error -> StatusMessage(stringResource(state.error.message))
      is HomeUiState.Titles ->
          Row(horizontalArrangement = Arrangement.spacedBy(Spacing.lg)) {
            state.titles.chunked(((state.titles.size + 1) / 2).coerceAtLeast(1)).forEach { half ->
              Column(Modifier.weight(1f)) { half.forEach { TitleLine(it) } }
            }
          }
    }
  }
}

@Composable
private fun TitleLine(title: Title) {
  Text(
      text =
          stringResource(
              R.string.title_line,
              title.name,
              title.year,
              stringResource(title.type.label),
              title.rating,
              pluralStringResource(R.plurals.votes, title.votes, title.votes),
              title.genres.joinToString(", ").ifEmpty { stringResource(R.string.no_genres) },
          ),
      style = MaterialTheme.typography.bodyLarge,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
  )
}

private val TitleType.label: Int
  @StringRes
  get() =
      when (this) {
        TitleType.Movie -> R.string.title_type_movie
        TitleType.TvSeries -> R.string.title_type_tv_series
        TitleType.TvMovie -> R.string.title_type_tv_movie
        TitleType.TvMiniSeries -> R.string.title_type_tv_mini_series
        TitleType.TvSpecial -> R.string.title_type_tv_special
      }

private val ApiError.message: Int
  @StringRes
  get() =
      when (this) {
        ApiError.Unreachable -> R.string.error_unreachable
        ApiError.RateLimited -> R.string.error_rate_limited
        ApiError.Unexpected -> R.string.error_unexpected
      }

@Preview(device = Devices.TV_1080p)
@Composable
internal fun HomeScreenPreview() {
  AppTheme { HomeScreen(HomeUiState.Loading) }
}
