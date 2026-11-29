package com.rasmuskard.whatwatch.ui.filters

import android.graphics.Bitmap
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.FakeImageLoaderRule
import com.rasmuskard.whatwatch.data.Bounds
import com.rasmuskard.whatwatch.data.FakeTitleRepository
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.Genre
import com.rasmuskard.whatwatch.data.GenreChoice
import com.rasmuskard.whatwatch.data.InMemoryFilterPresetStore
import com.rasmuskard.whatwatch.data.InMemoryLastFiltersStore
import com.rasmuskard.whatwatch.data.TitleKinds
import com.rasmuskard.whatwatch.navigation.Route
import com.rasmuskard.whatwatch.ui.colorsIn
import com.rasmuskard.whatwatch.ui.component.POSTER_WALL_TAG
import com.rasmuskard.whatwatch.ui.pressRemote
import com.rasmuskard.whatwatch.ui.screenPixels
import com.rasmuskard.whatwatch.ui.specimen.isOutsideSafeArea
import com.rasmuskard.whatwatch.ui.specimen.textLayout
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import java.time.Year
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FiltersScreenTest {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  @get:Rule val noWallFromApi = FakeImageLoaderRule(fails = { true })

  private val store = InMemoryFilterPresetStore()
  private val lastFilters = InMemoryLastFiltersStore()
  private val viewModel = FiltersViewModel(store, FakeTitleRepository(), lastFilters)
  private val rolled = mutableListOf<Filters>()

  @Test
  fun `turns movies off in 3 presses, and 2 more on TV shows, the only kind left, keep it on`() {
    showScreen()

    press(listOf(Key.DirectionLeft, Key.DirectionLeft, Key.DirectionCenter))
    press(listOf(Key.DirectionRight, Key.DirectionCenter))

    composeTestRule.onNodeWithText("Movies").assertIsNotSelected()
    composeTestRule.onNodeWithText("TV shows").assertIsSelected().assertIsFocused()
    assertEquals(TitleKinds.Shows, viewModel.uiState.value.filters.kinds)
  }

  @Test
  fun `lowers the newest year and raises it back to no maximum in 7 presses`() {
    showScreen()
    val currentYear = Year.now().value

    press(listOf(Key.DirectionLeft, Key.DirectionDown, Key.DirectionDown, Key.DirectionCenter))
    press(listOf(Key.DirectionRight, Key.DirectionDown))

    assertEquals(Bounds(min = 1965, max = currentYear - 1), viewModel.uiState.value.filters.years)

    press(listOf(Key.DirectionUp))

    composeTestRule.onNodeWithText("No maximum").assertIsDisplayed()
    assertEquals(Bounds(min = 1965, max = null), viewModel.uiState.value.filters.years)
  }

  @Test
  fun `reaches every control and resets two changed filters in 12 presses`() {
    showScreen()

    press(listOf(Key.DirectionLeft, Key.DirectionLeft, Key.DirectionCenter))
    press(listOf(Key.DirectionDown, Key.DirectionDown, Key.DirectionDown, Key.DirectionRight))
    composeTestRule.onNodeWithText("10,000 votes or more").assertIsFocused()
    press(listOf(Key.DirectionDown))
    composeTestRule.onNodeWithText("Any genre").assertIsFocused()
    press(listOf(Key.DirectionRight, Key.DirectionDown, Key.DirectionDown))
    composeTestRule.onNodeWithText("Reset filters").assertIsFocused()
    press(listOf(Key.DirectionCenter))

    composeTestRule.onNodeWithText("Roll").assertIsFocused()
    composeTestRule.onNodeWithText("Reset filters").assertIsNotEnabled()
    composeTestRule.onNodeWithText("Movies").assertIsSelected()
    composeTestRule.onNodeWithText("5,000 votes or more").assertIsDisplayed()
    assertEquals(Filters.Default, viewModel.uiState.value.filters)
  }

  @Test
  fun `rolls the changed filters in 4 presses`() {
    showScreen()

    press(listOf(Key.DirectionLeft, Key.DirectionCenter, Key.DirectionRight))
    composeTestRule.onNodeWithText("Roll").assertIsFocused()
    press(listOf(Key.DirectionCenter))

    assertEquals(listOf(Filters.Default.copy(kinds = TitleKinds.Movies)), rolled)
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
  fun `after changing Rating, rolls in at most 2 presses`() {
    showScreen()
    press(listOf(Key.DirectionLeft, Key.DirectionDown, Key.DirectionCenter))
    press(listOf(Key.DirectionUp, Key.DirectionCenter))
    composeTestRule.onNodeWithText("5.1 or more").assertIsFocused()

    press(listOf(Key.DirectionRight, Key.DirectionCenter))

    assertEquals(listOf(Filters.Default.copy(ratingTenths = Bounds(min = 51, max = null))), rolled)
  }

  @Test
  fun `disables Reset filters at the defaults, and enables it once a filter changes`() {
    showScreen()

    composeTestRule.onNodeWithText("Reset filters").assertIsNotEnabled()

    press(listOf(Key.DirectionLeft, Key.DirectionCenter))

    composeTestRule.onNodeWithText("Reset filters").assertIsEnabled()
  }

  @Test
  fun `keeps Reset filters disabled after a genre goes from off through included and excluded back to off`() {
    showScreen()

    press(listOf(Key.DirectionLeft) + List(4) { Key.DirectionDown })
    press(List(4) { Key.DirectionCenter } + Key.Back)

    composeTestRule.onNodeWithText("Any genre").assertIsFocused()
    composeTestRule.onNodeWithText("Reset filters").assertIsNotEnabled()
    assertEquals(Filters.Default, viewModel.uiState.value.filters)
  }

  @Test
  fun `moves from Genres to Roll in 1 press past an enabled Reset, and back to Genres in 1 more`() {
    viewModel.update(Filters.Default.copy(kinds = TitleKinds.Shows))
    showScreen()
    press(listOf(Key.DirectionLeft) + List(4) { Key.DirectionDown })

    press(listOf(Key.DirectionRight))
    composeTestRule.onNodeWithText("Roll").assertIsFocused()

    press(listOf(Key.DirectionLeft))
    composeTestRule.onNodeWithText("Any genre").assertIsFocused()
  }

  @Test
  fun `reaches Roll from the votes slider in 2 presses through Year, and Left lands on Year`() {
    showScreen()
    press(listOf(Key.DirectionLeft) + List(3) { Key.DirectionDown })
    composeTestRule.onNodeWithText("5,000 votes or more").assertIsFocused()

    press(listOf(Key.DirectionUp, Key.DirectionRight))
    composeTestRule.onNodeWithText("Roll").assertIsFocused()

    press(listOf(Key.DirectionLeft))
    composeTestRule.onNodeWithText("1965 or more").assertIsFocused()
  }

  @Test
  fun `keeps focus on the Type row when Up is pressed on TV shows and Movies, in 4 presses`() {
    showScreen()

    press(listOf(Key.DirectionLeft, Key.DirectionUp))
    composeTestRule.onNodeWithText("TV shows").assertIsFocused()

    press(listOf(Key.DirectionLeft, Key.DirectionUp))
    composeTestRule.onNodeWithText("Movies").assertIsFocused()
  }

  @Test
  fun `clears every chosen genre in at most 13 presses, and Clear keeps focus`() {
    viewModel.update(
        Filters.Default.copy(
            genres =
                mapOf(Genre.Drama to GenreChoice.Included, Genre.Horror to GenreChoice.Excluded),
        ),
    )
    showScreen()

    press(listOf(Key.DirectionLeft) + List(4) { Key.DirectionDown } + Key.DirectionCenter)
    press(List(6) { Key.DirectionDown } + Key.DirectionCenter)

    composeTestRule.onNodeWithText("Clear").assertIsFocused()
    assertEquals(emptyMap<Genre, GenreChoice>(), viewModel.uiState.value.filters.genres)

    press(listOf(Key.DirectionCenter))
    composeTestRule.onNodeWithText("Clear").assertIsFocused()
    press(listOf(Key.DirectionRight, Key.DirectionCenter))
    composeTestRule.onNodeWithText("Any genre").assertIsFocused()
  }

  @Test
  fun `saves and loads a changed preset in 5 presses without rolling`() {
    viewModel.update(Filters.Default.copy(kinds = TitleKinds.Shows))
    showScreen()

    press(listOf(Key.DirectionDown, Key.DirectionCenter))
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
  fun `opens an empty presets dialog in 2 presses and back returns focus to Presets`() {
    showScreen()

    press(listOf(Key.DirectionDown, Key.DirectionCenter))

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

  @Test
  fun `lays out Roll, Presets and Reset filters in the right half, inside the safe area`() {
    showScreen()

    val misplaced =
        listOf("Roll", "Presets", "Reset filters").filter {
          val node = composeTestRule.onNodeWithText(it)
          node.isOutsideSafeArea() || node.getUnclippedBoundsInRoot().left < 480.dp
        }
    assertEquals(emptyList<String>(), misplaced)
  }

  @Test
  fun `shows both genre tags whole inside the filter column at text scale 1_0`() {
    assertGenreTagsFit(fontScale = 1.0f)
  }

  @Test
  fun `shows both genre tags whole inside the filter column at text scale 1_2`() {
    assertGenreTagsFit(fontScale = 1.2f)
  }

  private val longNames = listOf(Genre.Documentary, Genre.FilmNoir, Genre.GameShow, Genre.History)

  private val shortNames =
      listOf(Genre.Adventure, Genre.Animation, Genre.Biography, Genre.RealityTv)

  private val longGenreTags =
      listOf(
          genreChoices(longNames, shortNames),
          genreChoices(shortNames, longNames),
          genreChoices(
              longNames + Genre.entries.drop(Genre.History.ordinal + 1),
              listOf(Genre.Action),
          ),
      )

  private fun genreChoices(included: List<Genre>, excluded: List<Genre>) =
      included.associateWith { GenreChoice.Included } +
          excluded.associateWith { GenreChoice.Excluded }

  private fun assertGenreTagsFit(fontScale: Float) {
    composeTestRule.setContent {
      DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
        AppTheme { FiltersRoute(onRoll = {}, viewModel = viewModel) }
      }
    }
    val panelLeft = composeTestRule.onNodeWithText("Roll").getUnclippedBoundsInRoot().left

    val cut =
        (listOf(wideGenres) + longGenreTags).flatMap { genres ->
          viewModel.update(Filters.Default.copy(genres = genres))
          val summary =
              composeTestRule
                  .onNodeWithContentDescription("Genres:", substring = true)
                  .getUnclippedBoundsInRoot()
          assertTrue(summary.right < panelLeft)
          listOf(GenreChoice.Included, GenreChoice.Excluded)
              .map { choice -> genres.keys.first { genres[it] == choice } }
              .filter {
                val tag =
                    composeTestRule.onNodeWithText(
                        it.apiName,
                        substring = true,
                        useUnmergedTree = true,
                    )
                val bounds = tag.getUnclippedBoundsInRoot()
                tag.textLayout().hasVisualOverflow ||
                    bounds.right > summary.right ||
                    bounds.bottom > summary.bottom
              }
        }
    assertEquals(emptyList<Genre>(), cut)
  }

  @Test
  fun `shows placeholder posters to the right edge without an API wall, and no text over them outside the panel`() {
    viewModel.update(Filters.Default.copy(genres = wideGenres))
    showScreen()
    val pixels = composeTestRule.screenPixels()
    val safeAreaWidth = pixels.width * 48 / 960

    val rightMargin = pixels.colorsIn(pixels.width - safeAreaWidth until pixels.width, rows(pixels))
    val leftMargin = pixels.colorsIn(0 until safeAreaWidth, rows(pixels))
    val panel =
        listOf("Roll", "Presets", "Reset filters")
            .map { composeTestRule.onNodeWithText(it).fetchSemanticsNode().boundsInRoot }
            .reduce { a, b ->
              Rect(
                  minOf(a.left, b.left),
                  minOf(a.top, b.top),
                  maxOf(a.right, b.right),
                  maxOf(a.bottom, b.bottom),
              )
            }
    val wall = composeTestRule.onNodeWithTag(POSTER_WALL_TAG).fetchSemanticsNode().boundsInRoot
    val textOverWall =
        composeTestRule
            .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text))
            .fetchSemanticsNodes()
            .filter { it.boundsInRoot.overlaps(wall) && !panel.contains(it.boundsInRoot) }
            .map { it.config[SemanticsProperties.Text] }

    assertTrue("only ${rightMargin.size} colours", rightMargin.size > 2)
    assertEquals(1, leftMargin.size)
    assertEquals(emptyList<Any>(), textOverWall)
    composeTestRule.onNodeWithText("Roll").assertIsFocused()
  }

  private val wideGenres =
      genreChoices(
          included = listOf(Genre.Adventure, Genre.Animation, Genre.Biography, Genre.Documentary),
          excluded = listOf(Genre.FilmNoir, Genre.GameShow, Genre.History, Genre.RealityTv),
      )

  private fun Rect.contains(other: Rect) =
      other.left >= left && other.top >= top && other.right <= right && other.bottom <= bottom

  private fun rows(pixels: Bitmap) = 0 until pixels.height step 4

  private fun showScreen() {
    composeTestRule.setContent {
      AppTheme { FiltersRoute(onRoll = { rolled += it }, viewModel = viewModel) }
    }
  }

  private fun press(keys: List<Key>) = keys.forEach { composeTestRule.pressRemote(it) }
}
