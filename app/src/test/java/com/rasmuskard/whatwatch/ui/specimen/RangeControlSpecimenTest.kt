package com.rasmuskard.whatwatch.ui.specimen

import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.ui.component.FilterIcon
import com.rasmuskard.whatwatch.ui.component.RangeAxis
import com.rasmuskard.whatwatch.ui.component.RangeControl
import com.rasmuskard.whatwatch.ui.component.RangeFilter
import com.rasmuskard.whatwatch.ui.isOutsideSafeArea
import com.rasmuskard.whatwatch.ui.pressRemote
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RangeControlSpecimenTest {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  @Test
  fun `raises the rating minimum from 5_0 to 6_0 in at most 12 presses`() {
    showSpecimen()

    press(Key.DirectionCenter)
    press(Key.DirectionUp, times = 10)
    press(Key.DirectionCenter)

    composeTestRule.onAllNodes(isDialog()).assertCountEquals(0)
    value("Rating, 6.0 or more").assertIsDisplayed().assertIsFocused()
  }

  @Test
  fun `lowers the year maximum from no maximum to 2020 in at most 9 presses`() {
    showSpecimen()

    press(Key.DirectionRight)
    press(Key.DirectionCenter)
    press(Key.DirectionRight)
    press(Key.DirectionDown, times = 6)

    value("Year, 1965 to 2020").assertIsDisplayed()
  }

  @Test
  fun `stops each bound at the other bound and keeps focus on its wheel`() {
    val received = showRange(60..62)

    press(Key.DirectionCenter)
    press(Key.DirectionUp, times = 4)
    composeTestRule.wheel("Minimum 6.2").assertIsFocused()
    press(Key.DirectionRight)
    press(Key.DirectionDown, times = 3)

    composeTestRule.wheel("Maximum 6.2").assertIsFocused()
    assertEquals(listOf(61..62, 62..62), received)
    value("Rating, 6.2 only").assertIsDisplayed()
  }

  @Test
  fun `stops each bound at its axis edge, where it reads as no minimum or no maximum`() {
    val received = showRange(1..99)

    press(Key.DirectionCenter)
    press(Key.DirectionDown, times = 3)
    composeTestRule.wheel("No minimum").assertIsFocused()
    press(Key.DirectionRight)
    press(Key.DirectionUp, times = 3)

    composeTestRule.wheel("No maximum").assertIsFocused()
    assertEquals(listOf(0..99, 0..100), received)
    value("Rating, Any").assertIsDisplayed()
  }

  @Test
  fun `keeps both rating wheels' bounds while each steps to its edge and back`() {
    assertSteadyWheels(RatingFilter, 1..99)
  }

  @Test
  fun `keeps both year wheels' bounds while each steps to its edge and back`() {
    assertSteadyWheels(YearFilter, 1895..2025)
  }

  @Test
  @Config(qualifiers = "+et")
  fun `keeps both rating wheels' bounds at their edges in Estonian at 1_2`() {
    assertSteadyWheels(RatingFilter, 1..99, fontScale = 1.2f)
  }

  @Test
  @Config(qualifiers = "+et")
  fun `keeps both year wheels' bounds at their edges in Estonian at 1_2`() {
    assertSteadyWheels(YearFilter, 1895..2025, fontScale = 1.2f)
  }

  @Test
  fun `shows a Minimum and a Maximum wheel with the values a press reaches, higher above`() {
    showSpecimen()

    press(Key.DirectionCenter)

    assertEquals(listOf("5.1", "5.0", "4.9"), composeTestRule.wheelTexts("Minimum 5.0"))
    assertEquals(listOf("", "No maximum", "9.9"), composeTestRule.wheelTexts("No maximum"))
    listOf("Minimum", "Maximum", "Press center or back to close.").forEach {
      composeTestRule.onNode(hasText(it) and hasAnyAncestor(isDialog())).assertIsDisplayed()
    }
  }

  @Test
  fun `moves between the two wheels and stops at both ends`() {
    showSpecimen()

    press(Key.DirectionCenter)
    press(Key.DirectionLeft)
    composeTestRule.wheel("Minimum 5.0").assertIsFocused()
    press(Key.DirectionRight)
    press(Key.DirectionRight)

    composeTestRule.wheel("No maximum").assertIsFocused()
    composeTestRule.onAllNodes(isDialog()).assertCountEquals(1)
  }

  @Test
  fun `moves focus between the two controls with arrows at rest and changes no value`() {
    showSpecimen()

    press(Key.DirectionRight)
    value("Year, 1965 or later").assertIsFocused()
    press(Key.DirectionUp)
    press(Key.DirectionDown)
    value("Year, 1965 or later").assertIsFocused()
    press(Key.DirectionLeft)

    value("Rating, 5.0 or more").assertIsFocused()
    value("Year, 1965 or later").assertIsDisplayed()
    composeTestRule.onAllNodes(isDialog()).assertCountEquals(0)
  }

  @Test
  fun `closes the wheels with back, keeping the changed value, and the specimen still shows`() {
    showSpecimen()

    press(Key.DirectionCenter)
    press(Key.DirectionUp)
    press(Key.Back)

    composeTestRule.onAllNodes(isDialog()).assertCountEquals(0)
    value("Rating, 5.1 or more").assertIsDisplayed().assertIsFocused()
    value("Year, 1965 or later").assertIsDisplayed()
  }

  @Test
  fun `visits every value in order while up is held, faster the longer it is held`() {
    val received = holdUp(0..100)
    val stepsByHalfSecond =
        List(3) {
          composeTestRule.mainClock.advanceTimeBy(500)
          received.size
        }
    composeTestRule.onNode(isDialog()).performKeyInput { keyUp(Key.DirectionUp) }
    composeTestRule.mainClock.advanceTimeBy(1_000)

    assertEquals((1..stepsByHalfSecond.last()).map { it..100 }, received)
    val perHalfSecond = stepsByHalfSecond.zipWithNext { a, b -> b - a }
    assertTrue("steps by half second $stepsByHalfSecond", stepsByHalfSecond[0] < perHalfSecond[0])
    assertTrue("steps by half second $stepsByHalfSecond", perHalfSecond[0] < perHalfSecond[1])
  }

  @Test
  fun `a quarter-second press steps exactly once`() {
    val received = holdUp(0..100)
    composeTestRule.mainClock.advanceTimeBy(250)
    composeTestRule.onNode(isDialog()).performKeyInput { keyUp(Key.DirectionUp) }
    composeTestRule.mainClock.advanceTimeBy(1_000)

    assertEquals(listOf(1..100), received)
  }

  @Test
  fun `a held up stops when focus moves to the other wheel`() {
    val received = holdUp(0..100)
    composeTestRule.mainClock.advanceTimeBy(1_000)
    composeTestRule.onNode(isDialog()).performKeyInput {
      pressKey(Key.DirectionRight)
      keyUp(Key.DirectionUp)
    }
    val atRelease = received.size
    composeTestRule.mainClock.advanceTimeBy(3_000)

    assertEquals(atRelease, received.size)
  }

  @Test
  fun `a held up stops the minimum at the maximum`() {
    val received = holdUp(0..10)
    composeTestRule.mainClock.advanceTimeBy(5_000)

    assertEquals((1..10).map { it..10 }, received)
  }

  @Test
  fun `reads each range in words and speaks it with the label`() {
    val ranges = listOf(0..100, 50..100, 0..70, 70..70, 10..20)
    composeTestRule.setContent {
      AppTheme {
        Row {
          ranges.forEach { range ->
            RangeControl(RangeFilter("Rating", FilterIcon.Rating, TenthsAxis), range, {})
          }
        }
      }
    }

    listOf("Any", "5.0 or more", "7.0 or less", "7.0 only", "1.0 to 2.0").forEach {
      value("Rating, $it").assertIsDisplayed()
    }
    listOf("Any", "5.0", "or more", "or less", "only", "1.0", "to", "2.0").forEach {
      composeTestRule.onAllNodesWithText(it, useUnmergedTree = true).onFirst().assertIsDisplayed()
    }
  }

  @Test
  fun `rejects a range outside its axis`() {
    assertThrows(IllegalArgumentException::class.java) {
      composeTestRule.setContent {
        AppTheme { RangeControl(RangeFilter("Rating", FilterIcon.Rating, TenthsAxis), 0..101, {}) }
      }
    }
  }

  @Test
  fun `keeps both controls and each open dialog inside the safe area, at an unchanged size`() {
    showSpecimen()
    val outside = mutableListOf<String>()
    listOf("Rating, 5.0 or more", "Year, 1965 or later").forEach { restText ->
      val rest = value(restText)
      if (rest.isOutsideSafeArea()) outside += restText
      val closedBounds = rest.getBoundsInRoot()

      rest.assertIsFocused()
      press(Key.DirectionCenter)

      val screen = dialog().getBoundsInRoot()
      assertEquals(960f, screen.width.value, 1f)
      assertEquals(540f, screen.height.value, 1f)
      composeTestRule.dialogPartsOutsideSafeArea().forEach {
        outside += "$restText dialog part $it"
      }
      assertEquals(restText, closedBounds, rest.getBoundsInRoot())
      press(Key.DirectionCenter)
      press(Key.DirectionRight)
    }
    assertEquals(emptyList<String>(), outside)
  }

  private fun showSpecimen() {
    composeTestRule.setContent { AppTheme { RangeControlSpecimen() } }
  }

  private fun holdUp(start: IntRange): List<IntRange> {
    val received = showRange(start)
    press(Key.DirectionCenter)
    composeTestRule.onAllNodes(isDialog()).assertCountEquals(1)
    composeTestRule.mainClock.autoAdvance = false
    composeTestRule.onNode(isDialog()).performKeyInput { keyDown(Key.DirectionUp) }
    return received
  }

  private fun assertSteadyWheels(filter: RangeFilter, start: IntRange, fontScale: Float = 1.0f) {
    val received = showRange(start, filter, fontScale)
    press(Key.DirectionCenter)
    val bounds = mutableListOf(composeTestRule.wheelBounds())
    listOf(
            Key.DirectionDown,
            Key.DirectionUp,
            Key.DirectionRight,
            Key.DirectionUp,
            Key.DirectionDown,
        )
        .forEach {
          press(it)
          bounds += composeTestRule.wheelBounds()
        }

    val axis = filter.axis.values
    assertEquals(listOf(axis.first..start.last, start, start.first..axis.last, start), received)
    assertEquals(bounds.toString(), 1, bounds.distinct().size)
  }

  private fun showRange(
      start: IntRange,
      filter: RangeFilter = RatingFilter,
      fontScale: Float = 1.0f,
  ): List<IntRange> {
    val received = mutableListOf<IntRange>()
    composeTestRule.setContent {
      val focus = remember { FocusRequester() }
      LaunchedEffect(Unit) { focus.requestFocus() }
      var range by remember { mutableStateOf(start) }
      DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
        AppTheme {
          RangeControl(
              filter,
              range,
              onRangeChange = {
                received += it
                range = it
              },
              Modifier.focusRequester(focus),
          )
        }
      }
    }
    return received
  }

  private fun press(key: Key, times: Int = 1) {
    repeat(times) { composeTestRule.pressRemote(key) }
  }

  private fun dialog() = composeTestRule.onNode(isDialog())

  private fun value(spoken: String) = composeTestRule.onNode(hasContentDescription(spoken))

  private companion object {
    val TenthsAxis = RangeAxis(0..100) { "${it / 10}.${it % 10}" }
    val RatingFilter = RangeFilter("Rating", FilterIcon.Rating, TenthsAxis)
    val YearFilter = RangeFilter("Year", FilterIcon.Year, RangeAxis(1894..2026) { "$it" })
  }
}
