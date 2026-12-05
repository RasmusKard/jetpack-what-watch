package com.rasmuskard.whatwatch.ui.component

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.rasmuskard.whatwatch.R

/**
 * What a [RangeControl] ranges over: every value in [values], one step apart, each read as
 * [valueText] gives it. The caller owns the unit, such as tenths of a rating that read as "5.0",
 * and the words for a range open at one end: [atLeast] and [atMost], templates such as "%1$s or
 * more".
 */
class RangeAxis(
    val values: IntRange,
    @StringRes val atLeast: Int = R.string.range_at_least,
    @StringRes val atMost: Int = R.string.range_at_most,
    val valueText: (Int) -> String,
)

class RangeFilter(val label: String, val icon: FilterIcon, val axis: RangeAxis)

/**
 * A lower and an upper bound on [filter]'s axis, shown as a [Reel] captioned with the filter's
 * label that reads [range] with its numbers large, one per line. The label also names it in the
 * dialog and to a screen reader. A centre press opens a Minimum and a Maximum [Wheel] in a
 * [WheelWindow]: up and down step the focused bound by one, and each step calls [onRangeChange] at
 * once. A bound at the edge of the axis means unbounded.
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
  val axisRange = AxisRange(filter.axis, range)
  val dialog = rememberDialogLauncher()
  val words = rangeWords(axisRange)
  val spoken = stringResource(R.string.range_spoken, filter.label, words.sentence)
  val inEffect = range != values
  Reel(
      ReelLook(filter.label, filter.icon, inEffect),
      onClick = dialog::open,
      modifier.focusRequester(dialog.returnFocus).semantics { contentDescription = spoken },
  ) {
    if (inEffect) ReelValue(reelLines(words.template, words.numbers)) else ReelAny(words.sentence)
  }
  if (dialog.isOpen) {
    WheelsDialog(filter, axisRange, onRangeChange, onClose = dialog::close)
  }
}

private enum class Bound(@StringRes val label: Int, @StringRes val edgeText: Int) {
  Lower(R.string.wheel_minimum, R.string.range_no_minimum),
  Upper(R.string.wheel_maximum, R.string.range_no_maximum),
}

private class AxisRange(axis: RangeAxis, val range: IntRange) {
  val axis = axis.values
  val valueText = axis.valueText
  val atLeast = axis.atLeast
  val atMost = axis.atMost

  fun valueOf(bound: Bound): Int = if (bound == Bound.Lower) range.first else range.last

  fun edgeOf(bound: Bound): Int = if (bound == Bound.Lower) axis.first else axis.last

  fun isEdge(bound: Bound, value: Int): Boolean = value == edgeOf(bound)

  fun reachOf(bound: Bound): IntRange =
      if (bound == Bound.Lower) axis.first..range.last else range.first..axis.last

  fun moved(bound: Bound, to: Int): IntRange =
      if (bound == Bound.Lower) to..range.last else range.first..to
}

private class RangeWords(val template: String, vararg numbers: String) {
  val numbers = numbers.toList()
  val sentence =
      TemplatePlaceholder.replace(template) { this.numbers[it.groupValues[1].toInt() - 1] }
}

@Composable
private fun rangeWords(axisRange: AxisRange): RangeWords {
  val (lower, upper) = Bound.entries.map(axisRange::valueOf)
  val noMinimum = axisRange.isEdge(Bound.Lower, lower)
  val noMaximum = axisRange.isEdge(Bound.Upper, upper)
  val text = axisRange.valueText
  return when {
    noMinimum && noMaximum -> RangeWords(stringResource(R.string.range_any))
    noMaximum -> RangeWords(stringResource(axisRange.atLeast), text(lower))
    noMinimum -> RangeWords(stringResource(axisRange.atMost), text(upper))
    lower == upper -> RangeWords(stringResource(R.string.range_only), text(lower))
    else -> RangeWords(stringResource(R.string.range_between), text(lower), text(upper))
  }
}

@Composable
private fun WheelsDialog(
    filter: RangeFilter,
    axisRange: AxisRange,
    onRangeChange: (IntRange) -> Unit,
    onClose: () -> Unit,
) {
  WheelWindow(filter.label, filter.icon, onClose) { firstWheel ->
    Bound.entries.forEach { bound ->
      Wheel(
          WheelAxis(
              stringResource(bound.label),
              axisRange.reachOf(bound),
              axisRange.edgeOf(bound),
              stringResource(bound.edgeText),
              valueText = axisRange.valueText,
          ),
          axisRange.valueOf(bound),
          onValueChange = { onRangeChange(axisRange.moved(bound, it)) },
          onClose,
          if (bound == Bound.Lower) Modifier.focusRequester(firstWheel) else Modifier,
      )
    }
  }
}
