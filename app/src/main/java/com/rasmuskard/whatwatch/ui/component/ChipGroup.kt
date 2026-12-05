package com.rasmuskard.whatwatch.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.KeyInputModifierNode
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.requireLayoutCoordinates
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.relocation.BringIntoViewModifierNode
import androidx.compose.ui.relocation.bringIntoView
import androidx.compose.ui.semantics.ScrollAxisRange
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.scrollBy
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.verticalScrollAxisRange
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.toRect
import com.rasmuskard.whatwatch.ui.theme.Spacing
import kotlin.math.abs

/**
 * Lays chips out in columns, [Spacing.md] apart, with every chip as wide as the widest one and as
 * many columns as fit. When the lines are taller than the space it has, it shows as many whole
 * lines as fit and moves by whole lines to show the focused chip. Left and right stop at the ends
 * of a line. Up and down move within a column and leave the group from its first and last line;
 * down from a column with no chip below also leaves the group. Focus comes back to the chip that
 * had it last. A screen reader reads the chips as one group and can scroll it by whole lines.
 */
@Composable
fun ChipGroup(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
  val chips = remember { ChipLines() }
  Layout(
      content,
      modifier
          .semantics {
            isTraversalGroup = true
            if (chips.hiddenLines > 0) {
              verticalScrollAxisRange =
                  ScrollAxisRange(
                      value = { chips.scroll.toFloat() },
                      maxValue = { chips.maxScroll.toFloat() },
                  )
              scrollBy { _, y -> chips.scrollBy(y) }
            }
          }
          .graphicsLayer {
            clip = true
            shape = ClipAround(chips.focusRoom)
          }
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
    val tallest = placeables.maxOfOrNull { it.height } ?: 0
    chips.focusRoom = Size(focusReach(chipWidth.toDp()).toPx(), focusReach(tallest.toDp()).toPx())
    val lines = placeables.chunked(columns.coerceAtLeast(1))
    var y = 0
    chips.tops = lines.map { line -> y.also { y += line.maxOf { it.height } + gap } }
    chips.unscrolledRects = lines.flatMapIndexed { index, line ->
      line.mapIndexed { column, placeable ->
        IntRect(
            IntOffset(column * (chipWidth + gap), chips.tops[index]),
            IntSize(placeable.width, placeable.height),
        )
      }
    }
    val bottoms = chips.tops.zip(lines) { top, line -> top + line.maxOf { it.height } }
    chips.shown =
        bottoms.count { it <= constraints.maxHeight }.coerceAtLeast(1).coerceAtMost(lines.size)
    layout(
        (chips.unscrolledRects.maxOfOrNull { it.right } ?: 0).coerceAtLeast(constraints.minWidth),
        (bottoms.getOrElse(chips.shown - 1) { 0 }).coerceAtLeast(constraints.minHeight),
    ) {
      val scroll = chips.scroll
      placeables.forEachIndexed { index, placeable ->
        placeable.place(chips.unscrolledRects[index].topLeft - IntOffset(0, scroll))
      }
    }
  }
}

private class ClipAround(private val room: Size) : Shape {
  override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) =
      Outline.Rectangle(
          Rect(-room.width, -room.height, size.width + room.width, size.height + room.height),
      )
}

private class ChipLines {
  var unscrolledRects: List<IntRect> = emptyList()
  var tops by mutableStateOf(emptyList<Int>())
  var shown by mutableIntStateOf(0)
  var focusRoom by mutableStateOf(Size.Zero)
  private var first by mutableIntStateOf(0)

  val hiddenLines: Int
    get() = (tops.size - shown).coerceAtLeast(0)

  val scroll: Int
    get() = tops.getOrElse(first.coerceIn(0, hiddenLines)) { 0 }

  val maxScroll: Int
    get() = tops.getOrElse(hiddenLines) { 0 }

  fun scrollBy(pixels: Float): Boolean {
    val before = scroll
    val nearest = tops.indices.minByOrNull { abs(tops[it] - (before + pixels)) } ?: return false
    first = nearest.coerceIn(0, hiddenLines)
    return scroll != before
  }

  fun reveal(shownY: Float) {
    val line = tops.indexOfLast { it <= shownY + scroll }
    if (line >= 0) first = first.coerceIn(line - shown + 1, line)
  }

  fun isLineEnd(focused: Offset, key: Key): Boolean {
    val chip = chipAt(focused) ?: return false
    return unscrolledRects.none {
      it.top == chip.top &&
          if (key == Key.DirectionRight) it.left > chip.left else it.left < chip.left
    }
  }

  fun isAboveAGapInTheLastLine(focused: Offset): Boolean {
    val chip = chipAt(focused) ?: return false
    val below = unscrolledRects.filter { it.top > chip.top }
    return below.isNotEmpty() && below.none { it.left == chip.left }
  }

  private fun chipAt(focused: Offset) = unscrolledRects.firstOrNull {
    it.toRect().contains(focused + Offset(0f, scroll.toFloat()))
  }
}

private data class ColumnFocusElement(val chips: ChipLines) :
    ModifierNodeElement<ColumnFocusNode>() {
  override fun create() = ColumnFocusNode(chips)

  override fun update(node: ColumnFocusNode) {
    node.chips = chips
  }
}

private class ColumnFocusNode(var chips: ChipLines) :
    DelegatingNode(),
    KeyInputModifierNode,
    FocusRequesterModifierNode,
    BringIntoViewModifierNode,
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

  override suspend fun bringIntoView(
      childCoordinates: LayoutCoordinates,
      boundsProvider: () -> Rect?,
  ) {
    val origin = requireLayoutCoordinates().localPositionOf(childCoordinates, Offset.Zero)
    val bounds = boundsProvider()?.translate(origin) ?: return
    val scroll = chips.scroll
    chips.reveal(bounds.center.y)
    val moved = (scroll - chips.scroll).toFloat()
    bringIntoView { bounds.translate(0f, moved) }
  }

  private fun leaveDownwards(): Boolean {
    saveFocusedChild()
    group.focusability = Focusability.Always
    requestFocus()
    if (!currentValueOf(LocalFocusManager).moveFocus(FocusDirection.Down)) restoreFocusedChild()
    group.focusability = Focusability.Never
    return true
  }
}
