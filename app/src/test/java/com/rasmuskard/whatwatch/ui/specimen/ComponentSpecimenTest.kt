package com.rasmuskard.whatwatch.ui.specimen

import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import org.junit.Assert.assertEquals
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
