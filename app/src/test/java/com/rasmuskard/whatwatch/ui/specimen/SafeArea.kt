package com.rasmuskard.whatwatch.ui.specimen

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.unit.dp

internal fun SemanticsNodeInteraction.isOutsideSafeArea(): Boolean {
  val bounds = assertIsDisplayed().getUnclippedBoundsInRoot()
  return bounds.left < 48.dp ||
      bounds.top < 27.dp ||
      bounds.right > 912.dp ||
      bounds.bottom > 513.dp
}
