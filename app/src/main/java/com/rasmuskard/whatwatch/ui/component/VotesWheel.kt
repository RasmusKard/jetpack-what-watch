package com.rasmuskard.whatwatch.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rasmuskard.whatwatch.R

private val VotesWheelWidth = 172.dp

/**
 * The lowest vote count a title may have, as one Minimum [Wheel] over [steps], for a [WheelWindow].
 * Up and down move one step and call [onVotesChange] at once, and stop at either end. The first
 * step reads "Any number of votes". Centre calls [onClose].
 *
 * @throws IllegalArgumentException if [votes] is not one of [steps].
 */
@Composable
internal fun VotesWheel(
    votes: Int,
    onVotesChange: (Int) -> Unit,
    steps: IntProgression,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
  require(votes in steps) { "votes $votes must be one of $steps" }
  Wheel(
      WheelAxis(
          stringResource(R.string.wheel_minimum),
          steps,
          steps.first,
          stringResource(R.string.votes_any),
          VotesWheelWidth,
      ) {
        "%,d".format(it)
      },
      votes,
      onVotesChange,
      onClose,
      modifier,
  )
}
