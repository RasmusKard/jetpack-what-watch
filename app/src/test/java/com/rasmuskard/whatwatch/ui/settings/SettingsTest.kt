package com.rasmuskard.whatwatch.ui.settings

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.FakeImageLoaderRule
import com.rasmuskard.whatwatch.data.ApiError
import com.rasmuskard.whatwatch.data.ApiResult
import com.rasmuskard.whatwatch.data.InMemoryWatchlistStore
import com.rasmuskard.whatwatch.data.Title
import com.rasmuskard.whatwatch.data.TitleId
import com.rasmuskard.whatwatch.data.fakeTitle
import com.rasmuskard.whatwatch.data.testMarks
import com.rasmuskard.whatwatch.navigation.Route
import com.rasmuskard.whatwatch.ui.component.focusReach
import com.rasmuskard.whatwatch.ui.filters.FiltersRoute
import com.rasmuskard.whatwatch.ui.filters.FiltersScreenHarness
import com.rasmuskard.whatwatch.ui.savedtitle.SavedTitleRoute
import com.rasmuskard.whatwatch.ui.savedtitle.SavedTitleViewModel
import com.rasmuskard.whatwatch.ui.screenPixels
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
class SettingsTest : FiltersScreenHarness() {
  @get:Rule val imageLoaderRule = FakeImageLoaderRule()

  private val backStack = mutableStateListOf<Route>(Route.Filters)
  private val watchlistStore = InMemoryWatchlistStore()
  private lateinit var activity: ComponentActivity

  @Before
  fun startAppCompatActivity() {
    // From API 33, AppCompat reaches the system's LocaleManager through a live AppCompat activity.
    Robolectric.buildActivity(AppCompatActivity::class.java).setup()
  }

  @Test
  fun `switches the app to Estonian from the cog in 5 presses`() {
    showApp()

    press(listOf(Key.DirectionUp))
    composeTestRule.onNodeWithContentDescription("Settings").assertIsFocused()
    press(listOf(Key.DirectionCenter, Key.DirectionRight))
    composeTestRule.onNodeWithText("English").assertIsFocused().assertIsSelected()
    composeTestRule.onNodeWithText("Eesti keel").assertIsNotSelected()
    press(listOf(Key.DirectionDown, Key.DirectionCenter))

    assertEquals("et", AppCompatDelegate.getApplicationLocales().toLanguageTags())
  }

  @Test
  fun `offers the languages as radio buttons`() {
    showApp()
    press(OPEN_SETTINGS)

    val radio = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)
    composeTestRule.onNodeWithText("English").assert(radio)
    composeTestRule.onNodeWithText("Eesti keel").assert(radio)
  }

  @Test
  fun `closes with Back and returns focus to the cog`() {
    showApp()
    press(OPEN_SETTINGS)
    composeTestRule.onNode(hasText("Language")).assertIsFocused()

    pressBack()

    composeTestRule.onNodeWithText("Language").assertDoesNotExist()
    composeTestRule.onNodeWithContentDescription("Settings").assertIsFocused()
  }

  @Test
  fun `returns from the cog to Roll in 1 press`() {
    showApp()
    press(listOf(Key.DirectionUp))

    press(listOf(Key.DirectionDown))

    composeTestRule.onNodeWithText("Roll").assertIsFocused()
  }

  @Test
  @Config(qualifiers = "+et")
  fun `shows the filters in Estonian and switches back to English in 4 presses`() {
    showApp()

    composeTestRule.onNodeWithText("Soovita").assertIsDisplayed()
    composeTestRule.onNodeWithText("Reiting").assertIsDisplayed()
    composeTestRule.onNodeWithContentDescription("Reiting, alates 7,0").assertIsDisplayed()
    composeTestRule.onNodeWithText("Kõik žanrid").assertIsDisplayed()

    press(listOf(Key.DirectionUp))
    composeTestRule.onNodeWithContentDescription("Seaded").assertIsFocused()
    press(listOf(Key.DirectionCenter, Key.DirectionRight))
    composeTestRule.onNodeWithText("English").assertIsFocused().assertIsNotSelected()
    composeTestRule.onNodeWithText("Eesti keel").assertIsSelected()
    press(listOf(Key.DirectionCenter))

    assertEquals("en", AppCompatDelegate.getApplicationLocales().toLanguageTags())
  }

  @Test
  fun `opens the second watchlist title from the cog in 6 presses, and Back focuses its row`() {
    showApp(watchlist = listOf(fakeTitle(1), fakeTitle(2)))

    press(OPEN_SETTINGS + listOf(Key.DirectionDown, Key.DirectionRight))
    row("Title 1").assertIsFocused()
    press(listOf(Key.DirectionDown, Key.DirectionCenter))

    composeTestRule.onNodeWithContentDescription("On your watchlist").assertIsFocused()
    composeTestRule.onNodeWithText("Roll again").assertDoesNotExist()
    pressBack()
    row("Title 2").assertIsFocused()
  }

  @Test
  fun `opens a no longer suggested title with that mark on`() {
    showApp(notSuggested = listOf(fakeTitle(1)))

    press(OPEN_SETTINGS + listOf(Key.DirectionDown, Key.DirectionDown, Key.DirectionRight))
    press(listOf(Key.DirectionCenter))

    composeTestRule.onNodeWithContentDescription("Add to watchlist").assertIsFocused()
    composeTestRule.onNodeWithContentDescription("No longer suggested").assertIsDisplayed()
  }

  @Test
  fun `names the tabs while the rail has focus, shows only icons in the list`() {
    showApp(watchlist = threeTitles)
    press(OPEN_SETTINGS + Key.DirectionDown)
    composeTestRule.onNodeWithText("Watchlist").assertIsDisplayed()
    composeTestRule.onNodeWithText("3 titles").assertIsDisplayed()

    press(listOf(Key.DirectionRight, Key.DirectionDown, Key.DirectionDown))

    composeTestRule.onNodeWithText("Watchlist").assertDoesNotExist()
    composeTestRule.onNodeWithContentDescription("Watchlist").assertIsDisplayed()
    composeTestRule.onAllNodes(hasText("Title 3")).assertCountEquals(2)
  }

  @Test
  fun `keeps the focused tab's ring inside the safe area`() {
    showApp(watchlist = threeTitles)
    press(OPEN_SETTINGS)

    val tab = composeTestRule.onNode(isFocused()).getUnclippedBoundsInRoot()
    assertTrue(tab.left - focusReach(tab.right - tab.left) >= 48.dp)
  }

  @Test
  fun `returns from the third row to the tab on show in 1 press of Left`() {
    showApp(watchlist = threeTitles)
    press(
        OPEN_SETTINGS +
            listOf(Key.DirectionDown, Key.DirectionRight) +
            List(2) { Key.DirectionDown },
    )
    row("Title 3").assertIsFocused()

    press(listOf(Key.DirectionLeft))

    composeTestRule.onNode(hasText("Watchlist")).assertIsFocused().assertIsSelected()
    composeTestRule.onNodeWithText("3 titles").assertIsDisplayed()
  }

  @Test
  fun `shows a note on an empty watchlist`() {
    showApp()

    press(OPEN_SETTINGS + Key.DirectionDown)

    composeTestRule
        .onNodeWithText("Titles you add with “Add to watchlist” show here.")
        .assertIsDisplayed()
  }

  @Test
  fun `shows that the lists are loading, and no note that they are empty`() {
    showApp(loaded = false)

    press(OPEN_SETTINGS + Key.DirectionDown)

    composeTestRule.onNodeWithText("Loading titles…").assertIsDisplayed()
    composeTestRule
        .onNodeWithText("Titles you add with “Add to watchlist” show here.")
        .assertDoesNotExist()
  }

  @Test
  fun `says so when the lists cannot be loaded`() {
    titles.respondNotSuggested(ApiResult.Failure(ApiError.Unreachable))
    showApp(loaded = false)

    press(OPEN_SETTINGS + List(2) { Key.DirectionDown })

    composeTestRule.onNodeWithText("The title server cannot be reached.").assertIsDisplayed()
    composeTestRule.onNodeWithText("Check the TV’s internet connection.").assertIsDisplayed()
  }

  @Test
  fun `a title taken off the watchlist on its screen is gone from the list on Back`() {
    showApp(watchlist = listOf(fakeTitle(1), fakeTitle(2)))
    press(OPEN_SETTINGS + listOf(Key.DirectionDown, Key.DirectionRight, Key.DirectionCenter))

    press(listOf(Key.DirectionCenter))
    composeTestRule.onNodeWithContentDescription("Add to watchlist").assertIsFocused()
    shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(10))
    pressBack()

    row("Title 1").assertDoesNotExist()
    row("Title 2").assertIsDisplayed()
    composeTestRule.onNode(hasText("Watchlist")).assertIsFocused()
    assertEquals(listOf(TitleId("tt2")), watchlistStore.watchlist())
    assertEquals(1, titles.titlesByIdRequests.size)
  }

  @Test
  @GraphicsMode(GraphicsMode.Mode.NATIVE)
  fun `draws every frame on Back from the last title taken off the watchlist`() {
    showApp(watchlist = listOf(fakeTitle(1)))
    press(OPEN_SETTINGS + listOf(Key.DirectionDown, Key.DirectionRight, Key.DirectionCenter))
    press(listOf(Key.DirectionCenter))
    shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(10))

    composeTestRule.mainClock.autoAdvance = false
    composeTestRule.runOnUiThread { activity.onBackPressedDispatcher.onBackPressed() }
    repeat(FRAMES_TO_SETTLE) {
      composeTestRule.mainClock.advanceTimeByFrame()
      composeTestRule.screenPixels()
    }

    composeTestRule.onNode(hasText("Watchlist")).assertIsFocused()
  }

  private fun row(name: String) = composeTestRule.onNode(hasText(name) and hasClickAction())

  private fun pressBack() {
    composeTestRule.runOnUiThread { activity.onBackPressedDispatcher.onBackPressed() }
    composeTestRule.waitForIdle()
  }

  /** Shows the app with these lists, which the server answers with at once when [loaded]. */
  private fun showApp(
      watchlist: List<Title> = emptyList(),
      notSuggested: List<Title> = emptyList(),
      loaded: Boolean = true,
  ) {
    watchlistStore.save(watchlist.map { it.id })
    if (loaded) {
      titles.respondNotSuggested(ApiResult.Success(notSuggested.map { it.id }))
      titles.respondTitlesById(ApiResult.Success(watchlist + notSuggested))
    }
    val marks = testMarks(titles, watchlistStore)
    val settings = SettingsViewModel(marks, titles)
    val savedTitle = SavedTitleViewModel(marks)
    composeTestRule.setContent {
      activity = LocalActivity.current as ComponentActivity
      AppTheme {
        NavDisplay(
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator()),
            entryProvider =
                entryProvider {
                  entry<Route.Filters> {
                    FiltersRoute(
                        onRoll = {},
                        onOpenSettings = { backStack.add(Route.Settings) },
                        viewModel = viewModel,
                    )
                  }
                  entry<Route.Settings> {
                    SettingsRoute(onOpenTitle = { backStack.add(it) }, viewModel = settings)
                  }
                  entry<Route.SavedTitle> {
                    SavedTitleRoute(it.title, onWatchTrailer = {}, viewModel = savedTitle)
                  }
                },
        )
      }
    }
  }
}

private const val FRAMES_TO_SETTLE = 60

private val OPEN_SETTINGS = listOf(Key.DirectionUp, Key.DirectionCenter)

private val threeTitles = listOf(fakeTitle(1), fakeTitle(2), fakeTitle(3))
