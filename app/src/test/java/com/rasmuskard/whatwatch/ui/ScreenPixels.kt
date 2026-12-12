package com.rasmuskard.whatwatch.ui

import android.graphics.Bitmap
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onRoot
import androidx.core.graphics.applyCanvas
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withTranslation
import androidx.core.view.drawToBitmap

/** The whole screen as drawn now, at 2 px per dp. */
internal fun ComposeTestRule.screenPixels(): Bitmap = pixelsOf(onRoot().fetchSemanticsNode())

/** The open dialog's window as drawn now, at 2 px per dp. */
internal fun ComposeTestRule.dialogPixels(): Bitmap =
    pixelsOf(onNode(isDialog()).fetchSemanticsNode())

/**
 * Every window as drawn now, each over the ones opened before it, on the whole screen at 2 px per
 * dp.
 */
internal fun ComposeTestRule.windowsPixels(): Bitmap {
  val views = onAllNodes(isRoot()).fetchSemanticsNodes().map { (it.root as ViewRootForTest).view }
  return runOnIdle {
    val screen = views.first().rootView
    createBitmap(screen.width, screen.height).applyCanvas {
      views.forEach { view ->
        val at = IntArray(2).also(view::getLocationOnScreen)
        withTranslation(at[0].toFloat(), at[1].toFloat()) { view.draw(this) }
      }
    }
  }
}

/** The window that holds [node] as drawn now, at 2 px per dp. */
internal fun ComposeTestRule.pixelsOf(node: SemanticsNode): Bitmap {
  val root = node.root as ViewRootForTest
  // On SDK 37 Robolectric's PixelCopy, and so captureToImage, can read a frame the HWUI render
  // thread has not finished drawing. Drawing the view is synchronous.
  return runOnIdle { root.view.drawToBitmap() }
}

internal fun Bitmap.colorsIn(xs: IntProgression, ys: IntProgression): Set<Int> =
    xs.flatMap { x -> ys.map { y -> getPixel(x, y) } }.toSet()
