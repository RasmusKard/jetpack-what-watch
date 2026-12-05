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
import com.rasmuskard.whatwatch.data.Genre
import com.rasmuskard.whatwatch.data.TitleKinds
import com.rasmuskard.whatwatch.ui.component.AppDialog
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
import com.rasmuskard.whatwatch.ui.component.VotesSlider
import com.rasmuskard.whatwatch.ui.component.ratingText
import com.rasmuskard.whatwatch.ui.component.reelLines
import com.rasmuskard.whatwatch.ui.component.rememberDialogLauncher
import com.rasmuskard.whatwatch.ui.theme.Spacing
import java.time.Year

private const val FIRST_YEAR = 1894
private const val MAX_VOTES = 200_000
private const val VOTES_STEP = 5_000
private const val WIDEST_WHOLE_VOTES = 5

private val RatingAxis = RangeAxis(values = 0..100, valueText = ::ratingText)

private val HalfWidth = 76.dp

/**
 * Every filter as a window in one row, all as tall as the tallest: Movies and TV shows as the two
 * halves of Type, then Rating, Year, Votes and Genres as reels, then [roll] as the last window.
 * [filtersFocus] focuses the filter that had focus last, or Movies the first time.
 */
@Composable
internal fun FilterReels(
    filters: Filters,
    onFiltersChange: (Filters) -> Unit,
    filtersFocus: FocusRequester,
    modifier: Modifier = Modifier,
    roll: @Composable RowScope.() -> Unit,
) {
  Row(
      modifier.height(IntrinsicSize.Min),
      horizontalArrangement = Arrangement.spacedBy(Spacing.md),
  ) {
    FilterWindows(filters, onFiltersChange, filtersFocus, Modifier.weight(1f).fillMaxHeight())
    roll()
  }
}

@Composable
private fun FilterWindows(
    filters: Filters,
    onFiltersChange: (Filters) -> Unit,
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
  Row(
      modifier.focusRequester(filtersFocus).focusGroup(),
      horizontalArrangement = Arrangement.spacedBy(Spacing.md),
  ) {
    val reel = Modifier.weight(1f).fillMaxHeight()
    Row(Modifier.fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
      KindHalf(TitleKinds.Movies, filters.kinds) { onFiltersChange(filters.copy(kinds = it)) }
      KindHalf(TitleKinds.Shows, filters.kinds) { onFiltersChange(filters.copy(kinds = it)) }
    }
    BoundsReel(
        RangeFilter(stringResource(R.string.filters_rating), FilterIcon.Rating, RatingAxis),
        filters.ratingTenths,
        onBoundsChange = { onFiltersChange(filters.copy(ratingTenths = it)) },
        reel,
    )
    BoundsReel(
        RangeFilter(stringResource(R.string.filters_year), FilterIcon.Year, yearAxis),
        filters.years,
        onBoundsChange = { onFiltersChange(filters.copy(years = it)) },
        reel,
    )
    VotesReel(filters.minVotes, { onFiltersChange(filters.copy(minVotes = it)) }, reel)
    GenrePicker(
        Genre.entries,
        filters.genres,
        onChoiceChange = { genre, choice -> onFiltersChange(filters.withGenre(genre, choice)) },
        onClear = { onFiltersChange(filters.copy(genres = emptyMap())) },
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
          inEffect = on,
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

/**
 * The lowest vote count as a reel. A centre press opens a [VotesSlider] in a dialog, and back
 * closes it.
 */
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
      ReelLook(label, FilterIcon.Votes, inEffect = !any),
      onClick = dialog::open,
      modifier.focusRequester(dialog.returnFocus).semantics { contentDescription = spoken },
  ) {
    if (any) ReelAny(words) else ReelValue(reelLines(template, listOf(number)))
  }
  if (dialog.isOpen) {
    AppDialog(onClose = dialog::close, title = label) { sliderFocus ->
      VotesSlider(
          votes,
          onVotesChange,
          range = 0..MAX_VOTES,
          step = VOTES_STEP,
          modifier = Modifier.focusRequester(sliderFocus),
      )
    }
  }
}

/** [votes] in full while that fits a reel at full size, such as "5,000", and compact past it. */
@Composable
private fun votesNumber(votes: Int): String {
  val locale = LocalConfiguration.current.locales[0]
  val whole = NumberFormat.getIntegerInstance(locale).format(votes)
  return if (whole.length <= WIDEST_WHOLE_VOTES) whole
  else
      CompactDecimalFormat.getInstance(locale, CompactDecimalFormat.CompactStyle.SHORT)
          .format(votes)
}
