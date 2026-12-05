package com.rasmuskard.whatwatch.ui

import android.graphics.Bitmap
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onRoot
import androidx.core.view.drawToBitmap

/** The whole screen as drawn now, at 2 px per dp. */
internal fun ComposeTestRule.screenPixels(): Bitmap = pixelsOf(onRoot().fetchSemanticsNode())

/** The open dialog's window as drawn now, at 2 px per dp. */
internal fun ComposeTestRule.dialogPixels(): Bitmap =
    pixelsOf(onNode(isDialog()).fetchSemanticsNode())

private fun ComposeTestRule.pixelsOf(node: SemanticsNode): Bitmap {
  val root = node.root as ViewRootForTest
  // On SDK 37 Robolectric's PixelCopy, and so captureToImage, can read a frame the HWUI render
  // thread has not finished drawing. Drawing the view is synchronous.
  return runOnIdle { root.view.drawToBitmap() }
}

internal fun Bitmap.colorsIn(xs: IntProgression, ys: IntProgression): Set<Int> =
    xs.flatMap { x -> ys.map { y -> getPixel(x, y) } }.toSet()
