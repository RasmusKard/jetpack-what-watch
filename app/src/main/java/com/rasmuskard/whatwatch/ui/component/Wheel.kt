package com.rasmuskard.whatwatch.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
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

private val WindowTopPadding = 20.dp
private val WheelWidth = 150.dp
private val WheelHeight = 232.dp
private val WheelGap = 6.dp
private val ChevronSize = 22.dp

/**
 * A window in the middle of the screen titled [title] after [icon], holding [wheels] side by side
 * above "Press center or back to close." The icon and the wheels' values are in the icon's hue, as
 * on the filter's reel. Back calls [onClose]. [wheels] receives the [FocusRequester] for the wheel
 * that takes focus when the window opens.
 */
@Composable
internal fun WheelWindow(
    title: String,
    icon: FilterIcon,
    onClose: () -> Unit,
    wheels: @Composable RowScope.(firstWheel: FocusRequester) -> Unit,
) {
  AppDialog(
      onClose = onClose,
      title = title,
      options =
          DialogOptions(
              titleIcon = icon,
              contentSpacing = Spacing.sm,
              padding =
                  PaddingValues(
                      start = Spacing.lg,
                      top = WindowTopPadding,
                      end = Spacing.lg,
                      bottom = Spacing.lg,
                  ),
              keepToSafeArea = false,
              properties =
                  DialogProperties(
                      usePlatformDefaultWidth = false,
                      decorFitsSystemWindows = false,
                      scrimAlpha = 0f,
                  ),
          ),
  ) { firstWheel ->
    CompositionLocalProvider(LocalContentColor provides icon.hue) {
      Row(
          Modifier.align(Alignment.CenterHorizontally),
          horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
      ) {
        wheels(firstWheel)
      }
    }
    Text(
        stringResource(R.string.wheel_close_hint),
        Modifier.align(Alignment.CenterHorizontally).padding(top = Spacing.xs),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
  }
}

/**
 * A [Wheel] named [label] and what it steps through: every value in [reach], read as [valueText]
 * gives it, except [edge], the value that narrows nothing, which reads as [edgeText]. The wheel is
 * [width] wide at every value; a text too wide for it wraps.
 */
internal class WheelAxis(
    val label: String,
    val reach: IntProgression,
    val edge: Int,
    val edgeText: String,
    val width: Dp = WheelWidth,
    val valueText: (Int) -> String,
) {
  fun text(value: Int): String = if (value == edge) edgeText else valueText(value)
}

/**
 * [value] as a wheel under its [axis]'s label, with the values one step above and below it beside
 * chevrons. Up and down step one value along the axis and call [onValueChange] at once; held, they
 * keep stepping, faster the longer they are held, until the edge of the reach. Centre calls
 * [onClose]. The value is in the content colour around the wheel. At the edge value the wheel is a
 * dashed outline that reads as the edge text.
 */
@Composable
internal fun Wheel(
    axis: WheelAxis,
    value: Int,
    onValueChange: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
  val atEdge = value == axis.edge
  val spoken =
      if (atEdge) axis.edgeText
      else stringResource(R.string.wheel_spoken, axis.label, axis.valueText(value))
  val colors = MaterialTheme.colorScheme
  val shape = MaterialTheme.shapes.medium
  val ink = LocalContentColor.current
  val rest =
      if (atEdge) RestLook(Color.Transparent, ink, Color.Transparent)
      else RestLook(colors.surface, ink, colors.border)
  Column(
      modifier,
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(Spacing.md),
  ) {
    Text(axis.label, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
    FocusButton(
        onClose,
        ButtonLook(rest, shape, PaddingValues()),
        Modifier.semantics {
              contentDescription = spoken
              liveRegion = LiveRegionMode.Polite
            }
            .stepOnUpAndDown(axis, value, onValueChange),
    ) {
      WheelFace(axis, value, shape)
    }
  }
}

@Composable
private fun WheelFace(axis: WheelAxis, value: Int, shape: Shape) {
  val reach = axis.reach
  val above = value + reach.step
  val below = value - reach.step
  val atEdge = value == axis.edge
  val colors = MaterialTheme.colorScheme
  Column(
      Modifier.width(axis.width)
          .height(WheelHeight)
          .reelMarks(filled = !atEdge, shape, colors, sprockets = false)
          .padding(horizontal = Spacing.xs),
      verticalArrangement = Arrangement.spacedBy(WheelGap, Alignment.CenterVertically),
      horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Chevron(R.drawable.ic_chevron_up, shown = above in reach)
    Neighbour(if (above in reach) axis.text(above) else "")
    if (atEdge) {
      Text(
          axis.edgeText,
          style = MaterialTheme.typography.titleLarge,
          color = colors.onSurfaceVariant,
          textAlign = TextAlign.Center,
      )
    } else {
      Text(axis.valueText(value), style = MaterialTheme.typography.displaySmall)
    }
    Neighbour(if (below in reach) axis.text(below) else "")
    Chevron(R.drawable.ic_chevron_down, shown = below in reach)
  }
}

@Composable
private fun Modifier.stepOnUpAndDown(
    axis: WheelAxis,
    value: Int,
    onValueChange: (Int) -> Unit,
): Modifier {
  val scope = rememberCoroutineScope()
  val latestAxis by rememberUpdatedState(axis)
  val latestOnValueChange by rememberUpdatedState(onValueChange)
  return onFocusChanged { if (!it.isFocused) scope.coroutineContext.cancelChildren() }
      .onKeyEvent { event ->
        val direction =
            when (event.key) {
              Key.DirectionUp -> 1
              Key.DirectionDown -> -1
              else -> return@onKeyEvent false
            }
        if (event.type == KeyEventType.KeyUp) scope.coroutineContext.cancelChildren()
        if (event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount == 0) {
          scope.coroutineContext.cancelChildren()
          val delta = direction * axis.reach.step
          val first = value + delta
          if (first in axis.reach) {
            onValueChange(first)
            scope.launch {
              holdSteps(first, delta, { it in latestAxis.reach }) { latestOnValueChange(it) }
            }
          }
        }
        true
      }
}

@Composable
private fun Chevron(@DrawableRes drawable: Int, shown: Boolean) {
  Icon(
      painterResource(drawable),
      contentDescription = null,
      Modifier.size(ChevronSize),
      tint = if (shown) MaterialTheme.colorScheme.onSurfaceVariant else Color.Transparent,
  )
}

@Composable
private fun Neighbour(text: String) {
  Text(
      text,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
  )
}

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
