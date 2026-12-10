package com.rasmuskard.whatwatch.ui.screenshot

import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeTestRule
import com.github.takahirom.roborazzi.captureRoboImage
import com.rasmuskard.whatwatch.ui.focusDialogWindow
import com.rasmuskard.whatwatch.ui.windowsPixels

/**
 * Saves every window as drawn now to `[name].png` in Roborazzi's output folder, when a Roborazzi
 * record or compare task runs. [name] is a path such as `filters/default`. An open dialog gets
 * window focus first, as on a device, so its focus ring shows.
 */
internal fun ComposeTestRule.saveScreenshot(name: String) {
  if (onAllNodes(isDialog()).fetchSemanticsNodes().isNotEmpty()) focusDialogWindow()
  windowsPixels().captureRoboImage("$name.png")
}
