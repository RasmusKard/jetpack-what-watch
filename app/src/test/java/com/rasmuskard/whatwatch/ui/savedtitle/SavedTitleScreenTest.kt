package com.rasmuskard.whatwatch.ui.savedtitle

import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.FakeImageLoaderRule
import com.rasmuskard.whatwatch.data.ApiError
import com.rasmuskard.whatwatch.data.ApiResult
import com.rasmuskard.whatwatch.data.FakeTitleRepository
import com.rasmuskard.whatwatch.data.InMemoryWatchlistStore
import com.rasmuskard.whatwatch.data.Mark
import com.rasmuskard.whatwatch.data.Title
import com.rasmuskard.whatwatch.data.TitleId
import com.rasmuskard.whatwatch.data.fakeTitle
import com.rasmuskard.whatwatch.data.testMarks
import com.rasmuskard.whatwatch.ui.pressRemote
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import com.rasmuskard.whatwatch.ui.trailer.Trailer
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SavedTitleScreenTest {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  @get:Rule val imageLoaderRule = FakeImageLoaderRule()

  private val trailers = mutableListOf<Trailer>()
  private val titles = FakeTitleRepository()
  private val store = InMemoryWatchlistStore()
  private val marks = testMarks(titles, store)

  @Test
  fun `shows no Roll again, and toggles each mark in 1 press, keeping it`() {
    showScreen(fakeTitle(1, "The General"), watchlisted = true)
    composeTestRule.onNodeWithText("The General").assertIsDisplayed()
    composeTestRule.onNodeWithText("Roll again").assertDoesNotExist()

    press(Key.DirectionCenter)
    composeTestRule.onNodeWithContentDescription("Add to watchlist").assertIsFocused()
    press(Key.DirectionRight)
    press(Key.DirectionCenter)

    composeTestRule.onNodeWithContentDescription("No longer suggested").assertIsFocused()
    assertEquals(emptyList<TitleId>(), store.watchlist())
    assertEquals(listOf(TitleId("tt1") to true), titles.writeRequests)
  }

  @Test
  fun `takes Don't suggest again back when the server refuses it`() {
    showScreen(fakeTitle(1), watchlisted = false)
    press(Key.DirectionRight)
    press(Key.DirectionCenter)
    composeTestRule.onNodeWithContentDescription("No longer suggested").assertIsFocused()

    titles.respondWrite(ApiResult.Failure(ApiError.Unreachable))
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithContentDescription("Don't suggest again").assertIsFocused()
  }

  @Test
  fun `keeps focus where it is on Up and Down`() {
    showScreen(fakeTitle(1), watchlisted = true)

    press(Key.DirectionUp)
    press(Key.DirectionDown)

    composeTestRule.onNodeWithContentDescription("On your watchlist").assertIsFocused()
  }

  @Test
  fun `plays the title's trailer in 1 press`() {
    val title = fakeTitle(1, "The General", trailerUrl = TRAILER_URL)
    showScreen(title, watchlisted = false)
    composeTestRule.onNodeWithContentDescription("Watch trailer").assertIsFocused()

    press(Key.DirectionCenter)

    assertEquals(listOf(Trailer(TRAILER_URL, "The General", title.year)), trailers)
  }

  private fun press(key: Key) = composeTestRule.pressRemote(key)

  private fun showScreen(title: Title, watchlisted: Boolean) {
    if (watchlisted) marks.toggle(Mark.Watchlist, title.id)
    val viewModel = SavedTitleViewModel(marks)
    composeTestRule.setContent {
      AppTheme {
        SavedTitleRoute(title, onWatchTrailer = { trailers += it }, viewModel = viewModel)
      }
    }
    composeTestRule.waitForIdle()
  }
}

private const val TRAILER_URL = "https://www.youtube.com/watch?v=a"
