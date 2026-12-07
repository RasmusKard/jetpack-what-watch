package com.rasmuskard.whatwatch.ui.filters

import android.icu.text.CompactDecimalFormat
import android.icu.text.NumberFormat
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.Bounds
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.TitleKinds
import com.rasmuskard.whatwatch.ui.component.FilterIcon
import com.rasmuskard.whatwatch.ui.component.GenrePicker
import com.rasmuskard.whatwatch.ui.component.HalfSide
import com.rasmuskard.whatwatch.ui.component.RangeAxis
import com.rasmuskard.whatwatch.ui.component.RangeControl
import com.rasmuskard.whatwatch.ui.component.RangeFilter
import com.rasmuskard.whatwatch.ui.component.Reel
import com.rasmuskard.whatwatch.ui.component.ReelAny
import com.rasmuskard.whatwatch.ui.component.ReelLook
import com.rasmuskard.whatwatch.ui.component.ReelValue
import com.rasmuskard.whatwatch.ui.component.TypeHalf
import com.rasmuskard.whatwatch.ui.component.VotesWheel
import com.rasmuskard.whatwatch.ui.component.WheelWindow
import com.rasmuskard.whatwatch.ui.component.ratingText
import com.rasmuskard.whatwatch.ui.component.reelLines
import com.rasmuskard.whatwatch.ui.component.rememberDialogLauncher
import com.rasmuskard.whatwatch.ui.theme.Spacing
import java.time.Year

private const val FIRST_YEAR = 1894
private const val MAX_VOTES = 200_000
private const val VOTES_STEP = 5_000
private const val WIDEST_WHOLE_VOTES = 5

private val VotesSteps = 0..MAX_VOTES step VOTES_STEP
private val RatingAxis = RangeAxis(values = 0..100, valueText = ::ratingText)

private val HalfWidth = 76.dp

/**
 * Every filter as a window in one row, all as tall as the tallest: Movies and TV shows as the two
 * halves of Type, then Rating, Year, Votes and Genres as reels, then [roll] as the last window.
 * [filtersFocus] focuses Movies. The genre dialog shows [matchCount] in its heading. Each change
 * calls [onFiltersChange] with how to change the filters.
 */
@Composable
internal fun FilterReels(
    filters: Filters,
    matchCount: () -> String,
    onFiltersChange: ((Filters) -> Filters) -> Unit,
    filtersFocus: FocusRequester,
    roll: @Composable RowScope.() -> Unit,
) {
  Row(
      Modifier.height(IntrinsicSize.Min),
      horizontalArrangement = Arrangement.spacedBy(Spacing.md),
  ) {
    FilterWindows(
        filters,
        matchCount,
        onFiltersChange,
        filtersFocus,
        Modifier.weight(1f).fillMaxHeight(),
    )
    roll()
  }
}

@Composable
private fun FilterWindows(
    filters: Filters,
    matchCount: () -> String,
    onFiltersChange: ((Filters) -> Filters) -> Unit,
    filtersFocus: FocusRequester,
    modifier: Modifier = Modifier,
) {
  val newestYear = remember { Year.now().value }
  val yearAxis =
      remember(newestYear) {
        RangeAxis(
            FIRST_YEAR..newestYear,
            R.string.range_or_later,
            R.string.range_or_earlier,
            Int::toString,
        )
      }
  val ratingLabel = stringResource(R.string.filters_rating)
  val rating = remember(ratingLabel) { RangeFilter(ratingLabel, FilterIcon.Rating, RatingAxis) }
  val yearLabel = stringResource(R.string.filters_year)
  val year = remember(yearLabel, yearAxis) { RangeFilter(yearLabel, FilterIcon.Year, yearAxis) }
  Row(
      modifier.focusRequester(filtersFocus).focusGroup(),
      horizontalArrangement = Arrangement.spacedBy(Spacing.md),
  ) {
    val reel = Modifier.weight(1f).fillMaxHeight()
    Row(Modifier.fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
      val onKindsChange = { kinds: TitleKinds -> onFiltersChange { it.copy(kinds = kinds) } }
      KindHalf(TitleKinds.Movies, filters.kinds, onKindsChange)
      KindHalf(TitleKinds.Shows, filters.kinds, onKindsChange)
    }
    BoundsReel(
        rating,
        filters.ratingTenths,
        onBoundsChange = { bounds -> onFiltersChange { it.copy(ratingTenths = bounds) } },
        reel,
    )
    BoundsReel(
        year,
        filters.years,
        onBoundsChange = { bounds -> onFiltersChange { it.copy(years = bounds) } },
        reel,
    )
    VotesReel(filters.minVotes, { votes -> onFiltersChange { it.copy(minVotes = votes) } }, reel)
    GenrePicker(
        filters.genres,
        matchCount,
        onChoiceChange = { genre, choice -> onFiltersChange { it.withGenre(genre, choice) } },
        onClear = { onFiltersChange { it.copy(genres = emptyMap()) } },
        modifier = reel,
    )
  }
}

@Composable
private fun KindHalf(kind: TitleKinds, kinds: TitleKinds, onKindsChange: (TitleKinds) -> Unit) {
  val on = kinds == kind || kinds == TitleKinds.Both
  val movies = kind == TitleKinds.Movies
  TypeHalf(
      ReelLook(
          stringResource(if (movies) R.string.filters_movies else R.string.filters_tv_shows),
          if (movies) FilterIcon.Movies else FilterIcon.Shows,
          filled = on,
      ),
      side = if (movies) HalfSide.Start else HalfSide.End,
      onClick = {
        val other = if (movies) TitleKinds.Shows else TitleKinds.Movies
        onKindsChange(
            when {
              kinds == TitleKinds.Both -> other
              on -> kind
              else -> TitleKinds.Both
            },
        )
      },
      modifier = Modifier.width(HalfWidth).fillMaxHeight(),
  )
}

@Composable
private fun BoundsReel(
    filter: RangeFilter,
    bounds: Bounds,
    onBoundsChange: (Bounds) -> Unit,
    modifier: Modifier = Modifier,
) {
  val edges = filter.axis.values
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
      modifier = modifier,
  )
}

@Composable
private fun VotesReel(votes: Int, onVotesChange: (Int) -> Unit, modifier: Modifier = Modifier) {
  val dialog = rememberDialogLauncher()
  val label = stringResource(R.string.filters_votes)
  val any = votes == 0
  val words =
      if (any) stringResource(R.string.votes_any)
      else pluralStringResource(R.plurals.votes_or_more, votes, votes)
  val spoken = stringResource(R.string.range_spoken, label, words)
  val template = pluralStringResource(R.plurals.votes_or_more, votes)
  val number = votesNumber(votes)
  Reel(
      ReelLook(label, FilterIcon.Votes, filled = !any),
      onClick = dialog::open,
      modifier.focusRequester(dialog.returnFocus).semantics { contentDescription = spoken },
  ) {
    if (any) ReelAny(words) else ReelValue(reelLines(template, listOf(number)))
  }
  if (dialog.isOpen) {
    WheelWindow(label, FilterIcon.Votes, onClose = dialog::close) { wheelFocus ->
      VotesWheel(
          votes,
          onVotesChange,
          VotesSteps,
          onClose = dialog::close,
          Modifier.focusRequester(wheelFocus),
      )
    }
  }
}

@Composable
private fun votesNumber(votes: Int): String {
  val locale = LocalConfiguration.current.locales[0]
  return remember(votes, locale) {
    val whole = NumberFormat.getIntegerInstance(locale).format(votes)
    if (whole.length <= WIDEST_WHOLE_VOTES) whole
    else
        CompactDecimalFormat.getInstance(locale, CompactDecimalFormat.CompactStyle.SHORT)
            .format(votes)
  }
}
