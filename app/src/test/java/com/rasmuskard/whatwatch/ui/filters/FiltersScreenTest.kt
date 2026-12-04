package com.rasmuskard.whatwatch.ui.filters

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties.Text as TextKey
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.data.ApiError
import com.rasmuskard.whatwatch.data.ApiResult
import com.rasmuskard.whatwatch.data.Bounds
import com.rasmuskard.whatwatch.data.FakeTitleRepository
import com.rasmuskard.whatwatch.data.FilterPreset
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.Genre
import com.rasmuskard.whatwatch.data.GenreChoice
import com.rasmuskard.whatwatch.data.TitleKinds
import com.rasmuskard.whatwatch.data.fakeRelease
import com.rasmuskard.whatwatch.navigation.Route
import com.rasmuskard.whatwatch.ui.colorsIn
import com.rasmuskard.whatwatch.ui.component.POSTER_WALL_TAG
import com.rasmuskard.whatwatch.ui.screenPixels
import com.rasmuskard.whatwatch.ui.specimen.isOutsideSafeArea
import com.rasmuskard.whatwatch.ui.specimen.textLayout
import com.rasmuskard.whatwatch.ui.theme.AppColorScheme
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import com.rasmuskard.whatwatch.update.AvailableUpdate
import com.rasmuskard.whatwatch.update.InstallState
import com.rasmuskard.whatwatch.update.testAppUpdater
import java.time.Year
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FiltersScreenTest : FiltersScreenHarness() {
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
    press(listOf(Key.DirectionRight, Key.DirectionDown, Key.DirectionRight))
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
    val restarted = FiltersViewModel(store, FakeTitleRepository(), lastFilters, testAppUpdater())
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
  fun `clears every chosen genre in at most 15 presses, and Clear keeps focus`() {
    viewModel.update(
        Filters.Default.copy(
            genres =
                mapOf(Genre.Drama to GenreChoice.Included, Genre.Horror to GenreChoice.Excluded),
        ),
    )
    showScreen()

    press(listOf(Key.DirectionLeft) + List(4) { Key.DirectionDown } + Key.DirectionCenter)
    press(List(7) { Key.DirectionDown } + Key.DirectionLeft + Key.DirectionCenter)

    composeTestRule.onNodeWithText("Clear").assertIsFocused()
    assertEquals(emptyMap<Genre, GenreChoice>(), viewModel.uiState.value.filters.genres)

    press(listOf(Key.DirectionCenter))
    composeTestRule.onNodeWithText("Clear").assertIsFocused()
    press(listOf(Key.DirectionRight, Key.DirectionCenter))
    composeTestRule.onNodeWithText("Any genre").assertIsFocused()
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
  fun `shows how many titles match, never an older count, and follows a change of Type`() {
    showScreen()
    answerCount(ApiResult.Success(1_234))
    composeTestRule.onNodeWithText("1,234 titles match these filters").assertIsDisplayed()

    press(listOf(Key.DirectionLeft, Key.DirectionLeft, Key.DirectionCenter))

    composeTestRule.onNodeWithText("titles match", substring = true).assertDoesNotExist()
    answerCount(ApiResult.Success(1))
    composeTestRule.onNodeWithText("1 title matches these filters").assertIsDisplayed()
  }

  @Test
  fun `with no matches, disables Roll, says to loosen a filter, and sends focus back to Rating`() {
    showScreen()
    answerCount(ApiResult.Success(10))
    press(listOf(Key.DirectionLeft, Key.DirectionDown, Key.DirectionCenter))
    press(listOf(Key.DirectionUp, Key.DirectionCenter, Key.DirectionRight))
    composeTestRule.onNodeWithText("Roll").assertIsFocused()

    answerCount(ApiResult.Success(0))

    composeTestRule.onNodeWithText("Roll").assertIsNotEnabled()
    composeTestRule.onNodeWithText(NO_MATCH).assertIsDisplayed()
    composeTestRule.onNodeWithText("5.1 or more").assertIsFocused()
  }

  @Test
  fun `when the first count finds no matches, moves focus from the disabled Roll to the first filter`() {
    showScreen()
    composeTestRule.onNodeWithText("Roll").assertIsFocused()

    answerCount(ApiResult.Success(0))

    composeTestRule.onNodeWithText("Roll").assertIsNotEnabled()
    composeTestRule.onNodeWithText("Movies").assertIsFocused()
  }

  @Test
  fun `opened with no matches, focuses the first preset, keeps Roll disabled and says why on one line`() {
    val drama = Filters.Default.withGenre(Genre.Drama, GenreChoice.Included)
    val horror = Filters.Default.withGenre(Genre.Horror, GenreChoice.Included)
    showScreenWith(
        FiltersUiState(
            presets = listOf(FilterPreset(1, drama), FilterPreset(2, horror)),
            matchCount = 0,
        ),
    )

    composeTestRule.onNode(isFocused()).assertTextEquals("Drama")
    composeTestRule.onNodeWithText("Roll").assertIsNotEnabled()
    assertEquals(
        1,
        composeTestRule.onNodeWithText(NO_MATCH).assertIsDisplayed().textLayout().lineCount,
    )
  }

  @Test
  fun `opened with no matches and no presets, focuses Save as preset`() {
    showScreenWith(
        FiltersUiState(
            filters = Filters.Default.copy(kinds = TitleKinds.Shows),
            matchCount = 0,
        ),
    )

    composeTestRule.onNodeWithText("Save as preset").assertIsFocused()
    composeTestRule.onNodeWithText("Roll").assertIsNotEnabled()
  }

  @Test
  fun `with a newer release, starts its install in 2 presses from launch, inside the safe area`() {
    var installs = 0
    showScreenWith(FiltersUiState(update = AvailableUpdate(fakeRelease("0.2.0")))) { installs++ }

    press(listOf(Key.DirectionDown))
    val button = composeTestRule.onNodeWithText("Update to 0.2.0").assertIsFocused()
    press(listOf(Key.DirectionCenter))

    assertEquals(1, installs)
    assertFalse(button.isOutsideSafeArea())
  }

  @Test
  fun `while updating, the button says so and is disabled, with focus on Roll`() {
    var state by mutableStateOf(FiltersUiState(update = AvailableUpdate(fakeRelease("0.2.0"))))
    composeTestRule.setContent {
      AppTheme {
        FiltersScreen(
            state,
            onFiltersChange = {},
            onRoll = {},
            actions =
                PanelActions(onSave = {}, onLoad = {}, onDelete = {}) {
                  state = state.withInstall(InstallState.InProgress)
                },
        )
      }
    }

    press(listOf(Key.DirectionDown, Key.DirectionCenter))

    composeTestRule.onNodeWithText("Updating…").assertIsDisplayed().assertIsNotEnabled()
    composeTestRule.onNodeWithText("Roll").assertIsFocused()

    state = state.withInstall(InstallState.NotStarted)

    composeTestRule.onNodeWithText("Update to 0.2.0").assertIsEnabled().assertIsFocused()
    composeTestRule.onNodeWithText("Update failed", substring = true).assertDoesNotExist()
  }

  @Test
  fun `after a failed update, says so below an enabled button`() {
    showScreenWith(
        FiltersUiState(update = AvailableUpdate(fakeRelease("0.2.0"), InstallState.Failed)),
    )

    composeTestRule.onNodeWithText("Update to 0.2.0").assertIsEnabled()
    val message = composeTestRule.onNodeWithText("Update failed. Try again.").assertIsDisplayed()
    assertFalse(message.isOutsideSafeArea())
  }

  @Test
  fun `without a newer release, shows no update button`() {
    showScreenWith(FiltersUiState(update = null))

    composeTestRule.onNodeWithText("Update", substring = true).assertDoesNotExist()
  }

  private fun showScreenWith(state: FiltersUiState, onInstallUpdate: () -> Unit = {}) {
    composeTestRule.setContent {
      AppTheme {
        FiltersScreen(
            state,
            onFiltersChange = {},
            onRoll = {},
            actions = PanelActions(onSave = {}, onLoad = {}, onDelete = {}, onInstallUpdate),
        )
      }
    }
  }

  @Test
  fun `with no matches, moves from Rating to Save as preset in 1 press past the disabled Roll`() {
    viewModel.update(Filters.Default.copy(kinds = TitleKinds.Shows))
    showScreen()
    answerCount(ApiResult.Success(0))
    press(listOf(Key.DirectionDown))
    composeTestRule.onNodeWithText("5.0 or more").assertIsFocused()

    press(listOf(Key.DirectionRight))

    composeTestRule.onNodeWithText("Save as preset").assertIsFocused()
  }

  @Test
  fun `with no matches, resets the filters and rolls in 5 presses from the first filter`() {
    viewModel.update(Filters.Default.copy(kinds = TitleKinds.Shows))
    showScreen()
    answerCount(ApiResult.Success(0))
    composeTestRule.onNodeWithText("Movies").assertIsFocused()

    press(listOf(Key.DirectionRight, Key.DirectionRight, Key.DirectionRight, Key.DirectionCenter))
    composeTestRule.onNodeWithText("Roll").assertIsFocused()
    composeTestRule.onNodeWithText(NO_MATCH).assertDoesNotExist()
    press(listOf(Key.DirectionCenter))

    assertEquals(listOf(Filters.Default), rolled)
  }

  @Test
  fun `shows no count and keeps Roll enabled when the count cannot be fetched`() {
    showScreen()

    answerCount(ApiResult.Failure(ApiError.Unreachable))

    composeTestRule.onNodeWithText("titles match", substring = true).assertDoesNotExist()
    composeTestRule.onNodeWithText(NO_MATCH).assertDoesNotExist()
    composeTestRule.onNodeWithText("Roll").assertIsEnabled().assertIsFocused()
  }

  @Test
  fun `lays out Roll, Save as preset and Reset filters in the right half, inside the safe area`() {
    showScreen()

    val misplaced =
        listOf("Roll", "Save as preset", "Reset filters").filter {
          val node = composeTestRule.onNodeWithText(it)
          node.isOutsideSafeArea() || node.getUnclippedBoundsInRoot().left < 480.dp
        }
    assertEquals(emptyList<String>(), misplaced)
  }

  @Test
  fun `keeps a Genres value with many genres included and excluded inside its box at text scale 1_0`() {
    assertGenreValueFits(fontScale = 1.0f)
  }

  @Test
  fun `keeps a Genres value with many genres included and excluded inside its box at text scale 1_2`() {
    assertGenreValueFits(fontScale = 1.2f)
  }

  private val wideGenres =
      genreChoices(
          included = listOf(Genre.Adventure, Genre.Animation, Genre.Biography, Genre.Documentary),
          excluded = listOf(Genre.FilmNoir, Genre.GameShow, Genre.History, Genre.RealityTv),
      )

  private val longNames = listOf(Genre.Documentary, Genre.FilmNoir, Genre.GameShow, Genre.History)

  private val shortNames =
      listOf(Genre.Adventure, Genre.Animation, Genre.Biography, Genre.RealityTv)

  private val manyGenres =
      listOf(
          wideGenres,
          genreChoices(longNames, shortNames),
          genreChoices(shortNames, longNames),
          genreChoices(Genre.entries.take(13), Genre.entries.drop(13)),
          genreChoices(Genre.entries.drop(1), listOf(Genre.Action)),
      )

  private fun genreChoices(included: List<Genre>, excluded: List<Genre>) =
      included.associateWith { GenreChoice.Included } +
          excluded.associateWith { GenreChoice.Excluded }

  private fun assertGenreValueFits(fontScale: Float) {
    var screen by mutableIntStateOf(0)
    composeTestRule.setContent {
      DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
        // In this test setup a reused node inside a subcomposition that only moved keeps stale
        // semantics bounds though it draws in the right place, so each genre set gets new nodes.
        key(screen) { AppTheme { FiltersRoute(onRoll = {}, viewModel = viewModel) } }
      }
    }
    val panelLeft = composeTestRule.onNodeWithText("Roll").getUnclippedBoundsInRoot().left

    manyGenres.forEach { genres ->
      viewModel.update(Filters.Default.copy(genres = genres))
      screen++
      val summary = composeTestRule.onNode(genreSummary)
      val box = summary.getUnclippedBoundsInRoot()
      val partNodes =
          composeTestRule.onAllNodes(
              hasAnyAncestor(genreSummary) and SemanticsMatcher.keyIsDefined(TextKey),
              useUnmergedTree = true,
          )
      val parts = partNodes.fetchSemanticsNodes()
      val cut =
          parts.indices
              .map { partNodes[it] }
              .filter {
                val bounds = it.getUnclippedBoundsInRoot()
                it.textLayout().hasVisualOverflow ||
                    bounds.left < box.left ||
                    bounds.right > box.right ||
                    bounds.top < box.top ||
                    bounds.bottom > box.bottom
              }
              .map { it.fetchSemanticsNode().text() }
      val counted =
          parts
              .groupBy { it.boundsInRoot.center.y.roundToInt() }
              .toSortedMap()
              .values
              .map { line -> line.sumOf { it.text().removePrefix("+").toIntOrNull() ?: 1 } }

      assertEquals(emptyList<String>(), cut)
      assertEquals(GenreChoice.entries.drop(1).map { c -> genres.count { it.value == c } }, counted)
      assertTrue(box.right < panelLeft)
      assertFalse(summary.isOutsideSafeArea())
    }
  }

  @Test
  fun `includes and excludes a genre at text scale 1_2 in 11 presses, and Back leaves Genres whole on screen`() {
    composeTestRule.setContent {
      DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(1.2f)) {
        AppTheme { FiltersRoute(onRoll = {}, viewModel = viewModel) }
      }
    }

    press(listOf(Key.DirectionLeft) + List(4) { Key.DirectionDown } + Key.DirectionCenter)
    press(listOf(Key.DirectionCenter, Key.DirectionRight, Key.DirectionCenter, Key.DirectionCenter))
    press(listOf(Key.Back))

    assertEquals(
        mapOf(Genre.Action to GenreChoice.Included, Genre.Adventure to GenreChoice.Excluded),
        viewModel.uiState.value.filters.genres,
    )
    val summary = composeTestRule.onNode(genreSummary).assertIsFocused()
    assertFalse(summary.isOutsideSafeArea())
  }

  @Test
  fun `fills a value in effect and draws Any as an outline`() {
    viewModel.update(Filters.Default.copy(years = Bounds(min = null, max = null)))
    showScreen()
    val pixels = composeTestRule.screenPixels()

    assertEquals(
        listOf(AppColorScheme.secondaryContainer, AppColorScheme.background).map { it.toArgb() },
        listOf("5.0 or more", "Any").map { fillOf(it, pixels) },
    )
  }

  private val genreSummary = hasContentDescription("Genres:", substring = true)

  private fun SemanticsNode.text() = config[TextKey].single().text

  @Test
  fun `shows placeholder posters to the right edge without an API wall, and no text over them outside the panel`() {
    viewModel.update(Filters.Default.copy(genres = wideGenres))
    showScreen()
    val pixels = composeTestRule.screenPixels()
    val safeAreaWidth = pixels.width * 48 / 960

    val rightMargin = pixels.colorsIn(pixels.width - safeAreaWidth until pixels.width, rows(pixels))
    val leftMargin = pixels.colorsIn(0 until safeAreaWidth, rows(pixels))
    val panel =
        listOf("Roll", "Save as preset", "Reset filters")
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
            .onAllNodes(SemanticsMatcher.keyIsDefined(TextKey))
            .fetchSemanticsNodes()
            .filter { it.boundsInRoot.overlaps(wall) && !panel.contains(it.boundsInRoot) }
            .map { it.config[TextKey] }

    assertTrue("only ${rightMargin.size} colours", rightMargin.size > 2)
    assertEquals(1, leftMargin.size)
    assertEquals(emptyList<Any>(), textOverWall)
    composeTestRule.onNodeWithText("Roll").assertIsFocused()
  }

  private fun Rect.contains(other: Rect) =
      other.left >= left && other.top >= top && other.right <= right && other.bottom <= bottom

  private fun rows(pixels: Bitmap) = 0 until pixels.height step 4
}

private const val NO_MATCH = "Nothing matches. Loosen a filter to roll."

private fun FiltersUiState.withInstall(install: InstallState) =
    copy(update = update?.copy(install = install))
