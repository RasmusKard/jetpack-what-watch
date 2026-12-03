package com.rasmuskard.whatwatch.ui.component

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.ui.theme.Spacing
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val HoldStartDelay = 300.milliseconds
private val HoldIntervals = listOf(60.milliseconds, 35.milliseconds, 20.milliseconds)
private const val HOLD_STEPS_PER_INTERVAL = 6

private val WheelMinWidth = 160.dp

/**
 * What a [RangeControl] ranges over: every value in [values], one step apart, each read as
 * [valueText] gives it. The caller owns the unit, such as tenths of a rating that read as "5.0".
 */
class RangeAxis(val values: IntRange, val valueText: (Int) -> String)

/** A filter a [RangeControl] sets: its [label], its [icon] and the [axis] it ranges over. */
class RangeFilter(val label: String, val icon: FilterIcon, val axis: RangeAxis)

/**
 * A lower and an upper bound on [filter]'s axis, shown as one focus stop with its icon that reads
 * [range] in words, its numbers first. The filter's label names it in the dialog and to a screen
 * reader. A centre press opens two wheels in a dialog: up and down step the focused bound by one,
 * and each step calls [onRangeChange] at once. A bound at the edge of the axis means unbounded.
 *
 * @throws IllegalArgumentException if [range] is empty or does not lie inside the axis.
 */
@Composable
fun RangeControl(
    filter: RangeFilter,
    range: IntRange,
    onRangeChange: (IntRange) -> Unit,
    modifier: Modifier = Modifier,
) {
  val values = filter.axis.values
  require(!range.isEmpty() && range.first >= values.first && range.last <= values.last) {
    "range $range must lie inside axis $values"
  }
  val axisRange = AxisRange(values, range, filter.axis.valueText)
  val dialog = rememberDialogLauncher()
  val text = rangeText(axisRange)
  val spoken = stringResource(R.string.range_spoken, filter.label, text.text)
  FilterValue(
      onClick = dialog::open,
      inEffect = range != values,
      modifier.focusRequester(dialog.returnFocus).semantics { contentDescription = spoken },
  ) {
    ValueIcon(filter.icon.drawable)
    Spacer(Modifier.width(Spacing.xs))
    ValueText(text)
  }
  if (dialog.isOpen) {
    WheelsDialog(filter.label, axisRange, onRangeChange, onClose = dialog::close)
  }
}

private enum class Bound(@StringRes val edgeText: Int, @StringRes val spokenValue: Int) {
  Lower(R.string.range_no_minimum, R.string.range_minimum),
  Upper(R.string.range_no_maximum, R.string.range_maximum),
}

private class AxisRange(val axis: IntRange, val range: IntRange, val valueText: (Int) -> String) {
  fun valueOf(bound: Bound): Int = if (bound == Bound.Lower) range.first else range.last

  fun isEdge(bound: Bound, value: Int): Boolean =
      value == if (bound == Bound.Lower) axis.first else axis.last

  fun reachOf(bound: Bound): IntRange =
      if (bound == Bound.Lower) axis.first..range.last else range.first..axis.last

  fun moved(bound: Bound, to: Int): IntRange =
      if (bound == Bound.Lower) to..range.last else range.first..to
}

@Composable
private fun rangeText(axisRange: AxisRange): AnnotatedString {
  val (lower, upper) = Bound.entries.map(axisRange::valueOf)
  val noMinimum = axisRange.isEdge(Bound.Lower, lower)
  val noMaximum = axisRange.isEdge(Bound.Upper, upper)
  val text = axisRange.valueText
  return when {
    noMinimum && noMaximum -> valueText(stringResource(R.string.range_any))
    noMaximum -> valueText(stringResource(R.string.range_at_least), text(lower))
    noMinimum -> valueText(stringResource(R.string.range_at_most), text(upper))
    lower == upper -> valueText(stringResource(R.string.range_only), text(lower))
    else -> valueText(stringResource(R.string.range_between), text(lower), text(upper))
  }
}

@Composable
private fun WheelsDialog(
    label: String,
    axisRange: AxisRange,
    onRangeChange: (IntRange) -> Unit,
    onClose: () -> Unit,
) {
  AppDialog(
      onClose = onClose,
      title = label,
      options =
          DialogOptions(
              keepToSafeArea = false,
              properties =
                  DialogProperties(
                      usePlatformDefaultWidth = false,
                      decorFitsSystemWindows = false,
                      scrimAlpha = 0f,
                  ),
          ),
  ) { lowerFocus ->
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
      Bound.entries.forEach { bound ->
        Wheel(
            bound,
            axisRange,
            onRangeChange,
            onClose,
            if (bound == Bound.Lower) Modifier.focusRequester(lowerFocus) else Modifier,
        )
      }
    }
  }
}

@Composable
private fun Wheel(
    bound: Bound,
    axisRange: AxisRange,
    onRangeChange: (IntRange) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
  val scope = rememberCoroutineScope()
  val latestAxisRange by rememberUpdatedState(axisRange)
  val latestOnRangeChange by rememberUpdatedState(onRangeChange)
  val value = axisRange.valueOf(bound)
  val reach = axisRange.reachOf(bound)
  val edgeText = stringResource(bound.edgeText)
  val text = { shown: Int ->
    if (axisRange.isEdge(bound, shown)) edgeText else axisRange.valueText(shown)
  }
  val spoken =
      if (axisRange.isEdge(bound, value)) edgeText
      else stringResource(bound.spokenValue, axisRange.valueText(value))
  FilterValue(
      onClick = onClose,
      inEffect = !axisRange.isEdge(bound, value),
      modifier
          .onFocusChanged { if (!it.isFocused) scope.coroutineContext.cancelChildren() }
          .semantics {
            contentDescription = spoken
            liveRegion = LiveRegionMode.Polite
          }
          .onKeyEvent { event ->
            val delta =
                when (event.key) {
                  Key.DirectionUp -> 1
                  Key.DirectionDown -> -1
                  else -> return@onKeyEvent false
                }
            if (event.type == KeyEventType.KeyUp) scope.coroutineContext.cancelChildren()
            if (event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount == 0) {
              scope.coroutineContext.cancelChildren()
              val first = value + delta
              if (first in reach) {
                onRangeChange(axisRange.moved(bound, first))
                scope.launch {
                  holdSteps(first, delta, { it in latestAxisRange.reachOf(bound) }) {
                    latestOnRangeChange(latestAxisRange.moved(bound, it))
                  }
                }
              }
            }
            true
          },
  ) {
    Column(
        Modifier.widthIn(min = WheelMinWidth),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(neighbour(value + 1, reach, text), style = MaterialTheme.typography.labelMedium)
      Text(text(value), style = MaterialTheme.typography.titleLarge)
      Text(neighbour(value - 1, reach, text), style = MaterialTheme.typography.labelMedium)
    }
  }
}

private fun neighbour(value: Int, reach: IntRange, text: (Int) -> String): String =
    if (value in reach) text(value) else ""

private suspend fun holdSteps(
    from: Int,
    delta: Int,
    canReach: (Int) -> Boolean,
    onStep: (Int) -> Unit,
) {
  delay(HoldStartDelay)
  var value = from
  var steps = 0
  while (canReach(value + delta)) {
    value += delta
    onStep(value)
    delay(HoldIntervals[minOf(steps++ / HOLD_STEPS_PER_INTERVAL, HoldIntervals.lastIndex)])
  }
}
