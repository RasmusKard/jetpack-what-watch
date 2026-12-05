package com.rasmuskard.whatwatch.ui.specimen

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.unit.roundToIntRect
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.ui.colorsIn
import com.rasmuskard.whatwatch.ui.component.FilterIcon
import com.rasmuskard.whatwatch.ui.component.VotesWheel
import com.rasmuskard.whatwatch.ui.component.WheelWindow
import com.rasmuskard.whatwatch.ui.dialogPixels
import com.rasmuskard.whatwatch.ui.pressRemote
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import com.rasmuskard.whatwatch.ui.theme.FilterColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class VotesWheelSpecimenTest {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  @Test
  fun `opens on centre as one Minimum wheel with the steps above and below, titled Votes`() {
    composeTestRule.setContent { AppTheme { VotesWheelSpecimen() } }

    press(Key.DirectionCenter)

    composeTestRule.wheel("Minimum 5,000").assertIsFocused()
    assertEquals(
        listOf("10,000", "5,000", "Any number of votes"),
        composeTestRule.wheelTexts("Minimum 5,000"),
    )
    listOf("Votes", "Minimum", "Press center or back to close.").forEach {
      composeTestRule.onNodeWithText(it).assertIsDisplayed()
    }
  }

  @Test
  fun `raises the votes minimum from 5,000 to 25,000 in 6 presses, centre, four ups and centre`() {
    composeTestRule.setContent { AppTheme { VotesWheelSpecimen() } }

    press(Key.DirectionCenter)
    press(Key.DirectionUp, times = 4)
    press(Key.DirectionCenter)

    composeTestRule.onAllNodes(isDialog()).assertCountEquals(0)
    composeTestRule.onNodeWithText("25,000 votes or more").assertIsDisplayed().assertIsFocused()
  }

  @Test
  fun `closes on centre or back, keeping the value, with focus back on the opener`() {
    composeTestRule.setContent { AppTheme { VotesWheelSpecimen() } }

    press(Key.DirectionCenter)
    press(Key.DirectionUp)
    press(Key.DirectionCenter)
    composeTestRule.onAllNodes(isDialog()).assertCountEquals(0)
    composeTestRule.onNodeWithText("10,000 votes or more").assertIsFocused()
    press(Key.DirectionCenter)
    press(Key.DirectionDown, times = 2)
    press(Key.Back)

    composeTestRule.onAllNodes(isDialog()).assertCountEquals(0)
    composeTestRule.onNodeWithText("Any number of votes").assertIsFocused()
  }

  @Test
  fun `steps through every value in steps of 5,000 and receives nothing past either end`() {
    val received = showWheel(votes = 5_000)

    press(Key.DirectionDown, times = 3)
    composeTestRule.wheel("Any number of votes").assertIsFocused()
    press(Key.DirectionUp, times = 43)

    composeTestRule.wheel("Minimum 200,000").assertIsFocused()
    assertEquals(listOf(0) + (5_000..200_000 step 5_000), received)
  }

  @Test
  fun `keeps the same bounds at the first, a middle and the last value`() {
    assertSteadyBounds(fontScale = 1.0f)
  }

  @Test
  @Config(qualifiers = "+et")
  fun `keeps the same bounds at the first, a middle and the last value, in Estonian at 1_2`() {
    assertSteadyBounds(fontScale = 1.2f)
  }

  @Test
  fun `a held up keeps stepping and stops at the top`() {
    val received = showWheel(votes = 0)
    composeTestRule.mainClock.autoAdvance = false
    composeTestRule.onNode(isDialog()).performKeyInput { keyDown(Key.DirectionUp) }
    composeTestRule.mainClock.advanceTimeBy(2_000)

    assertEquals((5_000..200_000 step 5_000).toList(), received)
  }

  @Test
  fun `reads the lowest step as Any number of votes, with nothing below it`() {
    showWheel(votes = 0)

    assertEquals(
        listOf("5,000", "Any number of votes", ""),
        composeTestRule.wheelTexts("Any number of votes"),
    )
  }

  @Test
  fun `announces the value politely`() {
    showWheel(votes = 5_000)

    composeTestRule
        .wheel("Minimum 5,000")
        .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
  }

  @Test
  fun `draws the title icon and the value in the Votes colour`() {
    showWheel(votes = 5_000)
    val pixels = composeTestRule.dialogPixels()
    val title = composeTestRule.onNodeWithText("Votes").pixelBounds()
    val wheel = composeTestRule.wheel("Minimum 5,000").pixelBounds()
    val votes = FilterColors.Votes.toArgb()

    val beforeTitle = pixels.colorsIn(0 until title.left, title.top until title.bottom)
    val onWheel = pixels.colorsIn(wheel.left until wheel.right, wheel.top until wheel.bottom)

    assertEquals(listOf(true, true), listOf(votes in beforeTitle, votes in onWheel))
  }

  @Test
  fun `rejects votes that are not a step`() {
    assertThrows(IllegalArgumentException::class.java) { showWheel(votes = 7_500) }
  }

  @Test
  fun `keeps every part of the open wheel inside the safe area at text scale 1_0`() {
    assertInsideSafeArea(fontScale = 1.0f)
  }

  @Test
  fun `keeps every part of the open wheel inside the safe area at text scale 1_2`() {
    assertInsideSafeArea(fontScale = 1.2f)
  }

  private fun assertInsideSafeArea(fontScale: Float) {
    composeTestRule.setContent {
      DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
        AppTheme { VotesWheelSpecimen() }
      }
    }
    press(Key.DirectionCenter)

    assertEquals(emptyList<Int>(), composeTestRule.dialogPartsOutsideSafeArea())
  }

  private fun assertSteadyBounds(fontScale: Float) {
    val received = showWheel(votes = 0, fontScale)
    val bounds =
        listOf(0, 1, 1, 38).map { steps ->
          press(Key.DirectionUp, times = steps)
          composeTestRule.wheelBounds()
        }

    assertEquals(200_000, received.last())
    assertEquals(bounds.toString(), 1, bounds.distinct().size)
  }

  private fun showWheel(votes: Int, fontScale: Float = 1.0f): List<Int> {
    val received = mutableListOf<Int>()
    composeTestRule.setContent {
      var current by remember { mutableIntStateOf(votes) }
      DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
        AppTheme {
          WheelWindow("Votes", FilterIcon.Votes, onClose = {}) { focus ->
            VotesWheel(
                current,
                onVotesChange = {
                  received += it
                  current = it
                },
                Steps,
                onClose = {},
                Modifier.focusRequester(focus),
            )
          }
        }
      }
    }
    return received
  }

  private fun SemanticsNodeInteraction.pixelBounds() =
      fetchSemanticsNode().boundsInRoot.roundToIntRect()

  private fun press(key: Key, times: Int = 1) {
    repeat(times) { composeTestRule.pressRemote(key) }
  }

  private companion object {
    val Steps = 0..200_000 step 5_000
  }
}
