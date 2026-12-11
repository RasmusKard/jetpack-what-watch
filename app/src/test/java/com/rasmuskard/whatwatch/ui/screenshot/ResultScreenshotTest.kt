package com.rasmuskard.whatwatch.ui.screenshot

import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.FakeImageLoaderRule
import com.rasmuskard.whatwatch.data.ApiError
import com.rasmuskard.whatwatch.data.ApiResult
import com.rasmuskard.whatwatch.data.FakeTitleRepository
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.SavedTitlesStore
import com.rasmuskard.whatwatch.data.Title
import com.rasmuskard.whatwatch.demoTitles
import com.rasmuskard.whatwatch.posterImage
import com.rasmuskard.whatwatch.ui.result.ResultRoute
import com.rasmuskard.whatwatch.ui.result.ResultViewModel
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ResultScreenshotTest {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  @get:Rule val imageLoaderRule = FakeImageLoaderRule(image = ::posterImage)

  private val repository = FakeTitleRepository()

  @Test
  fun `title with trailer and Plex`() {
    repository.respondTrailer(theGeneral.id, ApiResult.Success(TRAILER_URL))
    showScreen(ApiResult.Success(listOf(theGeneral)))
    composeTestRule.onNodeWithContentDescription("Watch trailer").assertIsDisplayed()

    composeTestRule.saveScreenshot("result/title")
  }

  @Test
  fun `title on the watchlist`() {
    repository.respondTrailer(theGeneral.id, ApiResult.Success(TRAILER_URL))
    showScreen(ApiResult.Success(listOf(theGeneral)))
    composeTestRule.onRoot().performKeyInput {
      repeat(3) { pressKey(Key.DirectionRight) }
      pressKey(Key.DirectionCenter)
    }
    composeTestRule.onNodeWithContentDescription("On your watchlist").assertIsFocused()

    composeTestRule.saveScreenshot("result/title-watchlisted")
  }

  @Test
  fun `title no longer suggested`() {
    repository.respondTrailer(theGeneral.id, ApiResult.Success(TRAILER_URL))
    showScreen(ApiResult.Success(listOf(theGeneral)))
    composeTestRule.onRoot().performKeyInput {
      repeat(4) { pressKey(Key.DirectionRight) }
      pressKey(Key.DirectionCenter)
    }
    composeTestRule.onNodeWithContentDescription("No longer suggested").assertIsFocused()

    composeTestRule.saveScreenshot("result/title-not-suggested")
  }

  @Test
  fun `poster fails`() {
    showScreen(
        ApiResult.Success(listOf(theGeneral.copy(posterUrl = FakeImageLoaderRule.FAILING_URL))),
    )
    composeTestRule.onNodeWithText("The General").assertIsDisplayed()

    composeTestRule.saveScreenshot("result/poster-failed")
  }

  @Test
  fun `roll failed`() {
    showScreen(ApiResult.Failure(ApiError.RateLimited))
    composeTestRule.onNodeWithText("Try again").assertIsDisplayed()

    composeTestRule.saveScreenshot("result/roll-failed")
  }

  @Test
  fun `no matches`() {
    showScreen(ApiResult.Success(emptyList()))
    composeTestRule.onNodeWithText("No title matches these filters.").assertIsDisplayed()
    composeTestRule.mainClock.advanceTimeBy(SETTLE_MILLIS)

    composeTestRule.saveScreenshot("result/no-matches")
  }

  private fun showScreen(batch: ApiResult<List<Title>>) {
    repository.respond(batch)
    val viewModel = ResultViewModel(Filters.Default, repository, SavedTitlesStore())
    composeTestRule.setContent {
      AppTheme {
        ResultRoute(
            Filters.Default,
            onWatchTrailer = {},
            onChangeFilters = {},
            viewModel = viewModel,
        )
      }
    }
    composeTestRule.waitForIdle()
  }
}

private const val TRAILER_URL = "https://www.youtube.com/watch?v=a"
private const val SETTLE_MILLIS = 500L

private val theGeneral = demoTitles.first()
