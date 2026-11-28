package com.rasmuskard.whatwatch.ui.specimen

import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTestConfig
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
  fun `lays out the section labels, every button and every chip inside the safe area`() {
    val outsideSafeArea =
        listOf("Button", "Roll", "Reset", "Open in Plex", "Chip", "Movies", "TV shows").filter {
          composeTestRule.onNodeWithText(it).isOutsideSafeArea()
        }
    assertEquals(emptyList<String>(), outsideSafeArea)
  }
}
