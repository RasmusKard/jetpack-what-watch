package com.rasmuskard.whatwatch.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.tv.material3.LocalContentColor
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.ui.theme.Spacing

private val TrackThickness = 4.dp
private val ThumbSize = 16.dp

/**
 * The lowest vote count a title may have, as a slider over [range] in steps of [step].
 *
 * One focus stop that always shows the value, its number first, above a track with the thumb at it.
 * While it has focus, left lowers and right raises the value by one [step] at once, and a held key
 * keeps stepping. At either end the press does nothing and focus stays. Up and down move focus as
 * usual, and centre and back are not handled. The control keeps its size whatever the value.
 *
 * [votes] must lie in [range] on a step, and [range] must be a whole number of [step]s long.
 *
 * @throws IllegalArgumentException if any of that does not hold.
 */
@Composable
fun VotesSlider(
    votes: Int,
    onVotesChange: (Int) -> Unit,
    range: IntRange,
    step: Int,
    modifier: Modifier = Modifier,
) {
  require(step > 0 && range.last > range.first && (range.last - range.first) % step == 0) {
    "range $range must be a whole number of steps of $step long"
  }
  require(votes in range && (votes - range.first) % step == 0) {
    "votes $votes must be in $range on a step of $step"
  }
  FilterValue(
      onClick = {},
      inEffect = votes != range.first,
      modifier =
          modifier.onPreviewKeyEvent { event ->
            val direction = event.direction()
            if (direction != 0 && event.type == KeyEventType.KeyDown) {
              val next = (votes + direction * step).coerceIn(range)
              if (next != votes) onVotesChange(next)
            }
            direction != 0
          },
  ) {
    Column(
        Modifier.width(IntrinsicSize.Max),
        verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
    ) {
      Row(
          horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
          verticalAlignment = Alignment.CenterVertically,
      ) {
        ValueIcon(FilterIcon.Votes.drawable)
        WidestVotesText(votes, range)
      }
      Track(votes, range, step)
    }
  }
}

private fun KeyEvent.direction() =
    when (key) {
      Key.DirectionLeft -> -1
      Key.DirectionRight -> 1
      else -> 0
    }

@Composable
private fun WidestVotesText(votes: Int, range: IntRange) {
  val widest = listOf(range.first, range.last).map { votesText(it) }
  Box(contentAlignment = Alignment.CenterStart) {
    widest.forEach { ValueText(it, Modifier.alpha(0f).clearAndSetSemantics {}) }
    ValueText(votesText(votes), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
  }
}

@Composable
private fun votesText(votes: Int) =
    if (votes == 0) valueText(stringResource(R.string.votes_any))
    else valueText(pluralStringResource(R.plurals.votes_or_more, votes), votes)

@Composable
private fun Track(votes: Int, range: IntRange, step: Int) {
  val color = LocalContentColor.current
  Box(
      Modifier.fillMaxWidth()
          .height(ThumbSize)
          .progressSemantics(
              votes.toFloat(),
              range.first.toFloat()..range.last.toFloat(),
              steps = (range.last - range.first) / step - 1,
          )
          .drawBehind {
            val radius = ThumbSize.toPx() / 2
            val y = size.height / 2
            val fraction = (votes - range.first).toFloat() / (range.last - range.first)
            drawLine(
                color,
                Offset(radius, y),
                Offset(size.width - radius, y),
                TrackThickness.toPx(),
                StrokeCap.Round,
            )
            drawCircle(color, radius, Offset(radius + (size.width - 2 * radius) * fraction, y))
          },
  )
}
