package com.rasmuskard.whatwatch.ui.filters

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.data.Bounds
import com.rasmuskard.whatwatch.data.FakeTitleRepository
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.GenreChoice
import com.rasmuskard.whatwatch.data.InMemoryFilterPresetStore
import com.rasmuskard.whatwatch.data.InMemoryLastFiltersStore
import com.rasmuskard.whatwatch.data.TitleKinds
import com.rasmuskard.whatwatch.navigation.Route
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

  private val store = InMemoryFilterPresetStore()
  private val lastFilters = InMemoryLastFiltersStore()
  private val viewModel = FiltersViewModel(store, FakeTitleRepository(), lastFilters)
  private val rolled = mutableListOf<Filters>()

  @Test
  fun `turns movies off in 6 presses, and a press on TV shows, the only kind left, keeps it on`() {
    showScreen()

    press(upToMovies + listOf(Key.DirectionCenter, Key.DirectionRight, Key.DirectionCenter))

    composeTestRule.onNodeWithText("Movies").assertIsNotSelected()
    composeTestRule.onNodeWithText("TV shows").assertIsSelected().assertIsFocused()
    assertEquals(TitleKinds.Shows, viewModel.uiState.value.filters.kinds)
  }

  @Test
  fun `lowers the newest year and raises it back to no maximum in 11 presses`() {
    showScreen()
    val currentYear = Year.now().value

    press(upToMovies + listOf(Key.DirectionDown, Key.DirectionDown, Key.DirectionCenter))
    press(listOf(Key.DirectionRight, Key.DirectionDown))

    assertEquals(Bounds(min = 1965, max = currentYear - 1), viewModel.uiState.value.filters.years)

    press(listOf(Key.DirectionUp))

    composeTestRule.onNodeWithText("No maximum").assertIsDisplayed()
    assertEquals(Bounds(min = 1965, max = null), viewModel.uiState.value.filters.years)
  }

  @Test
  fun `reaches every control and resets two changed filters in 15 presses`() {
    showScreen()

    press(upToMovies + Key.DirectionCenter)
    press(listOf(Key.DirectionDown, Key.DirectionDown, Key.DirectionDown, Key.DirectionRight))
    composeTestRule.onNodeWithText("10,000 votes or more").assertIsFocused()
    press(listOf(Key.DirectionDown))
    composeTestRule.onNodeWithText("Any genre").assertIsFocused()
    press(listOf(Key.DirectionDown, Key.DirectionDown, Key.DirectionCenter))

    composeTestRule.onNodeWithText("Reset filters").assertIsFocused()
    composeTestRule.onNodeWithText("Movies").assertIsSelected()
    composeTestRule.onNodeWithText("5,000 votes or more").assertIsDisplayed()
    assertEquals(Filters.Default, viewModel.uiState.value.filters)
  }

  @Test
  fun `rolls the restored filters from launch in 1 press`() {
    val restored = Filters.Default.copy(kinds = TitleKinds.Shows, minVotes = 50_000)
    lastFilters.save(restored)
    val restarted = FiltersViewModel(store, FakeTitleRepository(), lastFilters)
    composeTestRule.setContent {
      AppTheme { FiltersRoute(onRoll = { rolled += it }, viewModel = restarted) }
    }

    press(listOf(Key.DirectionCenter))

    assertEquals(listOf(restored), rolled)
  }

  @Test
  fun `rolls the changed filters in 12 presses`() {
    showScreen()

    press(upToMovies + Key.DirectionCenter)
    press(List(5) { Key.DirectionDown })
    composeTestRule.onNodeWithText("Roll").assertIsFocused()
    press(listOf(Key.DirectionCenter))

    assertEquals(listOf(Filters.Default.copy(kinds = TitleKinds.Shows)), rolled)
  }

  @Test
  fun `clears every chosen genre in at most 17 presses, and Clear keeps focus`() {
    viewModel.update(
        Filters.Default.copy(
            genres = mapOf("Drama" to GenreChoice.Included, "Horror" to GenreChoice.Excluded),
        ),
    )
    showScreen()

    press(upToMovies)
    press(List(4) { Key.DirectionDown } + Key.DirectionCenter)
    press(List(6) { Key.DirectionDown } + Key.DirectionCenter)

    composeTestRule.onNodeWithText("Clear").assertIsFocused()
    assertEquals(emptyMap<String, GenreChoice>(), viewModel.uiState.value.filters.genres)

    press(listOf(Key.DirectionCenter))
    composeTestRule.onNodeWithText("Clear").assertIsFocused()
    press(listOf(Key.DirectionRight, Key.DirectionCenter))
    composeTestRule.onNodeWithText("Any genre").assertIsFocused()
  }

  @Test
  fun `saves and loads a changed preset in 6 presses without rolling`() {
    viewModel.update(Filters.Default.copy(kinds = TitleKinds.Shows))
    showScreen()

    press(listOf(Key.DirectionDown, Key.DirectionDown, Key.DirectionCenter))
    composeTestRule.onNodeWithText("Save current filters").assertIsFocused()
    press(listOf(Key.DirectionCenter))
    composeTestRule.onNodeWithText("Preset 1").assertIsDisplayed()
    composeTestRule.onNodeWithText("Save current filters").assertIsFocused()

    viewModel.update(Filters.Default)
    composeTestRule.waitForIdle()

    press(listOf(Key.DirectionDown, Key.DirectionCenter))

    composeTestRule.onNodeWithText("Saved presets").assertDoesNotExist()
    composeTestRule.onNodeWithText("Presets").assertIsFocused()
    composeTestRule.onNodeWithText("TV shows").assertIsSelected()
    composeTestRule.onNodeWithText("Movies").assertIsNotSelected()
    assertEquals(emptyList<Filters>(), rolled)
  }

  @Test
  fun `opens an empty presets dialog in 3 presses and back returns focus to Presets`() {
    showScreen()

    press(listOf(Key.DirectionDown, Key.DirectionDown, Key.DirectionCenter))

    composeTestRule.onNodeWithText("Saved presets").assertIsDisplayed()
    composeTestRule.onNodeWithText("No saved presets yet.").assertIsDisplayed()
    composeTestRule.onNodeWithText("Save current filters").assertIsFocused()

    press(listOf(Key.Back))

    composeTestRule.onNodeWithText("Saved presets").assertDoesNotExist()
    composeTestRule.onNodeWithText("Presets").assertIsFocused()
    assertEquals(Filters.Default, viewModel.uiState.value.filters)
  }

  @Test
  fun `focuses Roll on launch, rolls in 1 press, and focuses Roll after back from a result`() {
    val backStack = mutableStateListOf<Route>(Route.Filters)
    composeTestRule.setContent {
      AppTheme {
        NavDisplay(
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator()),
            entryProvider =
                entryProvider {
                  entry<Route.Filters> {
                    FiltersRoute(
                        onRoll = { backStack.add(Route.Result(it)) },
                        viewModel = viewModel,
                    )
                  }
                  entry<Route.Result> { Text("Result") }
                },
        )
      }
    }
    composeTestRule.onNodeWithText("Roll").assertIsFocused()

    press(listOf(Key.DirectionCenter))
    composeTestRule.onNodeWithText("Result").assertIsDisplayed()
    composeTestRule.runOnUiThread { backStack.removeLastOrNull() }

    composeTestRule.onNodeWithText("Roll").assertIsFocused()
  }

  private val upToMovies = List(5) { Key.DirectionUp }

  private fun showScreen() {
    composeTestRule.setContent {
      AppTheme { FiltersRoute(onRoll = { rolled += it }, viewModel = viewModel) }
    }
  }

  private fun press(keys: List<Key>) = keys.forEach { composeTestRule.pressRemote(it) }
}
