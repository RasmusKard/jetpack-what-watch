package com.rasmuskard.whatwatch.ui.specimen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.Genre
import com.rasmuskard.whatwatch.data.GenreChoice
import com.rasmuskard.whatwatch.ui.component.AppButton
import com.rasmuskard.whatwatch.ui.component.GenrePicker
import com.rasmuskard.whatwatch.ui.theme.ScreenFrame
import com.rasmuskard.whatwatch.ui.theme.Spacing

@Composable
fun GenrePickerSpecimen(modifier: Modifier = Modifier) {
  var choices by remember { mutableStateOf(emptyMap<Genre, GenreChoice>()) }
  val focusRequester = remember { FocusRequester() }
  LaunchedEffect(Unit) { focusRequester.requestFocus() }
  ScreenFrame(modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
      AppButton(stringResource(R.string.specimen_button_above), onClick = {})
      val matchCount =
          pluralStringResource(
              R.plurals.filters_match_count,
              SAMPLE_MATCH_COUNT,
              SAMPLE_MATCH_COUNT,
          )
      GenrePicker(
          choices,
          { matchCount },
          onChoiceChange = { genre, choice -> choices = choices + (genre to choice) },
          onClear = { choices = emptyMap() },
          modifier = Modifier.focusRequester(focusRequester),
      )
      AppButton(stringResource(R.string.specimen_button_below), onClick = {})
    }
  }
}

private const val SAMPLE_MATCH_COUNT = 8402
