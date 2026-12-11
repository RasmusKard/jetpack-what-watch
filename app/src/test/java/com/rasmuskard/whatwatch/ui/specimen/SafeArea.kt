package com.rasmuskard.whatwatch.ui.specimen

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.rasmuskard.whatwatch.ui.component.CutByDesign

internal fun SemanticsNodeInteraction.isOutsideSafeArea(): Boolean {
  val density = assertIsDisplayed().fetchSemanticsNode().layoutInfo.density
  return with(density) { getUnclippedBoundsInRoot().toRect() }.isOutsideSafeArea(density)
}

/**
 * Whether these bounds, in px at [density], reach past the TV safe area: 48 dp in from each side
 * and 27 dp from the top and bottom of the 960 by 540 dp screen. Empty bounds, such as a node
 * clipped out of view, are never outside it.
 */
internal fun Rect.isOutsideSafeArea(density: Density): Boolean =
    with(density) {
      !isEmpty &&
          (left < 48.dp.toPx() - LAYOUT_ROUNDING_PX ||
              top < 27.dp.toPx() - LAYOUT_ROUNDING_PX ||
              right > 912.dp.toPx() + LAYOUT_ROUNDING_PX ||
              bottom > 513.dp.toPx() + LAYOUT_ROUNDING_PX)
    }

private const val LAYOUT_ROUNDING_PX = 1

/** Whether this text is cut short or ends in an ellipsis, unless it is [CutByDesign]. */
internal fun SemanticsNodeInteraction.isCutShort(): Boolean =
    CutByDesign !in fetchSemanticsNode().config && textLayout().hasVisualOverflow

internal fun SemanticsNodeInteraction.textLayout(): TextLayoutResult {
  val results = mutableListOf<TextLayoutResult>()
  fetchSemanticsNode()
      .config
      .getOrNull(SemanticsActions.GetTextLayoutResult)
      ?.action
      ?.invoke(results)
  return results.single()
}
