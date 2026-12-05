package com.rasmuskard.whatwatch.ui.filters

import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.offset
import com.rasmuskard.whatwatch.ui.component.ControlFocusReach
import com.rasmuskard.whatwatch.ui.component.focusReach
import com.rasmuskard.whatwatch.ui.theme.Spacing

private val EndRoom = Spacing.md

/**
 * A row that scrolls to keep the focused item, with its focus ring, in view. It may scroll out to
 * the safe area edges, past its own bounds, and leaves the ring room above and below, all without
 * moving its items or changing the space it takes.
 */
@Composable
internal fun ScrollingRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
  val density = LocalDensity.current
  val ringInView = remember(density) { RingInView(density) }
  CompositionLocalProvider(LocalBringIntoViewSpec provides ringInView) {
    Row(
        modifier
            .bleed(horizontal = ContentInset, vertical = ControlFocusReach)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = EndRoom, vertical = ControlFocusReach),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
  }
}

/** Scrolls as little as keeps the item and its [focusReach] in view. */
private class RingInView(private val density: Density) : BringIntoViewSpec {
  override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
    val margin = with(density) { focusReach(size.toDp()).toPx() }
    val start = offset - margin
    val end = offset + size + margin
    return when {
      start < 0 || end - start > containerSize -> start
      end > containerSize -> end - containerSize
      else -> 0f
    }
  }
}

private fun Modifier.bleed(horizontal: Dp, vertical: Dp) = layout { measurable, constraints ->
  val x = horizontal.roundToPx()
  val y = vertical.roundToPx()
  val placeable = measurable.measure(constraints.offset(2 * x, 2 * y))
  layout(placeable.width - 2 * x, placeable.height - 2 * y) { placeable.place(-x, -y) }
}
