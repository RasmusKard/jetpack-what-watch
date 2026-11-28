package com.rasmuskard.whatwatch.ui.component

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.ui.theme.Spacing
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val HoldStartDelay = 400.milliseconds
private val HoldIntervals = listOf(150.milliseconds, 75.milliseconds, 30.milliseconds)
private const val HOLD_STEPS_PER_INTERVAL = 8

private const val SCRIM_ALPHA = 0.6f
private val WheelMinWidth = 160.dp

/**
 * What a [RangeControl] ranges over: every value in [values], one step apart, each read as
 * [valueText] gives it. The caller owns the unit, such as tenths of a rating that read as "5.0".
 */
class RangeAxis(val values: IntRange, val valueText: (Int) -> String)

/**
 * A lower and an upper bound on [axis], shown as one focus stop that reads [range] in words. A
 * centre press opens two wheels in a dialog: up and down step the focused bound by one, and each
 * step calls [onRangeChange] at once. A bound at the edge of [axis] means unbounded.
 *
 * @throws IllegalArgumentException if [range] is empty or does not lie inside [axis].
 */
@Composable
fun RangeControl(
    label: String,
    axis: RangeAxis,
    range: IntRange,
    onRangeChange: (IntRange) -> Unit,
    modifier: Modifier = Modifier,
) {
  val values = axis.values
  require(!range.isEmpty() && range.first >= values.first && range.last <= values.last) {
    "range $range must lie inside axis $values"
  }
  val axisRange = AxisRange(values, range, axis.valueText)
  var open by remember { mutableStateOf(false) }
  val restFocus = remember { FocusRequester() }
  val text = rangeText(axisRange)
  val spoken = stringResource(R.string.range_spoken, label, text)
  Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
    Text(
        label,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FilterValue(
        onClick = { open = true },
        Modifier.focusRequester(restFocus).semantics { contentDescription = spoken },
    ) {
      Text(text, style = MaterialTheme.typography.labelMedium)
    }
  }
  if (open) {
    WheelsDialog(label, axisRange, onRangeChange) {
      open = false
      restFocus.requestFocus()
    }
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
private fun rangeText(axisRange: AxisRange): String {
  val (lower, upper) = Bound.entries.map(axisRange::valueOf)
  val noMinimum = axisRange.isEdge(Bound.Lower, lower)
  val noMaximum = axisRange.isEdge(Bound.Upper, upper)
  val text = axisRange.valueText
  return when {
    noMinimum && noMaximum -> stringResource(R.string.range_any)
    noMaximum -> stringResource(R.string.range_at_least, text(lower))
    noMinimum -> stringResource(R.string.range_at_most, text(upper))
    lower == upper -> stringResource(R.string.range_only, text(lower))
    else -> stringResource(R.string.range_between, text(lower), text(upper))
  }
}

@Composable
private fun WheelsDialog(
    label: String,
    axisRange: AxisRange,
    onRangeChange: (IntRange) -> Unit,
    onClose: () -> Unit,
) {
  Dialog(
      onDismissRequest = onClose,
      properties =
          DialogProperties(
              usePlatformDefaultWidth = false,
              decorFitsSystemWindows = false,
              scrimAlpha = 0f,
          ),
  ) {
    val lowerFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { lowerFocus.requestFocus() }
    Box(
        Modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = SCRIM_ALPHA))
            .onKeyEvent { event ->
              if (event.key != Key.Back) return@onKeyEvent false
              if (event.type == KeyEventType.KeyUp) onClose()
              true
            },
        contentAlignment = Alignment.Center,
    ) {
      Surface(
          shape = MaterialTheme.shapes.extraLarge,
          colors = SurfaceDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(
            Modifier.padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
          Text(label, style = MaterialTheme.typography.headlineSmall)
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
