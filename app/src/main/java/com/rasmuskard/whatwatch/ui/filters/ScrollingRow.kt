package com.rasmuskard.whatwatch.ui.filters

import androidx.compose.foundation.focusGroup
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
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.offset
import com.rasmuskard.whatwatch.ui.component.ControlFocusReach
import com.rasmuskard.whatwatch.ui.theme.Spacing

private val ScreenEdgeBleed = ContentInset + Spacing.safeAreaHorizontal
private val StartRoom = Spacing.safeAreaHorizontal + Spacing.md
private val FocusedRoom = Spacing.safeAreaHorizontal + Spacing.xl

/**
 * A row that runs off both screen edges and scrolls, where it can, to keep the focused item
 * [FocusedRoom] from each edge, so its focus ring stays inside the safe area and the next item
 * shows past it. It leaves the ring room above and below, all without changing the space it takes.
 * Moving into it with the remote focuses the item focused in it last, or [fallback] the first time;
 * a request for one of its items focuses that item. Left and right never leave it.
 */
@Composable
internal fun ScrollingRow(
    fallback: FocusRequester,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
  val density = LocalDensity.current
  val focusedInView = remember(density) { FocusedInView(with(density) { FocusedRoom.toPx() }) }
  val items = remember { FocusRequester() }
  CompositionLocalProvider(LocalBringIntoViewSpec provides focusedInView) {
    Row(
        modifier
            .bleed(horizontal = ScreenEdgeBleed, vertical = ControlFocusReach)
            .horizontalScroll(rememberScrollState())
            .padding(start = StartRoom, end = FocusedRoom)
            .padding(vertical = ControlFocusReach)
            .focusRequester(items)
            .focusProperties {
              onExit = {
                if (requestedFocusDirection.isSideways()) cancelFocusChange()
                else items.saveFocusedChild()
              }
              onEnter = {
                if (
                    requestedFocusDirection != FocusDirection.Enter && !items.restoreFocusedChild()
                ) {
                  fallback.requestFocus()
                }
              }
            }
            .focusGroup(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
  }
}

private fun FocusDirection.isSideways() =
    this == FocusDirection.Left || this == FocusDirection.Right

private class FocusedInView(private val room: Float) : BringIntoViewSpec {
  override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
    val start = offset - room
    val end = offset + size + room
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
