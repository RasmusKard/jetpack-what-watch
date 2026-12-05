package com.rasmuskard.whatwatch.ui.specimen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.ui.component.FilterIcon
import com.rasmuskard.whatwatch.ui.component.RangeAxis
import com.rasmuskard.whatwatch.ui.component.RangeControl
import com.rasmuskard.whatwatch.ui.component.RangeFilter
import com.rasmuskard.whatwatch.ui.component.ratingText
import com.rasmuskard.whatwatch.ui.theme.ScreenFrame
import com.rasmuskard.whatwatch.ui.theme.Spacing

private val RatingAxis = RangeAxis(values = 0..100, valueText = ::ratingText)
private val YearAxis =
    RangeAxis(
        values = 1894..2026,
        atLeast = R.string.range_or_later,
        atMost = R.string.range_or_earlier,
        valueText = Int::toString,
    )

@Composable
fun RangeControlSpecimen(modifier: Modifier = Modifier) {
  val ratingFocus = remember { FocusRequester() }
  LaunchedEffect(Unit) { ratingFocus.requestFocus() }
  var rating by remember { mutableStateOf(value = 50..100) }
  var years by remember { mutableStateOf(value = 1965..2026) }
  ScreenFrame(modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
      RangeControl(
          RangeFilter(stringResource(R.string.specimen_rating), FilterIcon.Rating, RatingAxis),
          range = rating,
          onRangeChange = { rating = it },
          modifier = Modifier.focusRequester(ratingFocus),
      )
      RangeControl(
          RangeFilter(stringResource(R.string.specimen_year), FilterIcon.Year, YearAxis),
          range = years,
          onRangeChange = { years = it },
      )
    }
  }
}
