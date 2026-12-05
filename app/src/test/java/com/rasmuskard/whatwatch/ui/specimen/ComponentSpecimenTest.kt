package com.rasmuskard.whatwatch.ui.specimen

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.ui.assertFocusRingWhole
import com.rasmuskard.whatwatch.ui.screenPixels
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import com.rasmuskard.whatwatch.ui.theme.Palette
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ComponentSpecimenTest {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  @Before
  fun showSpecimen() {
    composeTestRule.setContent { AppTheme { ComponentSpecimen() } }
  }

  @Test
  fun `presses Roll, the first button, in at most 1 press`() {
    composeTestRule.onNodeWithText("Roll").assertIsFocused()

    composeTestRule.onRoot().performKeyInput { pressKey(Key.DirectionCenter) }

    composeTestRule.onNodeWithText("Last pressed: Roll").assertIsDisplayed()
  }

  @Test
  fun `presses Open in Plex past the disabled Reset in at most 2 presses`() {
    composeTestRule.onRoot().performKeyInput { pressKey(Key.DirectionRight) }
    composeTestRule.onNodeWithText("Open in Plex").assertIsFocused()

    composeTestRule.onRoot().performKeyInput { pressKey(Key.DirectionCenter) }

    composeTestRule.onNodeWithText("Last pressed: Open in Plex").assertIsDisplayed()
  }

  @Test
  fun `turns Movies off in at most 2 presses`() {
    composeTestRule.onNodeWithText("Movies").assertIsSelected()

    composeTestRule.onRoot().performKeyInput {
      pressKey(Key.DirectionDown)
      pressKey(Key.DirectionCenter)
    }

    composeTestRule.onNodeWithText("Movies").assertIsFocused().assertIsNotSelected()
  }

  @Test
  fun `turns TV shows on in at most 3 presses`() {
    composeTestRule.onNodeWithText("TV shows").assertIsNotSelected()

    composeTestRule.onRoot().performKeyInput {
      pressKey(Key.DirectionDown)
      pressKey(Key.DirectionRight)
      pressKey(Key.DirectionCenter)
    }

    composeTestRule.onNodeWithText("TV shows").assertIsFocused().assertIsSelected()
    composeTestRule.onNodeWithText("Movies").assertIsSelected()
  }

  @Test
  fun `says which of the three choices each genre starts in`() {
    composeTestRule.onNodeWithText("Action").assertChoice("Off")
    composeTestRule.onNodeWithText("Comedy").assertChoice("Included")
    composeTestRule.onNodeWithText("Drama").assertChoice("Excluded")
  }

  @Test
  fun `cycles Action from off through included and excluded back to off in at most 5 presses`() {
    composeTestRule.onRoot().performKeyInput {
      pressKey(Key.DirectionDown)
      pressKey(Key.DirectionDown)
      pressKey(Key.DirectionCenter)
    }
    composeTestRule.onNodeWithText("Action").assertIsFocused().assertChoice("Included")

    composeTestRule.onRoot().performKeyInput { pressKey(Key.DirectionCenter) }
    composeTestRule.onNodeWithText("Action").assertChoice("Excluded")

    composeTestRule.onRoot().performKeyInput { pressKey(Key.DirectionCenter) }
    composeTestRule.onNodeWithText("Action").assertIsFocused().assertChoice("Off")
  }

  @Test
  fun `excludes the included Comedy in at most 4 presses`() {
    composeTestRule.onRoot().performKeyInput {
      pressKey(Key.DirectionDown)
      pressKey(Key.DirectionDown)
      pressKey(Key.DirectionRight)
      pressKey(Key.DirectionCenter)
    }

    composeTestRule.onNodeWithText("Comedy").assertIsFocused().assertChoice("Excluded")
    composeTestRule.onNodeWithText("Action").assertChoice("Off")
  }

  @Test
  fun `keeps focus on TV shows, the last chip of its row, when pressing right`() {
    composeTestRule.onRoot().performKeyInput {
      pressKey(Key.DirectionDown)
      pressKey(Key.DirectionRight)
      pressKey(Key.DirectionRight)
    }

    composeTestRule.onNodeWithText("TV shows").assertIsFocused()
  }

  @Test
  fun `shows the whole ring on TV shows, the last chip of its row`() {
    composeTestRule.onRoot().performKeyInput {
      pressKey(Key.DirectionDown)
      pressKey(Key.DirectionRight)
    }

    composeTestRule.assertFocusRingWhole(composeTestRule.onNodeWithText("TV shows"))
  }

  @Test
  fun `draws the disabled Reset's text in Linen at 50 percent over its fill`() {
    val pixels = composeTestRule.screenPixels()
    val bounds = composeTestRule.onNodeWithText("Reset").assertIsNotEnabled().getBoundsInRoot()
    fun at(x: Dp, y: Dp) = Color(pixels.getPixel((x.value * 2).toInt(), (y.value * 2).toInt()))
    val middle = (bounds.top + bounds.bottom) / 2
    val fill = at(bounds.left + 6.dp, middle)
    val text =
        ((bounds.left + 16.dp).value.toInt()..(bounds.right - 16.dp).value.toInt())
            .flatMap { x -> listOf(-4, -2, 0, 2, 4).map { at(x.dp, middle + it.dp) } }
            .maxBy { it.luminance() }

    val expected = Palette.Linen.copy(alpha = 0.5f).compositeOver(fill)
    assertTrue(
        "text $text, expected $expected",
        listOf(Color::red, Color::green, Color::blue).all {
          abs(it(text) - it(expected)) <= 2f / 255
        },
    )
  }

  @Test
  fun `lays out the section labels, every button and every chip inside the safe area`() {
    val outsideSafeArea =
        listOf(
                "Button",
                "Roll",
                "Reset",
                "Open in Plex",
                "Roll again",
                "Delete preset",
                "Chip",
                "Movies",
                "TV shows",
                "Genre chip",
                "Action",
                "Comedy",
                "Drama",
                "Horror",
                "Romance",
                "Thriller",
            )
            .filter { composeTestRule.onNodeWithText(it).isOutsideSafeArea() }
    assertEquals(emptyList<String>(), outsideSafeArea)
  }
}

private fun SemanticsNodeInteraction.assertChoice(spoken: String): SemanticsNodeInteraction =
    assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, spoken))
