package com.rasmuskard.whatwatch.ui.specimen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.ui.component.AppButton
import com.rasmuskard.whatwatch.ui.component.FilterIcon
import com.rasmuskard.whatwatch.ui.component.VotesWheel
import com.rasmuskard.whatwatch.ui.component.WheelWindow
import com.rasmuskard.whatwatch.ui.component.rememberDialogLauncher
import com.rasmuskard.whatwatch.ui.theme.ScreenFrame

private const val INITIAL_VOTES = 5_000
private const val MAX_VOTES = 200_000
private const val VOTES_STEP = 5_000

@Composable
fun VotesWheelSpecimen(modifier: Modifier = Modifier) {
  val dialog = rememberDialogLauncher()
  LaunchedEffect(Unit) { dialog.returnFocus.requestFocus() }
  var votes by remember { mutableIntStateOf(INITIAL_VOTES) }
  ScreenFrame(modifier) {
    AppButton(
        if (votes == 0) stringResource(R.string.votes_any)
        else pluralStringResource(R.plurals.votes_or_more, votes, votes),
        onClick = dialog::open,
        Modifier.focusRequester(dialog.returnFocus),
    )
  }
  if (dialog.isOpen) {
    WheelWindow(stringResource(R.string.filters_votes), FilterIcon.Votes, dialog::close) { focus ->
      VotesWheel(
          votes,
          onVotesChange = { votes = it },
          0..MAX_VOTES step VOTES_STEP,
          onClose = dialog::close,
          Modifier.focusRequester(focus),
      )
    }
  }
}
