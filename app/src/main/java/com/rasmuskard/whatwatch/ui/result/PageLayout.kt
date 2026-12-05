package com.rasmuskard.whatwatch.ui.result

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.ui.theme.Spacing

private val PosterWidth = 220.dp
private val ArrowSize = 24.dp

/**
 * The frame every page shares: [poster] on the left; on the right [details] above a row of
 * [buttons] that stays put however much the details hold, and [history] under the buttons.
 */
@Composable
internal fun PageLayout(
    poster: @Composable () -> Unit,
    details: @Composable ColumnScope.() -> Unit,
    buttons: @Composable () -> Unit,
    history: @Composable () -> Unit,
) {
  Row(
      Modifier.fillMaxSize().padding(start = Spacing.sm, top = Spacing.lg, bottom = Spacing.lg),
      horizontalArrangement = Arrangement.spacedBy(Spacing.xl),
  ) {
    Box(Modifier.width(PosterWidth).padding(top = Spacing.xxs)) { poster() }
    Column(Modifier.weight(1f)) {
      Column(Modifier.weight(1f), content = details)
      Spacer(Modifier.height(Spacing.lg))
      ButtonRow(buttons)
      Spacer(Modifier.height(Spacing.md))
      Box(Modifier.heightIn(min = ArrowSize), contentAlignment = Alignment.CenterStart) {
        history()
      }
    }
  }
}

/**
 * Lays [buttons] out in one row at their own widths. When they need more than the row's width, the
 * widest ones shrink to a common width, their labels ending in an ellipsis, so every button stays
 * whole and reachable.
 */
@Composable
private fun ButtonRow(buttons: @Composable () -> Unit) {
  Layout(buttons) { measurables, constraints ->
    val gap = Spacing.lg.roundToPx()
    val room = constraints.maxWidth - gap * (measurables.size - 1)
    val widths = fitted(measurables.map { it.maxIntrinsicWidth(constraints.maxHeight) }, room)
    val placeables =
        measurables.zip(widths) { measurable, width ->
          measurable.measure(Constraints(minWidth = width, maxWidth = width))
        }
    layout(constraints.maxWidth, placeables.maxOfOrNull { it.height } ?: 0) {
      var x = 0
      placeables.forEach {
        it.placeRelative(x, 0)
        x += it.width + gap
      }
    }
  }
}

/** Caps the widest of [widths] at one level, as high as lets them all fit in [room]. */
internal fun fitted(widths: List<Int>, room: Int): List<Int> {
  if (widths.sum() <= room) return widths
  var low = 0
  var high = widths.max()
  while (low < high) {
    val cap = (low + high + 1) / 2
    if (widths.sumOf { minOf(it, cap) } <= room) low = cap else high = cap - 1
  }
  return widths.map { minOf(it, low) }
}

/** "Titles you rolled" with an arrow toward each side of the history that holds a page. */
@Composable
internal fun History(state: ResultUiState) {
  if (!state.hasPrevious && !state.hasNext) return
  Row(
      horizontalArrangement = Arrangement.spacedBy(Spacing.xxs),
      verticalAlignment = Alignment.CenterVertically,
  ) {
    Row {
      HistoryArrow(R.drawable.result_arrow_up, R.string.result_previous, state.hasPrevious)
      HistoryArrow(R.drawable.result_arrow_down, R.string.result_next, state.hasNext)
    }
    Text(
        stringResource(R.string.result_history),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun HistoryArrow(
    @DrawableRes icon: Int,
    @StringRes description: Int,
    shown: Boolean,
) {
  Box(Modifier.size(ArrowSize)) {
    if (shown) {
      Icon(painterResource(icon), contentDescription = stringResource(description))
    }
  }
}
