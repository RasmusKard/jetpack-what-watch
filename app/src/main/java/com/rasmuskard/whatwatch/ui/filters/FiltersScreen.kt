package com.rasmuskard.whatwatch.ui.filters

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.AllGenres
import com.rasmuskard.whatwatch.data.Bounds
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.TitleKinds
import com.rasmuskard.whatwatch.ui.component.AppButton
import com.rasmuskard.whatwatch.ui.component.GenrePicker
import com.rasmuskard.whatwatch.ui.component.RangeAxis
import com.rasmuskard.whatwatch.ui.component.RangeControl
import com.rasmuskard.whatwatch.ui.component.ToggleChip
import com.rasmuskard.whatwatch.ui.component.VotesSlider
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import com.rasmuskard.whatwatch.ui.theme.ScreenFrame
import com.rasmuskard.whatwatch.ui.theme.Spacing
import java.time.Year

private const val FIRST_YEAR = 1894
private const val MAX_VOTES = 200_000
private const val VOTES_STEP = 5_000

private val RatingAxis = RangeAxis(values = 0..100, valueText = { "${it / 10}.${it % 10}" })

private val FocusGrowthRoom = Spacing.sm

@Composable
fun FiltersRoute(
    onRoll: (Filters) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FiltersViewModel = hiltViewModel(),
) {
  val filters by viewModel.filters.collectAsStateWithLifecycle()
  FiltersScreen(
      filters = filters,
      newestYear = remember { Year.now().value },
      onFiltersChange = viewModel::update,
      onRoll = { onRoll(filters) },
      modifier = modifier,
  )
}

@Composable
fun FiltersScreen(
    filters: Filters,
    newestYear: Int,
    onFiltersChange: (Filters) -> Unit,
    onRoll: () -> Unit,
    modifier: Modifier = Modifier,
) {
  val firstFocus = remember { FocusRequester() }
  LaunchedEffect(Unit) { firstFocus.requestFocus() }
  val yearAxis = remember(newestYear) { RangeAxis(FIRST_YEAR..newestYear, Int::toString) }
  ScreenFrame(modifier) {
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(FocusGrowthRoom),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
      KindsSection(filters.kinds, firstFocus) { onFiltersChange(filters.copy(kinds = it)) }
      BoundsControl(stringResource(R.string.filters_rating), RatingAxis, filters.ratingTenths) {
        onFiltersChange(filters.copy(ratingTenths = it))
      }
      BoundsControl(stringResource(R.string.filters_year), yearAxis, filters.years) {
        onFiltersChange(filters.copy(years = it))
      }
      FilterSection(stringResource(R.string.filters_votes)) {
        VotesSlider(
            filters.minVotes,
            onVotesChange = { onFiltersChange(filters.copy(minVotes = it)) },
            range = 0..MAX_VOTES,
            step = VOTES_STEP,
        )
      }
      FilterSection(stringResource(R.string.filters_genres)) {
        GenrePicker(
            AllGenres,
            filters.genres,
            onChoiceChange = { genre, choice ->
              onFiltersChange(filters.copy(genres = filters.genres + (genre to choice)))
            },
            onClear = { onFiltersChange(filters.copy(genres = emptyMap())) },
        )
      }
      AppButton(stringResource(R.string.filters_roll), onClick = onRoll)
      AppButton(
          stringResource(R.string.filters_reset),
          onClick = { onFiltersChange(Filters.Default) },
      )
    }
  }
}

@Composable
private fun FilterSection(label: String, content: @Composable ColumnScope.() -> Unit) {
  Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
    Text(
        label,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    content()
  }
}

@Composable
private fun KindsSection(
    kinds: TitleKinds,
    firstFocus: FocusRequester,
    onKindsChange: (TitleKinds) -> Unit,
) {
  FilterSection(stringResource(R.string.filters_type)) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
      KindChip(
          R.string.filters_movies,
          TitleKinds.Movies,
          kinds,
          onKindsChange,
          Modifier.focusRequester(firstFocus),
      )
      KindChip(R.string.filters_tv_shows, TitleKinds.Shows, kinds, onKindsChange)
    }
  }
}

@Composable
private fun KindChip(
    @StringRes label: Int,
    kind: TitleKinds,
    kinds: TitleKinds,
    onKindsChange: (TitleKinds) -> Unit,
    modifier: Modifier = Modifier,
) {
  val on = kinds == kind || kinds == TitleKinds.Both
  ToggleChip(
      stringResource(label),
      selected = on,
      onClick = {
        val other = if (kind == TitleKinds.Movies) TitleKinds.Shows else TitleKinds.Movies
        onKindsChange(
            when {
              kinds == TitleKinds.Both -> other
              on -> kind
              else -> TitleKinds.Both
            },
        )
      },
      modifier = modifier,
  )
}

@Composable
private fun BoundsControl(
    label: String,
    axis: RangeAxis,
    bounds: Bounds,
    onBoundsChange: (Bounds) -> Unit,
) {
  val edges = axis.values
  RangeControl(
      label = label,
      axis = axis,
      range = (bounds.min ?: edges.first)..(bounds.max ?: edges.last),
      onRangeChange = { range ->
        onBoundsChange(
            Bounds(
                min = range.first.takeIf { it != edges.first },
                max = range.last.takeIf { it != edges.last },
            ),
        )
      },
  )
}

@Preview(device = Devices.TV_1080p)
@Composable
internal fun FiltersScreenPreview() {
  AppTheme {
    FiltersScreen(
        Filters.Default,
        newestYear = 2026,
        onFiltersChange = {},
        onRoll = {},
    )
  }
}
