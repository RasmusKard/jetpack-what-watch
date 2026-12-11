package com.rasmuskard.whatwatch.ui.filters

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties.Text as TextKey
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.TextLayoutResult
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
import com.rasmuskard.whatwatch.data.ReleaseNotes
import com.rasmuskard.whatwatch.data.TitleKinds
import com.rasmuskard.whatwatch.data.fakeRelease
import com.rasmuskard.whatwatch.navigation.Route
import com.rasmuskard.whatwatch.ui.assertFocusRingWhole
import com.rasmuskard.whatwatch.ui.focusDialogWindow
import com.rasmuskard.whatwatch.ui.screenPixels
import com.rasmuskard.whatwatch.ui.specimen.isOutsideSafeArea
import com.rasmuskard.whatwatch.ui.specimen.textLayout
import com.rasmuskard.whatwatch.ui.theme.AppColorScheme
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import com.rasmuskard.whatwatch.update.AvailableUpdate
import com.rasmuskard.whatwatch.update.InstallState
import com.rasmuskard.whatwatch.update.testAppUpdater
import java.time.Year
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
  fun `turns TV shows on in 6 presses, movies off in 2 more, and 2 more on TV shows, the only kind left, keep it on`() {
    showScreen()

    press(List(5) { Key.DirectionLeft } + Key.DirectionCenter)
    composeTestRule.onNodeWithText("Movies").assertIsSelected()
    composeTestRule.onNodeWithText("TV shows").assertIsSelected()
    press(listOf(Key.DirectionLeft, Key.DirectionCenter))
    press(listOf(Key.DirectionRight, Key.DirectionCenter))

    composeTestRule.onNodeWithText("Movies").assertIsNotSelected()
    composeTestRule.onNodeWithText("TV shows").assertIsSelected().assertIsFocused()
    assertEquals(TitleKinds.Shows, viewModel.uiState.value.filters.kinds)
  }

  @Test
  fun `lowers the newest year and raises it back to no maximum in 7 presses`() {
    showScreen()
    val currentYear = Year.now().value

    press(List(3) { Key.DirectionLeft } + Key.DirectionCenter)
    press(listOf(Key.DirectionRight, Key.DirectionDown))

    assertEquals(Bounds(min = 1965, max = currentYear - 1), viewModel.uiState.value.filters.years)

    press(listOf(Key.DirectionUp))

    composeTestRule.onNodeWithText("No maximum").assertIsDisplayed()
    assertEquals(Bounds(min = 1965, max = null), viewModel.uiState.value.filters.years)
  }

  @Test
  fun `changes Votes and Type, then resets both in 12 presses`() {
    showScreen()

    press(listOf(Key.DirectionLeft, Key.DirectionLeft, Key.DirectionCenter, Key.DirectionUp))
    composeTestRule.onNodeWithContentDescription("Minimum 15,000").assertIsFocused()
    press(listOf(Key.Back))
    composeTestRule.onNodeWithContentDescription("Votes, 15,000 votes or more").assertIsFocused()
    press(List(3) { Key.DirectionLeft } + Key.DirectionCenter)
    composeTestRule.onNodeWithText("TV shows").assertIsSelected()
    press(listOf(Key.DirectionDown, Key.DirectionRight))
    composeTestRule.onNodeWithText("Reset filters").assertIsFocused()
    press(listOf(Key.DirectionCenter))

    composeTestRule.onNodeWithText("Roll").assertIsFocused()
    composeTestRule.onNodeWithText("Reset filters").assertIsNotEnabled()
    composeTestRule.onNodeWithText("TV shows").assertIsNotSelected()
    composeTestRule.onNodeWithContentDescription("Votes, 10,000 votes or more").assertIsDisplayed()
    assertEquals(Filters.Default, viewModel.uiState.value.filters)
  }

  @Test
  fun `rolls a changed genre in 6 presses`() {
    showScreen()

    press(listOf(Key.DirectionLeft, Key.DirectionCenter, Key.DirectionCenter, Key.Back))
    press(listOf(Key.DirectionRight))
    composeTestRule.onNodeWithText("Roll").assertIsFocused()
    press(listOf(Key.DirectionCenter))

    assertEquals(listOf(Filters.Default.withGenre(Genre.Action, GenreChoice.Included)), rolled)
  }

  @Test
  fun `rolls the restored filters from launch in 1 press`() {
    val restored = Filters.Default.copy(kinds = TitleKinds.Shows, minVotes = 50_000)
    lastFilters.save(restored)
    val restarted = FiltersViewModel(store, FakeTitleRepository(), lastFilters, testAppUpdater())
    composeTestRule.setContent {
      AppTheme { FiltersRoute({ rolled += it }, onOpenSettings = {}, viewModel = restarted) }
    }

    press(listOf(Key.DirectionCenter))

    assertEquals(listOf(restored), rolled)
  }

  @Test
  fun `after changing Rating, rolls in at most 5 presses`() {
    showScreen()
    press(List(4) { Key.DirectionLeft } + Key.DirectionCenter)
    press(listOf(Key.DirectionUp, Key.DirectionCenter))
    composeTestRule.onNodeWithContentDescription("Rating, 7.1 or more").assertIsFocused()

    press(List(4) { Key.DirectionRight } + Key.DirectionCenter)

    assertEquals(listOf(Filters.Default.copy(ratingTenths = Bounds(min = 71, max = null))), rolled)
  }

  @Test
  fun `disables Reset filters at the defaults, and enables it once a filter changes`() {
    showScreen()

    composeTestRule.onNodeWithText("Reset filters").assertIsNotEnabled()

    press(listOf(Key.DirectionLeft, Key.DirectionCenter, Key.DirectionCenter, Key.Back))

    composeTestRule.onNodeWithText("Reset filters").assertIsEnabled()
  }

  @Test
  fun `keeps Reset filters disabled after a genre goes from off through included and excluded back to off`() {
    showScreen()

    press(listOf(Key.DirectionLeft, Key.DirectionCenter))
    press(List(3) { Key.DirectionCenter } + Key.Back)

    composeTestRule.onNode(genreSummary).assertIsFocused()
    composeTestRule.onNodeWithText("Any genre").assertIsDisplayed()
    composeTestRule.onNodeWithText("Reset filters").assertIsNotEnabled()
    assertEquals(Filters.Default, viewModel.uiState.value.filters)
  }

  @Test
  fun `moves left from Roll to Genres, whichever filter had focus before`() {
    showScreen()
    composeTestRule.onNodeWithText("Movies").requestFocus()
    composeTestRule.onNodeWithText("Roll").requestFocus()

    press(listOf(Key.DirectionLeft))

    composeTestRule.onNodeWithContentDescription("Genres: Any genre").assertIsFocused()
  }

  @Test
  fun `moves from Genres to Roll in 1 press, and back to Genres in 1 more`() {
    viewModel.update(Filters.Default.copy(kinds = TitleKinds.Shows))
    showScreen()
    press(listOf(Key.DirectionLeft))

    press(listOf(Key.DirectionRight))
    composeTestRule.onNodeWithText("Roll").assertIsFocused()

    press(listOf(Key.DirectionLeft))
    composeTestRule.onNode(genreSummary).assertIsFocused()
  }

  @Test
  fun `raises the votes minimum from 10,000 to 30,000 in 6 presses from Votes`() {
    showScreen()
    composeTestRule.onNodeWithContentDescription("Votes, 10,000 votes or more").requestFocus()

    press(listOf(Key.DirectionCenter) + List(4) { Key.DirectionUp } + Key.DirectionCenter)

    composeTestRule.onAllNodes(isDialog()).assertCountEquals(0)
    composeTestRule.onNodeWithContentDescription("Votes, 30,000 votes or more").assertIsFocused()
    composeTestRule.onNodeWithText("30K").assertIsDisplayed()
    assertEquals(30_000, viewModel.uiState.value.filters.minVotes)
  }

  @Test
  fun `reads votes in full up to 5 characters and compact past them, and years as or later`() {
    viewModel.update(Filters.Default.copy(minVotes = 100_000))
    showScreen()

    composeTestRule.onNodeWithText("100K").assertIsDisplayed()
    composeTestRule.onNodeWithText("or later").assertIsDisplayed()
    composeTestRule.onNodeWithContentDescription("Year, 1965 or later").assertIsDisplayed()
  }

  @Test
  fun `reaches Settings with 1 press of Up from Roll, and from Movies`() {
    showScreen()

    press(listOf(Key.DirectionUp))
    composeTestRule.onNodeWithContentDescription("Settings").assertIsFocused()

    press(listOf(Key.DirectionDown) + List(6) { Key.DirectionLeft })
    composeTestRule.onNodeWithText("Movies").assertIsFocused()
    press(listOf(Key.DirectionUp))
    composeTestRule.onNodeWithContentDescription("Settings").assertIsFocused()
  }

  @Test
  fun `clears every chosen genre in at most 4 presses, and Clear keeps focus`() {
    viewModel.update(
        Filters.Default.copy(
            genres =
                mapOf(Genre.Drama to GenreChoice.Included, Genre.Horror to GenreChoice.Excluded),
        ),
    )
    showScreen()

    press(listOf(Key.DirectionLeft, Key.DirectionCenter, Key.DirectionUp, Key.DirectionCenter))

    composeTestRule.onNodeWithText("Clear").assertIsFocused()
    assertEquals(emptyMap<Genre, GenreChoice>(), viewModel.uiState.value.filters.genres)

    press(listOf(Key.DirectionCenter))
    composeTestRule.onNodeWithText("Clear").assertIsFocused()
    press(listOf(Key.DirectionRight, Key.DirectionCenter))
    composeTestRule.onNode(genreSummary).assertIsFocused()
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
                        onOpenSettings = {},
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

    press(List(5) { Key.DirectionLeft } + Key.DirectionCenter)

    composeTestRule.onNodeWithText("titles match", substring = true).assertDoesNotExist()
    answerCount(ApiResult.Success(1))
    composeTestRule.onNodeWithText("1 title matches these filters").assertIsDisplayed()
  }

  @Test
  fun `heads the genre dialog with the match count, which follows each genre change`() {
    showScreen()
    answerCount(ApiResult.Success(1_234))
    press(listOf(Key.DirectionLeft, Key.DirectionCenter))
    val inDialog = hasAnyAncestor(isDialog())
    composeTestRule
        .onNode(hasText("1,234 titles match these filters") and inDialog)
        .assertIsDisplayed()

    press(listOf(Key.DirectionCenter))
    answerCount(ApiResult.Success(87))

    composeTestRule
        .onNode(hasText("87 titles match these filters") and inDialog)
        .assertIsDisplayed()
    composeTestRule
        .onNode(hasText("Press center to include a genre, again to exclude it.") and inDialog)
        .assertIsDisplayed()
  }

  @Test
  fun `with no matches, disables Roll, says to loosen a filter, and sends focus to the first filter`() {
    showScreen()
    answerCount(ApiResult.Success(10))
    press(List(4) { Key.DirectionLeft } + Key.DirectionCenter)
    press(listOf(Key.DirectionUp, Key.DirectionCenter) + List(4) { Key.DirectionRight })
    composeTestRule.onNodeWithText("Roll").assertIsFocused()

    answerCount(ApiResult.Success(0))

    composeTestRule.onNodeWithText("Roll").assertIsNotEnabled()
    composeTestRule.onNodeWithText(NO_MATCH).assertIsDisplayed()
    composeTestRule.onNodeWithText("Movies").assertIsFocused()
  }

  @Test
  fun `with a newer release and no matches, moves focus from the disabled Roll to the first filter`() {
    var state by showScreenWith(FiltersUiState(update = AvailableUpdate(fakeRelease("0.2.0"))))
    composeTestRule.onNodeWithText("Roll").assertIsFocused()

    state = state.copy(matchCount = 0)

    composeTestRule.onNodeWithText("Movies").assertIsFocused()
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
  fun `from Roll, starts an update install in at most 3 presses, from a button inside the safe area`() {
    var installs = 0
    showScreenWith(FiltersUiState(update = AvailableUpdate(fakeRelease("0.2.0")))) { installs++ }
    composeTestRule.onNodeWithText("Roll").assertIsFocused()

    press(listOf(Key.DirectionUp))
    val button = composeTestRule.onNodeWithText("Update to 0.2.0").assertIsFocused()
    assertFalse(button.isOutsideSafeArea())
    press(listOf(Key.DirectionCenter, Key.DirectionCenter))

    assertEquals(1, installs)
  }

  @Test
  fun `the update button opens What's new with the notes of every newer release`() {
    val notes = ReleaseNotes(new = listOf("Add D", "Add C"), fixed = listOf("Fix C"))
    showScreenWith(FiltersUiState(update = AvailableUpdate(fakeRelease("0.4.0", "0.2.0", notes))))

    press(listOf(Key.DirectionUp, Key.DirectionCenter))

    listOf("What's new in 0.4.0", "You have 0.2.0", "New", "Add D", "Add C", "Fixed", "Fix C")
        .forEach { composeTestRule.onNodeWithText(it).assertIsDisplayed() }
    assertTrue(
        composeTestRule.onNodeWithText("Add D").getUnclippedBoundsInRoot().top <
            composeTestRule.onNodeWithText("Add C").getUnclippedBoundsInRoot().top,
    )
    composeTestRule.onNodeWithText("Install update").assertIsFocused()
  }

  @Test
  fun `Not now closes What's new and leaves focus on the update button`() {
    showScreenWith(FiltersUiState(update = AvailableUpdate(fakeRelease("0.2.0"))))

    press(listOf(Key.DirectionUp, Key.DirectionCenter, Key.DirectionRight, Key.DirectionCenter))

    composeTestRule.onAllNodes(isDialog()).assertCountEquals(0)
    composeTestRule.onNodeWithText("Update to 0.2.0").assertIsFocused()
  }

  @Test
  fun `while downloading, What's new focuses Close, and the header button says Updating…`() {
    showScreenWith(FiltersUiState(update = AvailableUpdate(fakeRelease("0.2.0")))) {
      it.value = it.value.withInstall(InstallState.InProgress)
    }

    press(listOf(Key.DirectionUp, Key.DirectionCenter, Key.DirectionCenter))

    composeTestRule.onNodeWithText("Installing…").assertIsDisplayed().assertIsNotEnabled()
    composeTestRule
        .onNodeWithText("When the download finishes, Android asks you to confirm the install.")
        .assertIsDisplayed()
    composeTestRule.onNodeWithText("Close").assertIsFocused()
    composeTestRule.onNodeWithText("Updating…").assertIsNotEnabled()
  }

  @Test
  fun `Close while downloading leaves What's new with focus on Roll`() {
    showScreenWith(FiltersUiState(update = AvailableUpdate(fakeRelease("0.2.0")))) {
      it.value = it.value.withInstall(InstallState.InProgress)
    }

    press(listOf(Key.DirectionUp, Key.DirectionCenter, Key.DirectionCenter, Key.DirectionCenter))

    composeTestRule.onAllNodes(isDialog()).assertCountEquals(0)
    composeTestRule.onNodeWithText("Roll").assertIsFocused()
  }

  @Test
  fun `after a failed download, What's new says so and Try again installs again`() {
    var installs = 0
    var state by
        showScreenWith(FiltersUiState(update = AvailableUpdate(fakeRelease("0.2.0")))) {
          installs++
          it.value = it.value.withInstall(InstallState.InProgress)
        }
    press(listOf(Key.DirectionUp, Key.DirectionCenter, Key.DirectionCenter))

    state = state.withInstall(InstallState.Failed)

    composeTestRule
        .onNodeWithText("The update didn't download. Check the connection and try again.")
        .assertIsDisplayed()
    composeTestRule.onNodeWithText("Try again").assertIsFocused()
    press(listOf(Key.DirectionCenter))
    assertEquals(2, installs)
    composeTestRule.onNodeWithText("Close").assertIsFocused()
  }

  @Test
  fun `shows the whole ring on the button each install state focuses`() {
    var state by
        showScreenWith(FiltersUiState(update = AvailableUpdate(fakeRelease("0.2.0")))) {
          it.value = it.value.withInstall(InstallState.InProgress)
        }
    press(listOf(Key.DirectionUp, Key.DirectionCenter))
    composeTestRule.focusDialogWindow()
    composeTestRule.assertFocusRingWhole(composeTestRule.onNodeWithText("Install update"))

    press(listOf(Key.DirectionCenter))
    composeTestRule.assertFocusRingWhole(composeTestRule.onNodeWithText("Close"))

    state = state.withInstall(InstallState.Failed)
    composeTestRule.assertFocusRingWhole(composeTestRule.onNodeWithText("Try again"))
  }

  @Test
  fun `long notes scroll inside What's new while its buttons stay put`() {
    val notes = ReleaseNotes(new = List(20) { "Feature $it" }, fixed = listOf("Last fix"))
    showScreenWith(FiltersUiState(update = AvailableUpdate(fakeRelease("0.4.0", notes = notes))))
    press(listOf(Key.DirectionUp, Key.DirectionCenter))
    val install = composeTestRule.onNodeWithText("Install update")
    val buttonsAt = install.assertIsDisplayed().getUnclippedBoundsInRoot()
    assertFalse(install.isOutsideSafeArea())
    composeTestRule.onNodeWithText("Last fix").assertIsNotDisplayed()

    press(listOf(Key.DirectionUp) + List(8) { Key.DirectionDown })

    composeTestRule.onNodeWithText("Last fix").assertIsDisplayed()
    composeTestRule.onNodeWithText("Feature 0").assertIsNotDisplayed()
    assertEquals(buttonsAt, install.assertIsDisplayed().getUnclippedBoundsInRoot())
    press(listOf(Key.DirectionDown))
    install.assertIsFocused()
  }

  @Test
  fun `long notes show their whole ring while focused inside What's new`() {
    val notes = ReleaseNotes(new = List(20) { "Feature $it" })
    showScreenWith(FiltersUiState(update = AvailableUpdate(fakeRelease("0.4.0", notes = notes))))
    press(listOf(Key.DirectionUp, Key.DirectionCenter, Key.DirectionUp))
    composeTestRule.focusDialogWindow()

    composeTestRule.assertFocusRingWhole(
        composeTestRule.onNode(isFocused() and hasAnyAncestor(isDialog())),
    )
  }

  @Test
  fun `Left from the update button, the header's first, stays on it`() {
    showScreenWith(FiltersUiState(update = AvailableUpdate(fakeRelease("0.2.0"))))

    press(listOf(Key.DirectionUp, Key.DirectionLeft))

    composeTestRule.onNodeWithText("Update to 0.2.0").assertIsFocused()
  }

  @Test
  fun `without a newer release, Left from Settings, the header's only button, stays on it`() {
    showScreenWith(FiltersUiState(update = null))

    press(listOf(Key.DirectionUp, Key.DirectionLeft))

    composeTestRule.onNodeWithContentDescription("Settings").assertIsFocused()
  }

  @Test
  fun `without a newer release, shows no update button`() {
    showScreenWith(FiltersUiState(update = null))

    composeTestRule.onNodeWithText("Update", substring = true).assertDoesNotExist()
  }

  private fun showScreenWith(
      initial: FiltersUiState,
      onInstallUpdate: (MutableState<FiltersUiState>) -> Unit = {},
  ): MutableState<FiltersUiState> {
    val state = mutableStateOf(initial)
    composeTestRule.setContent {
      AppTheme {
        FiltersScreen(
            state.value,
            onFiltersChange = {},
            onRoll = {},
            actions = PanelActions({}, {}, {}, { onInstallUpdate(state) }, onOpenSettings = {}),
        )
      }
    }
    return state
  }

  @Test
  fun `with no matches, moves from Movies to Save as preset in 1 press`() {
    showScreenWithNoMatches()

    press(listOf(Key.DirectionDown))

    composeTestRule.onNodeWithText("Save as preset").assertIsFocused()
  }

  @Test
  fun `with no matches, resets the filters and rolls in 4 presses from the first filter`() {
    showScreenWithNoMatches()

    press(listOf(Key.DirectionDown, Key.DirectionRight, Key.DirectionCenter))
    composeTestRule.onNodeWithText("Roll").assertIsFocused()
    composeTestRule.onNodeWithText(NO_MATCH).assertDoesNotExist()
    press(listOf(Key.DirectionCenter))

    assertEquals(listOf(Filters.Default), rolled)
  }

  private fun showScreenWithNoMatches() {
    viewModel.update(Filters.Default.copy(kinds = TitleKinds.Shows))
    showScreen()
    answerCount(ApiResult.Success(0))
    composeTestRule.onNodeWithText("Movies").assertIsFocused()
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
  fun `lays out the header, the windows in the board's order and the presets row inside the safe area`() {
    savePresets(Filters.Default.withGenre(Genre.Drama, GenreChoice.Included))
    showScreen()
    answerCount(ApiResult.Success(1_234))

    val header =
        listOf(
            boundsOf("what.watch"),
            composeTestRule.onNodeWithContentDescription("Settings").getUnclippedBoundsInRoot(),
        )
    val windows =
        listOf(
            composeTestRule.onNodeWithText("Movies"),
            composeTestRule.onNodeWithText("TV shows"),
            composeTestRule.onNodeWithContentDescription("Rating", substring = true),
            composeTestRule.onNodeWithContentDescription("Year", substring = true),
            composeTestRule.onNodeWithContentDescription("Votes", substring = true),
            composeTestRule.onNode(genreSummary),
            composeTestRule.onNodeWithText("Roll"),
        )
    val windowBounds = windows.map { it.getUnclippedBoundsInRoot() }
    val below = listOf("titles match", "Saved presets", "Reset filters").map(::boundsOf)

    assertEquals(windowBounds.sortedBy { it.left }, windowBounds)
    assertTrue(windowBounds.zipWithNext().all { (a, b) -> a.right <= b.left })
    assertTrue(header.all { it.bottom <= windowBounds.minOf { it.top } })
    assertTrue(below.zipWithNext().all { (a, b) -> a.bottom <= b.top })
    assertTrue(windowBounds.maxOf { it.bottom } <= below.first().top)
    assertEquals(
        emptyList<Int>(),
        windows.indices.filter { windows[it].isOutsideSafeArea() },
    )
  }

  private fun boundsOf(text: String) =
      composeTestRule.onNodeWithText(text, substring = true).getUnclippedBoundsInRoot()

  private fun savePresets(vararg presets: Filters) {
    presets.forEach {
      viewModel.update(it)
      viewModel.savePreset()
    }
    viewModel.update(Filters.Default)
  }

  @Test
  fun `keeps a Genres value with many genres included and excluded inside its reel at text scale 1_0`() {
    assertGenreValueFits(fontScale = 1.0f)
  }

  @Test
  fun `keeps a Genres value with many genres included and excluded inside its reel at text scale 1_2`() {
    assertGenreValueFits(fontScale = 1.2f)
  }

  @Test
  fun `cuts no text short at text scale 1_2`() {
    composeTestRule.setContent {
      DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(1.2f)) {
        AppTheme { FiltersRoute(onRoll = {}, onOpenSettings = {}, viewModel = viewModel) }
      }
    }
    answerCount(ApiResult.Success(1_234))

    val texts =
        composeTestRule.onAllNodes(SemanticsMatcher.keyIsDefined(TextKey), useUnmergedTree = true)
    val cut =
        texts.fetchSemanticsNodes().indices.filter { index ->
          val layouts = mutableListOf<TextLayoutResult>()
          texts[index].performSemanticsAction(SemanticsActions.GetTextLayoutResult) {
            it(layouts)
          }
          layouts.single().hasVisualOverflow
        }
    assertEquals(
        emptyList<String>(),
        cut.map { texts[it].fetchSemanticsNode().config[TextKey].joinToString() },
    )
  }

  private val longNames = listOf(Genre.Documentary, Genre.FilmNoir, Genre.GameShow, Genre.History)

  private val shortNames =
      listOf(Genre.Adventure, Genre.Animation, Genre.Biography, Genre.RealityTv)

  private val manyGenres =
      listOf(
          genreChoices(listOf(Genre.Crime, Genre.Drama), listOf(Genre.Horror)),
          genreChoices(longNames.take(3), shortNames.take(2)),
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
        key(screen) { AppTheme { FiltersRoute({}, onOpenSettings = {}, viewModel = viewModel) } }
      }
    }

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
      val outside =
          parts.indices
              .map { partNodes[it] }
              .filter {
                val bounds = it.getUnclippedBoundsInRoot()
                bounds.left < box.left ||
                    bounds.right > box.right ||
                    bounds.top < box.top ||
                    bounds.bottom > box.bottom
              }
              .map { it.fetchSemanticsNode().text() }
      val counts = GenreChoice.entries.drop(1).map { c -> genres.count { it.value == c } }
      val texts = parts.map { it.text() }

      assertEquals(emptyList<String>(), outside)
      if (genres.size > 5) {
        assertTrue(texts.toString(), "${counts[0]} included" in texts)
        assertTrue(texts.toString(), "${counts[1]} excluded" in texts)
      } else {
        assertEquals(genres.size + 1, texts.size)
      }
      assertFalse(summary.isOutsideSafeArea())
    }
  }

  @Test
  fun `includes and excludes a genre at text scale 1_2 in 7 presses, and Back leaves Genres whole on screen`() {
    composeTestRule.setContent {
      DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(1.2f)) {
        AppTheme { FiltersRoute(onRoll = {}, onOpenSettings = {}, viewModel = viewModel) }
      }
    }

    press(listOf(Key.DirectionLeft, Key.DirectionCenter))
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
  fun `fills a reel in effect and draws Any as an outline`() {
    viewModel.update(Filters.Default.copy(years = Bounds(min = null, max = null)))
    showScreen()
    val pixels = composeTestRule.screenPixels()

    assertEquals(
        listOf(AppColorScheme.surface, AppColorScheme.background).map { it.toArgb() },
        listOf("Rating, 7.0 or more", "Year, Any").map {
          fillOf(composeTestRule.onNodeWithContentDescription(it), pixels)
        },
    )
  }

  private val genreSummary = hasContentDescription("Genres:", substring = true)

  private fun SemanticsNode.text() = config[TextKey].single().text
}

private const val NO_MATCH = "Nothing matches. Loosen a filter to roll."

private fun FiltersUiState.withInstall(install: InstallState) =
    copy(update = update?.copy(install = install))
