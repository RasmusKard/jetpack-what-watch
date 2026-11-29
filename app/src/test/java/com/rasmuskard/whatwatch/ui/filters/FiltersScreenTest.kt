package com.rasmuskard.whatwatch.ui.filters

import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.data.Bounds
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.GenreChoice
import com.rasmuskard.whatwatch.data.TitleKinds
import com.rasmuskard.whatwatch.ui.pressRemote
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import java.time.Year
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FiltersScreenTest {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  private val viewModel = FiltersViewModel()

  @Test
  fun `turns movies off in 1 press, and a press on TV shows, the only kind left, keeps it on`() {
    showScreen()

    press(listOf(Key.DirectionCenter, Key.DirectionRight, Key.DirectionCenter))

    composeTestRule.onNodeWithText("Movies").assertIsNotSelected()
    composeTestRule.onNodeWithText("TV shows").assertIsSelected().assertIsFocused()
    assertEquals(TitleKinds.Shows, viewModel.filters.value.kinds)
  }

  @Test
  fun `lowers the newest year and raises it back to no maximum in 6 presses`() {
    showScreen()
    val currentYear = Year.now().value

    press(listOf(Key.DirectionDown, Key.DirectionDown, Key.DirectionCenter))
    press(listOf(Key.DirectionRight, Key.DirectionDown))

    assertEquals(Bounds(min = 1965, max = currentYear - 1), viewModel.filters.value.years)

    press(listOf(Key.DirectionUp))

    composeTestRule.onNodeWithText("No maximum").assertIsDisplayed()
    assertEquals(Bounds(min = 1965, max = null), viewModel.filters.value.years)
  }

  @Test
  fun `reaches every control and resets two changed filters in 10 presses`() {
    showScreen()

    press(listOf(Key.DirectionCenter))
    press(listOf(Key.DirectionDown, Key.DirectionDown, Key.DirectionDown, Key.DirectionRight))
    composeTestRule.onNodeWithText("10,000 votes or more").assertIsFocused()
    press(listOf(Key.DirectionDown))
    composeTestRule.onNodeWithText("Any genre").assertIsFocused()
    press(listOf(Key.DirectionDown, Key.DirectionDown, Key.DirectionCenter))

    composeTestRule.onNodeWithText("Reset filters").assertIsFocused()
    composeTestRule.onNodeWithText("Movies").assertIsSelected()
    composeTestRule.onNodeWithText("5,000 votes or more").assertIsDisplayed()
    assertEquals(Filters.Default, viewModel.filters.value)
  }

  @Test
  fun `rolls the changed filters in 7 presses`() {
    showScreen()

    press(listOf(Key.DirectionCenter))
    press(List(5) { Key.DirectionDown })
    composeTestRule.onNodeWithText("Roll").assertIsFocused()
    press(listOf(Key.DirectionCenter))

    assertEquals(listOf(Filters.Default.copy(kinds = TitleKinds.Shows)), rolled)
  }

  @Test
  fun `clears every chosen genre in at most 12 presses, and Clear keeps focus`() {
    viewModel.update(
        Filters.Default.copy(
            genres = mapOf("Drama" to GenreChoice.Included, "Horror" to GenreChoice.Excluded),
        ),
    )
    showScreen()

    press(List(4) { Key.DirectionDown } + Key.DirectionCenter)
    press(List(6) { Key.DirectionDown } + Key.DirectionCenter)

    composeTestRule.onNodeWithText("Clear").assertIsFocused()
    assertEquals(emptyMap<String, GenreChoice>(), viewModel.filters.value.genres)

    press(listOf(Key.DirectionCenter))
    composeTestRule.onNodeWithText("Clear").assertIsFocused()
    press(listOf(Key.DirectionRight, Key.DirectionCenter))
    composeTestRule.onNodeWithText("Any genre").assertIsFocused()
  }

  private val rolled = mutableListOf<Filters>()

  private fun showScreen() {
    composeTestRule.setContent {
      AppTheme { FiltersRoute(onRoll = { rolled += it }, viewModel = viewModel) }
    }
  }

  private fun press(keys: List<Key>) = keys.forEach { composeTestRule.pressRemote(it) }
}
