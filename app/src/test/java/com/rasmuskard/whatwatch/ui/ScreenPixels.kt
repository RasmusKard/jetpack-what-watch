package com.rasmuskard.whatwatch.ui

import android.graphics.Bitmap
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onRoot
import androidx.core.view.drawToBitmap

/** The whole screen as drawn now, at 2 px per dp. */
internal fun ComposeTestRule.screenPixels(): Bitmap {
  val root = onRoot().fetchSemanticsNode().root as ViewRootForTest
  // On SDK 37 Robolectric's PixelCopy, and so captureToImage, can read a frame the HWUI render
  // thread has not finished drawing. Drawing the view is synchronous.
  return runOnIdle { root.view.drawToBitmap() }
}

internal fun Bitmap.colorsIn(xs: IntProgression, ys: IntProgression): Set<Int> =
    xs.flatMap { x -> ys.map { y -> getPixel(x, y) } }.toSet()
