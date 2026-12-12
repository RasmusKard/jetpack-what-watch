package com.rasmuskard.whatwatch.ui

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.isFocusable
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeTestRule
import com.rasmuskard.whatwatch.ui.component.focusReach

/**
 * Throws [AssertionError] when the nodes matching [scope], called [where] in the message, would
 * shoot badly: text cut short or ended with an ellipsis unless it is cut by design, a focused
 * control in the top window without its whole focus ring, or a control outside the safe area, the
 * focused one with its ring and focus scale. A focusable that covers its whole window is the
 * window's surface, not a control, so it gets neither check.
 */
internal fun ComposeTestRule.assertShotChecks(scope: SemanticsMatcher, where: String) {
  val texts =
      onAllNodes(
          SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult) and scope,
          useUnmergedTree = true,
      )
  val cut =
      List(texts.fetchSemanticsNodes().size) { texts[it] }
          .filter { it.isCutShort() }
          .map { it.fetchSemanticsNode().name() }
  if (cut.isNotEmpty()) throw AssertionError("text cut short in $where: $cut")
  val top = topRoot()
  val controls = scope and SemanticsMatcher("is a control") { !it.coversItsWindow() }
  val focused = onAllNodes(isFocused() and controls)
  val shown = focused.fetchSemanticsNodes().indexOfFirst { it.root === top }
  if (shown >= 0) assertFocusRingWhole(focused[shown])
  val outside =
      onAllNodes(isFocusable() and controls)
          .fetchSemanticsNodes()
          .filter { it.drawnBounds(top).isOutsideSafeArea(density) }
          .map { it.name() }
  if (outside.isNotEmpty()) throw AssertionError("controls outside the safe area: $outside")
}

/**
 * Asserts [element] lies inside the TV safe area, a focused one in the top window with its focus
 * ring and focus scale.
 */
internal fun ComposeTestRule.assertInsideSafeArea(element: SemanticsNodeInteraction) {
  val node = element.fetchSemanticsNode()
  val bounds = node.drawnBounds(topRoot())
  if (bounds.isOutsideSafeArea(density)) {
    throw AssertionError("${node.name()} is drawn at $bounds px, past the safe area")
  }
}

/** The nodes in the window opened last. */
internal fun ComposeTestRule.inTopWindow(): SemanticsMatcher {
  val top = topRoot()
  return SemanticsMatcher("in the top window") { it.root === top }
}

private fun ComposeTestRule.topRoot(): RootForTest? =
    onAllNodes(isRoot()).fetchSemanticsNodes().last().root

internal fun SemanticsNode.name(): String =
    (config.getOrNull(SemanticsProperties.ContentDescription)
            ?: config.getOrNull(SemanticsProperties.Text)?.map { it.text })
        ?.joinToString(" ")
        ?.takeIf { it.isNotBlank() } ?: "unnamed"

private fun SemanticsNode.coversItsWindow(): Boolean {
  val window = (root as ViewRootForTest).view.rootView
  return boundsInWindow.run {
    left <= 0f && top <= 0f && right >= window.width && bottom >= window.height
  }
}

private fun SemanticsNode.drawnBounds(top: RootForTest?): Rect {
  val bounds = boundsInRoot
  if (config.getOrNull(SemanticsProperties.Focused) != true || root !== top) return bounds
  return with(layoutInfo.density) {
    val x = focusReach(bounds.width.toDp()).toPx()
    val y = focusReach(bounds.height.toDp()).toPx()
    bounds.copy(bounds.left - x, bounds.top - y, bounds.right + x, bounds.bottom + y)
  }
}
