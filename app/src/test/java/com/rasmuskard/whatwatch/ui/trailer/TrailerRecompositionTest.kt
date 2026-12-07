package com.rasmuskard.whatwatch.ui.trailer

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.ui.ComposableRuns
import com.rasmuskard.whatwatch.ui.pressRemote
import com.rasmuskard.whatwatch.ui.screenPixels
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
class TrailerRecompositionTest {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  @get:Rule val runs = ComposableRuns()

  private val trailer =
      Trailer("https://www.youtube.com/watch?v=a", "The Shawshank Redemption", 1994)
  private var second by mutableFloatStateOf(72f)
  private val state = TrailerUiState(PlaybackStatus.Playing, second = { second }, duration = 151f)
  private val actions = TrailerActions({}, {}, {}, {}, {})

  @Test
  fun `a position change runs no composable while the controls are hidden`() {
    showScreen()

    val ran = runs.during(composeTestRule) { second = 72.1f }

    assertEquals(emptyMap<String, Int>(), ran)
  }

  @Test
  fun `a position change runs only the seek bar while the controls show`() {
    showScreen()
    composeTestRule.pressRemote(Key.DirectionCenter)
    composeTestRule.onNodeWithText("1:12").assertIsDisplayed()

    val ran = runs.during(composeTestRule) { second = 73f }

    assertEquals(
        emptySet<String>(),
        ran.keys intersect
            setOf("TrailerScreen", "ScreenFrame", "Controls", "NameLine", "FocusButton"),
    )
    composeTestRule.onNodeWithText("1:13").assertIsDisplayed()
  }

  @Test
  fun `a position change within the second runs no composable while the controls show`() {
    showScreen()
    composeTestRule.pressRemote(Key.DirectionCenter)

    val ran = runs.during(composeTestRule) { second = 72.5f }

    assertEquals(emptyMap<String, Int>(), ran)
  }

  @Test
  @GraphicsMode(GraphicsMode.Mode.NATIVE)
  fun `a position change moves the knob and widens the played part of the bar`() {
    showScreen()
    composeTestRule.pressRemote(Key.DirectionCenter)
    val bar =
        composeTestRule
            .onNodeWithContentDescription("Trailer position", substring = true)
            .getUnclippedBoundsInRoot()
    fun knobCentre() =
        composeTestRule.onNodeWithContentDescription("Pause").getUnclippedBoundsInRoot().let {
          (it.left + it.right).value / 2
        }
    fun barColours(): List<Int> {
      val pixels = composeTestRule.screenPixels()
      val y = ((bar.top + bar.bottom).value / 2 * 2).toInt()
      return listOf(0.1f, 0.6f, 0.95f).map {
        pixels.getPixel(((bar.left.value + bar.width.value * it) * 2).toInt(), y)
      }
    }
    val knobBefore = knobCentre()
    val (playedBefore, middleBefore, unplayedBefore) = barColours()

    second = 110f
    composeTestRule.waitForIdle()

    val (playedAfter, middleAfter, unplayedAfter) = barColours()
    assertEquals(bar.width.value * (110f - 72f) / 151f, knobCentre() - knobBefore, 1f)
    assertNotEquals(playedBefore, unplayedBefore)
    assertEquals(unplayedBefore, middleBefore)
    assertEquals(playedAfter, middleAfter)
    assertEquals(listOf(playedBefore, unplayedBefore), listOf(playedAfter, unplayedAfter))
  }

  private fun showScreen() {
    composeTestRule.setContent { AppTheme { TrailerScreen(trailer, state, actions) } }
    composeTestRule.waitForIdle()
  }
}
