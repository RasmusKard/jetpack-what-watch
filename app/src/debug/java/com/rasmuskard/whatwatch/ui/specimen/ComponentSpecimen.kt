package com.rasmuskard.whatwatch.ui.specimen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.ui.component.AppButton
import com.rasmuskard.whatwatch.ui.component.ToggleChip
import com.rasmuskard.whatwatch.ui.theme.ScreenFrame
import com.rasmuskard.whatwatch.ui.theme.Spacing

@Composable
fun ComponentSpecimen(modifier: Modifier = Modifier) {
  ScreenFrame(modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xl)) {
      SpecimenSection(stringResource(R.string.specimen_button)) { ButtonSamples() }
      SpecimenSection(stringResource(R.string.specimen_chip)) { ChipSamples() }
    }
  }
}

@Composable
private fun SpecimenSection(title: String, content: @Composable () -> Unit) {
  Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
    Text(title, style = MaterialTheme.typography.headlineSmall)
    content()
  }
}

@Composable
private fun ButtonSamples() {
  val focusRequester = remember { FocusRequester() }
  LaunchedEffect(Unit) { focusRequester.requestFocus() }
  var lastPressed by remember { mutableStateOf<String?>(null) }
  val roll = stringResource(R.string.specimen_roll)
  val reset = stringResource(R.string.specimen_reset)
  val openInPlex = stringResource(R.string.specimen_open_in_plex)
  Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
      AppButton(roll, onClick = { lastPressed = roll }, Modifier.focusRequester(focusRequester))
      AppButton(reset, onClick = { lastPressed = reset }, enabled = false)
      AppButton(openInPlex, onClick = { lastPressed = openInPlex })
    }
    lastPressed?.let {
      Text(
          stringResource(R.string.specimen_last_pressed, it),
          style = MaterialTheme.typography.bodyMedium,
      )
    }
  }
}

@Composable
private fun ChipSamples() {
  var movies by remember { mutableStateOf(true) }
  var tvShows by remember { mutableStateOf(false) }
  Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
    ToggleChip(stringResource(R.string.specimen_movies), movies, onClick = { movies = !movies })
    ToggleChip(
        stringResource(R.string.specimen_tv_shows),
        tvShows,
        onClick = { tvShows = !tvShows },
    )
  }
}
