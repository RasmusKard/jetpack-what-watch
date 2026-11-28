package com.rasmuskard.whatwatch.ui.specimen

import android.view.KeyEvent as AndroidKeyEvent
import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.ui.component.AppButton
import com.rasmuskard.whatwatch.ui.component.VotesSlider
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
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
  fun `raises the votes minimum from 5 000 to 25 000 in at most 4 presses`() {
    showSpecimen()
    composeTestRule.onNodeWithText("5,000 votes or more").assertIsFocused()

    pressTimes(Key.DirectionRight, 4)

    composeTestRule.onNodeWithText("25,000 votes or more").assertIsFocused()
    assertEquals(25_000f, trackValue().current)
  }

  @Test
  fun `steps through every value across the range and receives nothing past either end`() {
    val received = mutableListOf<Int>()
    composeTestRule.setContent {
      AppTheme {
        Row {
          AppButton("Before", onClick = {})
          Harness(votes = 5_000, onVotesChange = { received += it })
          AppButton("After", onClick = {})
        }
      }
    }

    pressTimes(Key.DirectionLeft, 4)
    composeTestRule.onNodeWithText("Any number of votes").assertIsFocused()
    assertEquals(listOf(0), received)

    for (expected in 5_000..200_000 step 5_000) {
      press(Key.DirectionRight)
      assertEquals(expected.toFloat(), trackValue().current)
    }
    pressTimes(Key.DirectionRight, 3)

    composeTestRule.onNodeWithText("200,000 votes or more").assertIsFocused()
    assertEquals((0..200_000 step 5_000).toList(), received)
  }

  @Test
  fun `steps once for every key down of a held key`() {
    lateinit var view: View
    composeTestRule.setContent {
      view = LocalView.current
      AppTheme { VotesSliderSpecimen() }
    }

    repeat(3) {
      composeTestRule.runOnUiThread { view.dispatchKeyEvent(rightKeyDown(repeatCount = it)) }
      composeTestRule.waitForIdle()
    }

    composeTestRule.onNodeWithText("20,000 votes or more").assertIsFocused()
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
  fun `exposes the track value to a screen reader before and after a change`() {
    showSpecimen()
    assertEquals(ProgressBarRangeInfo(5_000f, 0f..200_000f, 39), trackValue())

    press(Key.DirectionRight)

    assertEquals(ProgressBarRangeInfo(10_000f, 0f..200_000f, 39), trackValue())
  }

  @Test
  fun `moves focus to the buttons with up and down, changing no value`() {
    showSpecimen()

    press(Key.DirectionUp)
    composeTestRule.onNodeWithText("Roll").assertIsFocused()
    press(Key.DirectionDown)
    composeTestRule.onNodeWithText("5,000 votes or more").assertIsFocused()
    press(Key.DirectionDown)
    composeTestRule.onNodeWithText("Reset").assertIsFocused()

    assertEquals(5_000f, trackValue().current)
  }

  @Test
  fun `changes nothing on centre`() {
    showSpecimen()

    pressTimes(Key.DirectionCenter, 2)

    composeTestRule.onNodeWithText("5,000 votes or more").assertIsFocused()
    assertEquals(5_000f, trackValue().current)
  }

  @Test
  fun `leaves back to the screen behind`() {
    val reachedScreen = mutableListOf<Key>()
    composeTestRule.setContent {
      AppTheme {
        Box(
            Modifier.onKeyEvent {
              reachedScreen += it.key
              false
            },
        ) {
          Harness(votes = 5_000)
        }
      }
    }

    press(Key.Back)

    assertEquals(listOf(Key.Back, Key.Back), reachedScreen)
  }

  @Test
  fun `keeps the same bounds at the first, a middle and the last value`() {
    composeTestRule.setContent { AppTheme { Harness(votes = 0) } }
    val first = composeTestRule.onNode(slider).getUnclippedBoundsInRoot()

    pressTimes(Key.DirectionRight, 20)
    composeTestRule.onNodeWithText("100,000 votes or more").assertIsFocused()
    val middle = composeTestRule.onNode(slider).getUnclippedBoundsInRoot()
    pressTimes(Key.DirectionRight, 20)
    composeTestRule.onNodeWithText("200,000 votes or more").assertIsFocused()
    val last = composeTestRule.onNode(slider).getUnclippedBoundsInRoot()

    assertEquals(first, middle)
    assertEquals(first, last)
  }

  @Test
  fun `is inside the safe area at text scale 1_0`() {
    assertInsideSafeArea(fontScale = 1.0f)
  }

  @Test
  fun `is inside the safe area at text scale 1_2`() {
    assertInsideSafeArea(fontScale = 1.2f)
  }

  private fun assertInsideSafeArea(fontScale: Float) {
    composeTestRule.setContent {
      DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
        AppTheme { VotesSliderSpecimen() }
      }
    }

    assertFalse(composeTestRule.onNode(slider).isOutsideSafeArea())
    assertFalse(composeTestRule.onNodeWithText("Roll").isOutsideSafeArea())
    assertFalse(composeTestRule.onNodeWithText("Reset").isOutsideSafeArea())
  }

  private fun showSpecimen() {
    composeTestRule.setContent { AppTheme { VotesSliderSpecimen() } }
  }

  private fun press(key: Key) {
    composeTestRule.onRoot().performKeyInput { pressKey(key) }
  }

  private fun rightKeyDown(repeatCount: Int) =
      AndroidKeyEvent(
          0,
          0,
          AndroidKeyEvent.ACTION_DOWN,
          AndroidKeyEvent.KEYCODE_DPAD_RIGHT,
          repeatCount,
      )

  private fun pressTimes(key: Key, times: Int) = repeat(times) { press(key) }

  private fun trackValue() =
      composeTestRule
          .onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
          .fetchSemanticsNode()
          .config[SemanticsProperties.ProgressBarRangeInfo]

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
