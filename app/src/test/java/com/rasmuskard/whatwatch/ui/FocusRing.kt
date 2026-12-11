package com.rasmuskard.whatwatch.ui

import android.graphics.Bitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.core.view.drawToBitmap
import com.rasmuskard.whatwatch.ui.theme.Palette
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowViewRootImpl

/**
 * Asserts the Ice ring of the focused [element] shows whole: on each of its four sides, a line from
 * the element's centre outwards crosses at least a 3 dp band of Ice.
 */
internal fun ComposeTestRule.assertFocusRingWhole(element: SemanticsNodeInteraction) {
  val bands = iceBands(element.assertIsFocused())
  assertTrue(
      "Ice pixels on each side of the focused ring: $bands",
      bands.values.all { it >= RING_BAND_PX },
  )
}

/** Asserts [element] shows no ring: no line from its centre outwards crosses Ice. */
internal fun ComposeTestRule.assertNoFocusRing(element: SemanticsNodeInteraction) {
  val bands = iceBands(element)
  assertTrue("Ice pixels on each side of the element: $bands", bands.values.all { it == 0 })
}

/**
 * Gives the top open dialog's window input focus and takes it from every other window, as the
 * window manager does on a device. Robolectric leaves window focus where it was when the dialog
 * opened.
 */
internal fun ComposeTestRule.focusDialogWindow() {
  val dialog = onAllNodes(isDialog()).fetchSemanticsNodes().last().root
  onAllNodes(isRoot()).fetchSemanticsNodes().forEach { node ->
    val window = (node.root as ViewRootForTest).view.rootView.parent
    runOnIdle {
      Shadow.extract<ShadowViewRootImpl>(window).callWindowFocusChanged(node.root === dialog)
    }
  }
}

private fun ComposeTestRule.iceBands(element: SemanticsNodeInteraction): Map<String, Int> {
  val node = element.fetchSemanticsNode()
  val view = (node.root as ViewRootForTest).view
  val pixels = runOnIdle { view.drawToBitmap() }
  val bounds = node.boundsInRoot
  val x = bounds.center.x.toInt()
  val y = bounds.center.y.toInt()
  return mapOf(
      "left" to pixels.iceAlong(x downTo 0) { it to y },
      "right" to pixels.iceAlong(x until pixels.width) { it to y },
      "top" to pixels.iceAlong(y downTo 0) { x to it },
      "bottom" to pixels.iceAlong(y until pixels.height) { x to it },
  )
}

private const val RING_BAND_PX = 5
private const val TOLERANCE = 8

private fun Bitmap.iceAlong(steps: IntProgression, at: (Int) -> Pair<Int, Int>): Int {
  val ice = Palette.Ice.toArgb()
  return steps.count { step ->
    val (x, y) = at(step)
    val pixel = getPixel(x, y)
    listOf(16, 8, 0).all { shift ->
      abs((pixel shr shift and 0xFF) - (ice shr shift and 0xFF)) <= TOLERANCE
    }
  }
}
