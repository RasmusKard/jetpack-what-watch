package com.rasmuskard.whatwatch.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequesterModifierNode
import androidx.compose.ui.focus.FocusTargetModifierNode
import androidx.compose.ui.focus.Focusability
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.getFocusedRect
import androidx.compose.ui.focus.requestFocus
import androidx.compose.ui.focus.restoreFocusedChild
import androidx.compose.ui.focus.saveFocusedChild
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.KeyInputModifierNode
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toRect
import com.rasmuskard.whatwatch.ui.theme.Spacing

/**
 * Lays chips out in columns, [Spacing.md] apart, with every chip as wide as the widest one and as
 * many columns as fit. Left and right stop at the ends of a line. Up and down move within a column
 * and leave the group from its first and last line; down from a column with no chip below also
 * leaves the group. Focus comes back to the chip that had it last. A screen reader reads the chips
 * as one group.
 */
@Composable
fun ChipGroup(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
  val chips = remember { ChipBounds() }
  Layout(
      content,
      modifier
          .semantics { isTraversalGroup = true }
          .focusRestorer()
          .then(ColumnFocusElement(chips)),
  ) { measurables, constraints ->
    val gap = Spacing.md.roundToPx()
    val chipWidth =
        (measurables.maxOfOrNull { it.maxIntrinsicWidth(constraints.maxHeight) } ?: 0).coerceAtMost(
            constraints.maxWidth,
        )
    val columns =
        if (constraints.hasBoundedWidth) (constraints.maxWidth + gap) / (chipWidth + gap)
        else measurables.size
    val placeables = measurables.map { it.measure(Constraints.fixedWidth(chipWidth)) }
    var y = 0
    chips.rects =
        placeables.chunked(columns.coerceAtLeast(1)).flatMap { line ->
          line
              .mapIndexed { column, placeable ->
                IntRect(
                    IntOffset(column * (chipWidth + gap), y),
                    IntSize(placeable.width, placeable.height),
                )
              }
              .also { y += line.maxOf { it.height } + gap }
        }
    layout(
        (chips.rects.maxOfOrNull { it.right } ?: 0).coerceAtLeast(constraints.minWidth),
        (y - gap).coerceAtLeast(constraints.minHeight),
    ) {
      placeables.forEachIndexed { index, placeable -> placeable.place(chips.rects[index].topLeft) }
    }
  }
}

private class ChipBounds {
  var rects: List<IntRect> = emptyList()

  fun isLineEnd(focused: Offset, key: Key): Boolean {
    val chip = rects.firstOrNull { it.toRect().contains(focused) } ?: return false
    return rects.none {
      it.top == chip.top &&
          if (key == Key.DirectionRight) it.left > chip.left else it.left < chip.left
    }
  }

  fun isAboveAGapInTheLastLine(focused: Offset): Boolean {
    val chip = rects.firstOrNull { it.toRect().contains(focused) } ?: return false
    val below = rects.filter { it.top > chip.top }
    return below.isNotEmpty() && below.none { it.left == chip.left }
  }
}

private data class ColumnFocusElement(val chips: ChipBounds) :
    ModifierNodeElement<ColumnFocusNode>() {
  override fun create() = ColumnFocusNode(chips)

  override fun update(node: ColumnFocusNode) {
    node.chips = chips
  }
}

private class ColumnFocusNode(var chips: ChipBounds) :
    DelegatingNode(),
    KeyInputModifierNode,
    FocusRequesterModifierNode,
    CompositionLocalConsumerModifierNode {
  private val group = delegate(FocusTargetModifierNode(Focusability.Never))

  override fun onPreKeyEvent(event: KeyEvent): Boolean {
    val focused = group.getFocusedRect()?.center
    return event.type == KeyEventType.KeyDown &&
        focused != null &&
        when (event.key) {
          Key.DirectionLeft,
          Key.DirectionRight -> chips.isLineEnd(focused, event.key)
          Key.DirectionDown -> chips.isAboveAGapInTheLastLine(focused) && leaveDownwards()
          else -> false
        }
  }

  override fun onKeyEvent(event: KeyEvent) = false

  private fun leaveDownwards(): Boolean {
    saveFocusedChild()
    group.focusability = Focusability.Always
    requestFocus()
    if (!currentValueOf(LocalFocusManager).moveFocus(FocusDirection.Down)) restoreFocusedChild()
    group.focusability = Focusability.Never
    return true
  }
}
