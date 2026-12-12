package com.rasmuskard.whatwatch.ui.specimen

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.core.view.drawToBitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.data.Genre
import com.rasmuskard.whatwatch.ui.component.FilterIcon
import com.rasmuskard.whatwatch.ui.isCutShort
import com.rasmuskard.whatwatch.ui.isOutsideSafeArea
import com.rasmuskard.whatwatch.ui.theme.AppColorScheme
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import kotlin.math.abs
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class IconSpecimenTest {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  private val names = FilterIcon.entries.map { it.name } + Genre.entries.map { it.apiName }

  @Test
  fun `shows every icon's name whole and inside the safe area`() {
    show(fontScale = 1f)

    assertEquals(emptyList<String>(), names.filter(::nameHasProblem))
  }

  @Test
  fun `shows every icon's name whole and inside the safe area at font scale 1_2`() {
    show(fontScale = 1.2f)

    assertEquals(emptyList<String>(), names.filter(::nameHasProblem))
  }

  @Test
  fun `draws every icon in the text colour and nothing else`() {
    show(fontScale = 1f)

    assertEquals(emptyList<String>(), names.filterNot(::isDrawnInTextColour))
  }

  private fun show(fontScale: Float) {
    composeTestRule.setContent {
      DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
        AppTheme { IconSpecimen() }
      }
    }
  }

  private fun nameHasProblem(name: String): Boolean {
    val text = composeTestRule.onNodeWithText(name, useUnmergedTree = true)
    return text.isOutsideSafeArea() || text.isCutShort()
  }

  private fun isDrawnInTextColour(name: String): Boolean {
    val icon =
        composeTestRule.onNodeWithTag("icon:$name", useUnmergedTree = true).fetchSemanticsNode()
    // Drawing the view is synchronous; captureToImage can read a frame that is not finished yet.
    val frame = composeTestRule.runOnIdle { (icon.root as ViewRootForTest).view.drawToBitmap() }
    val bounds = icon.boundsInRoot
    val pixels =
        (bounds.top.roundToInt() until bounds.bottom.roundToInt()).flatMap { y ->
          (bounds.left.roundToInt() until bounds.right.roundToInt()).map { x ->
            Color(frame.getPixel(x, y))
          }
        }
    val text = AppColorScheme.onBackground
    return pixels.any { it.isNear(text) } &&
        pixels.all { it.isBetween(AppColorScheme.background, text) }
  }

  private fun Color.isNear(other: Color) =
      channels().zip(other.channels()).all { (a, b) -> abs(a - b) <= TOLERANCE }

  private fun Color.isBetween(a: Color, b: Color) =
      channels().zip(a.channels().zip(b.channels())).all { (c, ends) ->
        c in minOf(ends.first, ends.second) - TOLERANCE..maxOf(ends.first, ends.second) + TOLERANCE
      }

  private fun Color.channels() = listOf(red, green, blue)

  private companion object {
    const val TOLERANCE = 0.01f
  }
}
