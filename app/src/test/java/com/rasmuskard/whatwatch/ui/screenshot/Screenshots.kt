package com.rasmuskard.whatwatch.ui.screenshot

import androidx.compose.ui.input.InputMode
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.rasmuskard.whatwatch.FakeImageLoaderRule
import com.rasmuskard.whatwatch.posterImage
import com.rasmuskard.whatwatch.ui.assertShotChecks
import com.rasmuskard.whatwatch.ui.focusDialogWindow
import com.rasmuskard.whatwatch.ui.inTopWindow
import com.rasmuskard.whatwatch.ui.windowsPixels
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

/**
 * Saves every window as drawn now to `[name].png` in Roborazzi's output folder, when a Roborazzi
 * record or compare task runs. [name] is a path such as `filters/default`. An open dialog gets
 * window focus first, as on a device, so its focus ring shows. Throws [AssertionError] first when
 * the top window fails a check of [assertShotChecks].
 */
internal fun ComposeTestRule.saveScreenshot(name: String) {
  if (onAllNodes(isDialog()).fetchSemanticsNodes().isNotEmpty()) focusDialogWindow()
  try {
    assertShotChecks(inTopWindow(), "the top window")
  } catch (error: AssertionError) {
    throw AssertionError("$name: ${error.message}", error)
  }
  windowsPixels().captureRoboImage("$name.png")
}

/** A screen driven by key presses, with posters from [posterImage]. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
abstract class PosterScreenshotTest {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  @get:Rule val imageLoaderRule = FakeImageLoaderRule(image = ::posterImage)
}
