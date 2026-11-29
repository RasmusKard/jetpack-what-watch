package com.rasmuskard.whatwatch.ui.filters

import androidx.annotation.StringRes
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.res.stringResource
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.AllGenres
import com.rasmuskard.whatwatch.data.Bounds
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.GenreChoice
import com.rasmuskard.whatwatch.data.TitleKinds
import com.rasmuskard.whatwatch.ui.component.GenrePicker
import com.rasmuskard.whatwatch.ui.component.RangeAxis
import com.rasmuskard.whatwatch.ui.component.RangeControl
import com.rasmuskard.whatwatch.ui.component.ToggleChip
import com.rasmuskard.whatwatch.ui.component.VotesSlider
import com.rasmuskard.whatwatch.ui.theme.Spacing
import java.time.Year

private const val FIRST_YEAR = 1894
private const val MAX_VOTES = 200_000
private const val VOTES_STEP = 5_000

private val RatingAxis = RangeAxis(values = 0..100, valueText = { "${it / 10}.${it % 10}" })

private val FocusGrowthRoom = Spacing.sm

@Composable
internal fun FilterColumn(
    filters: Filters,
    onFiltersChange: (Filters) -> Unit,
    rollFocus: FocusRequester,
    modifier: Modifier = Modifier,
) {
  val toRoll = remember(rollFocus) { Modifier.focusProperties { right = rollFocus } }
  val newestYear = remember { Year.now().value }
  val yearAxis = remember(newestYear) { RangeAxis(FIRST_YEAR..newestYear, Int::toString) }
  Column(
      modifier
          .verticalScroll(rememberScrollState())
          .focusRestorer()
          .focusGroup()
          .padding(FocusGrowthRoom),
      verticalArrangement = Arrangement.spacedBy(Spacing.sm),
  ) {
    KindsSection(filters.kinds) { onFiltersChange(filters.copy(kinds = it)) }
    BoundsControl(
        stringResource(R.string.filters_rating),
        RatingAxis,
        filters.ratingTenths,
        onBoundsChange = { onFiltersChange(filters.copy(ratingTenths = it)) },
        modifier = toRoll,
    )
    BoundsControl(
        stringResource(R.string.filters_year),
        yearAxis,
        filters.years,
        onBoundsChange = { onFiltersChange(filters.copy(years = it)) },
        modifier = toRoll,
    )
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
            val genres =
                if (choice == GenreChoice.Off) filters.genres - genre
                else filters.genres + (genre to choice)
            onFiltersChange(filters.copy(genres = genres))
          },
          onClear = { onFiltersChange(filters.copy(genres = emptyMap())) },
          modifier = toRoll,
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
    onKindsChange: (TitleKinds) -> Unit,
) {
  FilterSection(stringResource(R.string.filters_type)) {
    Row(
        Modifier.focusProperties { up = FocusRequester.Cancel },
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
      KindChip(R.string.filters_movies, TitleKinds.Movies, kinds, onKindsChange)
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
  )
}

@Composable
private fun BoundsControl(
    label: String,
    axis: RangeAxis,
    bounds: Bounds,
    onBoundsChange: (Bounds) -> Unit,
    modifier: Modifier = Modifier,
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
      modifier = modifier,
  )
}
