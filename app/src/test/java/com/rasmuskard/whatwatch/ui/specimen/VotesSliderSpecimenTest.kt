package com.rasmuskard.whatwatch.ui.specimen

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.ui.component.VotesSlider
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class VotesSliderSpecimenTest {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  @Test
  fun `raises the votes minimum from 5 000 to 25 000 in at most 6 presses`() {
    showSpecimen()
    composeTestRule.onNodeWithText("5,000 votes or more").assertIsFocused()

    press(Key.DirectionCenter)
    repeat(4) { press(Key.DirectionRight) }
    press(Key.DirectionCenter)

    composeTestRule.onNodeWithText("25,000 votes or more").assertIsFocused()
    assertFalse(isAdjusting())
  }

  @Test
  fun `steps through every value from 0 to 200 000 and stops at both ends`() {
    val received = mutableListOf<Int>()
    composeTestRule.setContent {
      AppTheme { Harness(votes = 5_000, onVotesChange = { received += it }) }
    }
    press(Key.DirectionCenter)

    repeat(3) { press(Key.DirectionLeft) }
    composeTestRule.onNodeWithText("Any number of votes").assertIsFocused()
    assertEquals(listOf(0), received)

    repeat(42) { press(Key.DirectionRight) }
    composeTestRule.onNodeWithText("200,000 votes or more").assertIsFocused()
    assertEquals((0..200_000 step 5_000).toList(), received)
  }

  @Test
  fun `rejects a value off a step`() {
    assertRejected(votes = 7_500)
  }

  @Test
  fun `rejects a value above the range`() {
    assertRejected(votes = 205_000)
  }

  @Test
  fun `rejects a value below the range`() {
    assertRejected(votes = -5_000)
  }

  @Test
  fun `rejects a range that is not a whole number of steps`() {
    assertRejected(votes = 0, range = 0..12_000)
  }

  @Test
  fun `rejects a step that is not positive`() {
    assertRejected(votes = 0, step = 0)
  }

  @Test
  fun `reads 0 as Any number of votes`() {
    composeTestRule.setContent { AppTheme { Harness(votes = 0) } }

    composeTestRule.onNodeWithText("Any number of votes").assertIsDisplayed()
  }

  @Test
  fun `announces the value politely`() {
    showSpecimen()

    composeTestRule
        .onNode(hasText("5,000 votes or more"), useUnmergedTree = true)
        .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
  }

  @Test
  fun `moves focus to the buttons with the arrows while not adjusting, changing no value`() {
    showSpecimen()

    press(Key.DirectionLeft)
    composeTestRule.onNodeWithText("5,000 votes or more").assertIsFocused()
    press(Key.DirectionRight)
    composeTestRule.onNodeWithText("5,000 votes or more").assertIsFocused()

    press(Key.DirectionUp)
    composeTestRule.onNodeWithText("Roll").assertIsFocused()
    press(Key.DirectionDown)
    press(Key.DirectionDown)
    composeTestRule.onNodeWithText("Reset").assertIsFocused()
    composeTestRule.onNodeWithText("5,000 votes or more").assertIsNotFocused()
  }

  @Test
  fun `ends adjusting with back, keeps the value and leaves the specimen showing`() {
    showSpecimen()

    press(Key.DirectionCenter)
    press(Key.DirectionRight)
    press(Key.Back)

    assertFalse(isAdjusting())
    composeTestRule.onNodeWithText("10,000 votes or more").assertIsFocused()
    press(Key.DirectionDown)
    composeTestRule.onNodeWithText("Reset").assertIsFocused()
    composeTestRule.onNodeWithText("10,000 votes or more").assertIsDisplayed()
    composeTestRule.onNodeWithText("Roll").assertIsDisplayed()
  }

  @Test
  fun `keeps back from the screen behind while adjusting`() {
    val reachedScreen = mutableListOf<Key>()
    composeTestRule.setContent {
      AppTheme {
        Box(
            Modifier.onKeyEvent {
              if (it.key == Key.Back) reachedScreen += it.key
              false
            },
        ) {
          Harness(votes = 5_000)
        }
      }
    }

    press(Key.Back)
    assertEquals(listOf(Key.Back, Key.Back), reachedScreen)
    reachedScreen.clear()

    press(Key.DirectionCenter)
    press(Key.Back)
    assertEquals(emptyList<Key>(), reachedScreen)

    press(Key.Back)
    assertEquals(listOf(Key.Back, Key.Back), reachedScreen)
  }

  @Test
  fun `ends adjusting with the system back callback and keeps the value`() {
    lateinit var dispatcher: OnBackPressedDispatcher
    composeTestRule.setContent {
      dispatcher = checkNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher
      AppTheme { VotesSliderSpecimen() }
    }
    press(Key.DirectionCenter)
    press(Key.DirectionRight)
    assertTrue(isAdjusting())

    composeTestRule.runOnUiThread { dispatcher.onBackPressed() }
    composeTestRule.waitForIdle()

    assertFalse(isAdjusting())
    composeTestRule.onNodeWithText("10,000 votes or more").assertIsFocused()
  }

  @Test
  fun `ends adjusting when focus leaves the slider`() {
    showSpecimen()

    press(Key.DirectionCenter)
    press(Key.DirectionDown)

    assertFalse(isAdjusting())
    composeTestRule.onNodeWithText("Reset").assertIsFocused()
  }

  @Test
  fun `shows a track with the value only while adjusting`() {
    showSpecimen()
    assertFalse(isAdjusting())

    press(Key.DirectionCenter)
    press(Key.DirectionRight)

    composeTestRule
        .onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
        .assert(
            SemanticsMatcher("is at 10 000 of 0..200 000") {
              val info = it.config[SemanticsProperties.ProgressBarRangeInfo]
              info.current == 10_000f && info.range == 0f..200_000f
            },
        )
  }

  @Test
  fun `is inside the safe area and keeps its bounds at rest and while adjusting`() {
    showSpecimen()
    val atRest = composeTestRule.onNode(slider).getUnclippedBoundsInRoot()

    press(Key.DirectionCenter)
    val adjusting = composeTestRule.onNode(slider).getUnclippedBoundsInRoot()
    repeat(40) { press(Key.DirectionRight) }
    val atEnd = composeTestRule.onNode(slider).getUnclippedBoundsInRoot()

    assertEquals(atRest, adjusting)
    assertEquals(atRest, atEnd)
    assertFalse(composeTestRule.onNode(slider).isOutsideSafeArea())
    assertFalse(composeTestRule.onNodeWithText("Roll").isOutsideSafeArea())
    assertFalse(composeTestRule.onNodeWithText("Reset").isOutsideSafeArea())
  }

  @Test
  fun `stays inside the safe area at font scale 1_2`() {
    composeTestRule.setContent {
      DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(1.2f)) {
        AppTheme { VotesSliderSpecimen() }
      }
    }
    press(Key.DirectionCenter)

    assertFalse(composeTestRule.onNode(slider).isOutsideSafeArea())
  }

  private fun showSpecimen() {
    composeTestRule.setContent { AppTheme { VotesSliderSpecimen() } }
  }

  private fun press(key: Key) {
    composeTestRule.onRoot().performKeyInput { pressKey(key) }
  }

  private fun isAdjusting() =
      composeTestRule
          .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
          .fetchSemanticsNodes()
          .isNotEmpty()

  private fun assertRejected(votes: Int, range: IntRange = 0..200_000, step: Int = 5_000) {
    assertThrows(IllegalArgumentException::class.java) {
      composeTestRule.setContent { AppTheme { Harness(votes, range = range, step = step) } }
      composeTestRule.waitForIdle()
    }
  }

  private companion object {
    val slider = hasText("or more", substring = true) or hasText("Any number of votes")
  }
}

@Composable
private fun Harness(
    votes: Int,
    range: IntRange = 0..200_000,
    step: Int = 5_000,
    onVotesChange: (Int) -> Unit = {},
) {
  val focusRequester = remember { FocusRequester() }
  LaunchedEffect(Unit) { focusRequester.requestFocus() }
  var current by remember { mutableIntStateOf(votes) }
  VotesSlider(
      current,
      onVotesChange = {
        current = it
        onVotesChange(it)
      },
      range = range,
      step = step,
      modifier = Modifier.focusRequester(focusRequester),
  )
}
