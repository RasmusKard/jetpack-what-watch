package com.rasmuskard.whatwatch.ui.component

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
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
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.ui.theme.Spacing

private val TrackWidth = 160.dp
private val TrackThickness = 4.dp
private val ThumbSize = 16.dp

/**
 * The lowest vote count a title may have, as a slider over [range] in steps of [step].
 *
 * At rest it is one focus stop that reads the value. Centre starts adjusting: left lowers and right
 * raises by one [step], held keys repeat, and centre or back ends it. The control keeps its size.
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
  var adjusting by remember { mutableStateOf(false) }
  BackHandler(enabled = adjusting) { adjusting = false }
  val colors = MaterialTheme.colorScheme
  val shape = MaterialTheme.shapes.small
  Surface(
      onClick = { adjusting = !adjusting },
      modifier =
          modifier
              .onFocusChanged { if (!it.hasFocus) adjusting = false }
              .onPreviewKeyEvent { event ->
                adjusting &&
                    handleAdjustKey(
                        event,
                        onMove = { direction ->
                          val next = (votes + direction * step).coerceIn(range)
                          if (next != votes) onVotesChange(next)
                        },
                        onEnd = { adjusting = false },
                    )
              },
      shape = ClickableSurfaceDefaults.shape(shape),
      colors =
          ClickableSurfaceDefaults.colors(
              containerColor = colors.surfaceVariant,
              contentColor = colors.onSurface,
              focusedContainerColor = colors.primary,
              focusedContentColor = colors.onPrimary,
              pressedContainerColor = colors.primary,
              pressedContentColor = colors.onPrimary,
          ),
      scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f),
      border =
          ClickableSurfaceDefaults.border(
              border = Border(BorderStroke(1.dp, colors.border)),
              focusedBorder = Border.None,
              pressedBorder = Border.None,
          ),
  ) {
    Row(
        Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
      WidestVotesText(votes, range)
      Track(votes, range, step, adjusting)
    }
  }
}

private fun handleAdjustKey(event: KeyEvent, onMove: (Int) -> Unit, onEnd: () -> Unit): Boolean =
    when (event.key) {
      Key.DirectionLeft,
      Key.DirectionRight -> {
        if (event.type == KeyEventType.KeyDown)
            onMove(if (event.key == Key.DirectionLeft) -1 else 1)
        true
      }
      Key.Back -> {
        if (event.type == KeyEventType.KeyUp) onEnd()
        true
      }
      else -> false
    }

@Composable
private fun WidestVotesText(votes: Int, range: IntRange) {
  val widest = listOf(range.first, range.last).map { votesText(it) }
  Box(contentAlignment = Alignment.CenterStart) {
    widest.forEach {
      Text(
          it,
          Modifier.alpha(0f).clearAndSetSemantics {},
          style = MaterialTheme.typography.labelMedium,
          maxLines = 1,
      )
    }
    Text(
        votesText(votes),
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.labelMedium,
        maxLines = 1,
    )
  }
}

@Composable
private fun votesText(votes: Int) =
    if (votes == 0) stringResource(R.string.votes_any)
    else pluralStringResource(R.plurals.votes_or_more, votes, votes)

@Composable
private fun Track(votes: Int, range: IntRange, step: Int, adjusting: Boolean) {
  val color = LocalContentColor.current
  Box(
      Modifier.width(TrackWidth)
          .height(ThumbSize)
          .then(
              if (adjusting) {
                Modifier.progressSemantics(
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
                      drawCircle(
                          color,
                          radius,
                          Offset(radius + (size.width - 2 * radius) * fraction, y),
                      )
                    }
              } else {
                Modifier
              },
          ),
  )
}
