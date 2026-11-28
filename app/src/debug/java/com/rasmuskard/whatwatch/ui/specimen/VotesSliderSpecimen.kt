package com.rasmuskard.whatwatch.ui.specimen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.ui.component.AppButton
import com.rasmuskard.whatwatch.ui.component.VotesSlider
import com.rasmuskard.whatwatch.ui.theme.ScreenFrame
import com.rasmuskard.whatwatch.ui.theme.Spacing

private const val INITIAL_VOTES = 5_000
private const val MAX_VOTES = 200_000
private const val VOTES_STEP = 5_000

@Composable
fun VotesSliderSpecimen(modifier: Modifier = Modifier) {
  val focusRequester = remember { FocusRequester() }
  LaunchedEffect(Unit) { focusRequester.requestFocus() }
  var votes by remember { mutableIntStateOf(INITIAL_VOTES) }
  ScreenFrame(modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
      AppButton(stringResource(R.string.specimen_roll), onClick = {})
      VotesSlider(
          votes,
          onVotesChange = { votes = it },
          range = 0..MAX_VOTES,
          step = VOTES_STEP,
          modifier = Modifier.focusRequester(focusRequester),
      )
      AppButton(stringResource(R.string.specimen_reset), onClick = {})
    }
  }
}
