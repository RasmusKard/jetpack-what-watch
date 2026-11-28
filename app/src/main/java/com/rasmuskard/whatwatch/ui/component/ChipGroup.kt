package com.rasmuskard.whatwatch.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusTargetModifierNode
import androidx.compose.ui.focus.Focusability
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.getFocusedRect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.KeyInputModifierNode
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toRect
import com.rasmuskard.whatwatch.ui.theme.Spacing

/**
 * Lays chips out left to right in lines that wrap, [Spacing.md] apart. Left and right stop at the
 * ends of a line. Up and down move between lines and leave the group from its first and last line.
 * Focus comes back to the chip that had it last. A screen reader reads the chips as one group.
 */
@Composable
fun ChipGroup(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
  val chips = remember { ChipBounds() }
  Layout(
      content,
      modifier
          .semantics { isTraversalGroup = true }
          .focusRestorer()
          .then(StopAtLineEndsElement(chips)),
  ) { measurables, constraints ->
    val gap = Spacing.md.roundToPx()
    val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
    var x = 0
    var y = 0
    var lineHeight = 0
    chips.rects = placeables.map { placeable ->
      if (x > 0 && x + placeable.width > constraints.maxWidth) {
        x = 0
        y += lineHeight + gap
        lineHeight = 0
      }
      IntRect(IntOffset(x, y), IntSize(placeable.width, placeable.height)).also {
        x += placeable.width + gap
        lineHeight = maxOf(lineHeight, placeable.height)
      }
    }
    val width = chips.rects.maxOfOrNull { it.right } ?: 0
    layout(
        width.coerceAtLeast(constraints.minWidth),
        (y + lineHeight).coerceAtLeast(constraints.minHeight),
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
}

private data class StopAtLineEndsElement(val chips: ChipBounds) :
    ModifierNodeElement<StopAtLineEndsNode>() {
  override fun create() = StopAtLineEndsNode(chips)

  override fun update(node: StopAtLineEndsNode) {
    node.chips = chips
  }
}

/** A focus group that swallows left and right on the chip at that end of its line. */
private class StopAtLineEndsNode(var chips: ChipBounds) : DelegatingNode(), KeyInputModifierNode {
  private val group = delegate(FocusTargetModifierNode(Focusability.Never))

  override fun onPreKeyEvent(event: KeyEvent): Boolean {
    val focused = group.getFocusedRect()?.center
    return event.type == KeyEventType.KeyDown &&
        (event.key == Key.DirectionLeft || event.key == Key.DirectionRight) &&
        focused != null &&
        chips.isLineEnd(focused, event.key)
  }

  override fun onKeyEvent(event: KeyEvent) = false
}
