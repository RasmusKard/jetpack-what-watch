package com.rasmuskard.whatwatch.ui.filters

import androidx.annotation.StringRes
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.unit.Dp
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.Bounds
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.Genre
import com.rasmuskard.whatwatch.data.TitleKinds
import com.rasmuskard.whatwatch.ui.component.FilterIcon
import com.rasmuskard.whatwatch.ui.component.GenrePicker
import com.rasmuskard.whatwatch.ui.component.LabelledField
import com.rasmuskard.whatwatch.ui.component.RangeAxis
import com.rasmuskard.whatwatch.ui.component.RangeControl
import com.rasmuskard.whatwatch.ui.component.RangeFilter
import com.rasmuskard.whatwatch.ui.component.ToggleChip
import com.rasmuskard.whatwatch.ui.component.VotesSlider
import com.rasmuskard.whatwatch.ui.component.labelWidth
import com.rasmuskard.whatwatch.ui.component.ratingText
import com.rasmuskard.whatwatch.ui.theme.Spacing
import java.time.Year

private const val FIRST_YEAR = 1894
private const val MAX_VOTES = 200_000
private const val VOTES_STEP = 5_000

private val RatingAxis = RangeAxis(values = 0..100, valueText = ::ratingText)

internal val FilterColumnFocusRoom = Spacing.sm

@Composable
internal fun FiltersSide(
    filters: Filters,
    onFiltersChange: (Filters) -> Unit,
    rollFocus: FocusRequester,
    modifier: Modifier = Modifier,
) {
  Column(modifier) {
    FilterColumn(filters, onFiltersChange, rollFocus, Modifier.weight(1f))
    LanguageToggle(
        Modifier.padding(FilterColumnFocusRoom).focusProperties { right = rollFocus },
    )
  }
}

@Composable
private fun FilterColumn(
    filters: Filters,
    onFiltersChange: (Filters) -> Unit,
    rollFocus: FocusRequester,
    modifier: Modifier = Modifier,
) {
  val toRoll = remember(rollFocus) { Modifier.focusProperties { right = rollFocus } }
  val newestYear = remember { Year.now().value }
  val yearAxis = remember(newestYear) { RangeAxis(FIRST_YEAR..newestYear, Int::toString) }
  val type = stringResource(R.string.filters_type)
  val rating = stringResource(R.string.filters_rating)
  val year = stringResource(R.string.filters_year)
  val votes = stringResource(R.string.filters_votes)
  val genres = stringResource(R.string.filters_genres)
  val captionWidth = labelWidth(listOf(type, rating, year, votes, genres))
  Column(
      modifier
          .verticalScroll(rememberScrollState())
          .focusRestorer()
          .focusGroup()
          .padding(FilterColumnFocusRoom),
      verticalArrangement = Arrangement.spacedBy(Spacing.sm),
  ) {
    LabelledField(type, captionWidth) {
      KindsSection(filters.kinds) { onFiltersChange(filters.copy(kinds = it)) }
    }
    BoundsField(
        RangeFilter(rating, FilterIcon.Rating, RatingAxis),
        captionWidth,
        filters.ratingTenths,
        toRoll,
    ) {
      onFiltersChange(filters.copy(ratingTenths = it))
    }
    BoundsField(RangeFilter(year, FilterIcon.Year, yearAxis), captionWidth, filters.years, toRoll) {
      onFiltersChange(filters.copy(years = it))
    }
    LabelledField(votes, captionWidth) {
      VotesSlider(
          filters.minVotes,
          onVotesChange = { onFiltersChange(filters.copy(minVotes = it)) },
          range = 0..MAX_VOTES,
          step = VOTES_STEP,
      )
    }
    LabelledField(genres, captionWidth) {
      GenrePicker(
          Genre.entries,
          filters.genres,
          onChoiceChange = { genre, choice -> onFiltersChange(filters.withGenre(genre, choice)) },
          onClear = { onFiltersChange(filters.copy(genres = emptyMap())) },
          modifier = toRoll,
      )
    }
  }
}

@Composable
private fun KindsSection(
    kinds: TitleKinds,
    onKindsChange: (TitleKinds) -> Unit,
) {
  Row(
      Modifier.focusProperties { up = FocusRequester.Cancel },
      horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
  ) {
    KindChip(R.string.filters_movies, TitleKinds.Movies, kinds, onKindsChange)
    KindChip(R.string.filters_tv_shows, TitleKinds.Shows, kinds, onKindsChange)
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
private fun BoundsField(
    filter: RangeFilter,
    labelWidth: Dp,
    bounds: Bounds,
    modifier: Modifier = Modifier,
    onBoundsChange: (Bounds) -> Unit,
) {
  val edges = filter.axis.values
  LabelledField(filter.label, labelWidth, modifier) {
    RangeControl(
        filter = filter,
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
}
