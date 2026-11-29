package com.rasmuskard.whatwatch.ui.result

import android.app.Application
import android.content.Intent
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.FakeImageLoaderRule
import com.rasmuskard.whatwatch.data.ApiError
import com.rasmuskard.whatwatch.data.ApiResult
import com.rasmuskard.whatwatch.data.FakeTitleRepository
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.TitleId
import com.rasmuskard.whatwatch.data.fakeTitle
import com.rasmuskard.whatwatch.ui.pressRemote
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ResultScreenTest {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  @get:Rule val imageLoaderRule = FakeImageLoaderRule()

  private val repository = FakeTitleRepository()
  private val plexUrl = "https://watch.plex.tv/movie/a"
  private val trailerUrl = "https://www.youtube.com/watch?v=a"
  private val application = ApplicationProvider.getApplicationContext<Application>()

  @Test
  fun `rolls through a batch into the next one in 3 presses`() {
    repository.respond(ApiResult.Success(List(3) { fakeTitle(it, plexUrl = plexUrl) }))
    repository.respond(ApiResult.Success(listOf(fakeTitle(7, plexUrl = plexUrl))))
    showScreen()
    composeTestRule.onNodeWithText("Title 0").assertIsDisplayed()

    press(Key.DirectionCenter)
    composeTestRule.onNodeWithText("Title 1").assertIsDisplayed()
    press(Key.DirectionCenter)
    press(Key.DirectionCenter)

    composeTestRule.onNodeWithText("Title 7").assertIsDisplayed()
    composeTestRule.onNodeWithText("Roll again").assertIsFocused()
  }

  @Test
  fun `shows no Plex button and keeps focus on Roll again while Plex is looked up and when it has no link`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(1))))
    showScreen()

    composeTestRule.onNodeWithText("Open in Plex").assertDoesNotExist()
    composeTestRule.onNodeWithText("Roll again").assertIsFocused()

    repository.respondPlex(ApiResult.Success(null))
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Open in Plex").assertDoesNotExist()
    composeTestRule.onNodeWithText("Roll again").assertIsFocused()
  }

  @Test
  fun `shows Open in Plex once a lookup finds the link`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(1))))
    showScreen()

    repository.respondPlex(ApiResult.Success(plexUrl))
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Open in Plex").assertIsDisplayed()
    composeTestRule.onNodeWithText("Roll again").assertIsFocused()
  }

  @Test
  fun `opens the Plex link in 2 presses`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(1, plexUrl = plexUrl))))
    showScreen()

    press(Key.DirectionRight)
    press(Key.DirectionCenter)

    val opened = shadowOf(application).nextStartedActivity
    assertEquals(Intent.ACTION_VIEW, opened.action)
    assertEquals(plexUrl, opened.dataString)
  }

  @Test
  fun `says so when no app opens the Plex link`() {
    shadowOf(application).checkActivities(true)
    repository.respond(ApiResult.Success(listOf(fakeTitle(1, plexUrl = plexUrl))))
    showScreen()

    press(Key.DirectionRight)
    press(Key.DirectionCenter)

    composeTestRule.onNodeWithText("No app on this TV can open Plex links.").assertIsDisplayed()
  }

  @Test
  fun `shows Watch trailer between Roll again and Open in Plex once a trailer is found`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(1, plexUrl = plexUrl))))
    showScreen()
    composeTestRule.onNodeWithText("Watch trailer").assertDoesNotExist()

    repository.respondTrailer(TitleId("tt1"), ApiResult.Success(trailerUrl))
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Roll again").assertIsFocused()
    press(Key.DirectionRight)
    composeTestRule.onNodeWithText("Watch trailer").assertIsFocused()
    press(Key.DirectionRight)
    composeTestRule.onNodeWithText("Open in Plex").assertIsFocused()
  }

  @Test
  fun `shows no Watch trailer button when the title has no trailer`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(1, plexUrl = plexUrl))))
    showScreen()

    repository.respondTrailer(TitleId("tt1"), ApiResult.Success(null))
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Watch trailer").assertDoesNotExist()
    composeTestRule.onNodeWithText("Open in Plex").assertIsDisplayed()
  }

  @Test
  fun `opens the trailer in 2 presses`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(1, plexUrl = plexUrl))))
    repository.respondTrailer(TitleId("tt1"), ApiResult.Success(trailerUrl))
    showScreen()

    press(Key.DirectionRight)
    press(Key.DirectionCenter)

    val opened = shadowOf(application).nextStartedActivity
    assertEquals(Intent.ACTION_VIEW, opened.action)
    assertEquals(trailerUrl, opened.dataString)
  }

  @Test
  fun `says so when no app opens the trailer, until the next roll`() {
    shadowOf(application).checkActivities(true)
    repository.respond(ApiResult.Success(List(2) { fakeTitle(it, plexUrl = plexUrl) }))
    repository.respondTrailer(TitleId("tt0"), ApiResult.Success(trailerUrl))
    showScreen()

    press(Key.DirectionRight)
    press(Key.DirectionCenter)
    composeTestRule.onNodeWithText(noYoutubeApp).assertIsDisplayed()
    composeTestRule.onNodeWithText("No app on this TV can open Plex links.").assertDoesNotExist()

    press(Key.DirectionLeft)
    press(Key.DirectionCenter)
    composeTestRule.onNodeWithText("Title 1").assertIsDisplayed()
    composeTestRule.onNodeWithText(noYoutubeApp).assertDoesNotExist()
  }

  @Test
  fun `says when no title matches`() {
    repository.respond(ApiResult.Success(emptyList()))
    showScreen()

    composeTestRule
        .onNodeWithText("No title matches these filters. Press back to change them.")
        .assertIsDisplayed()
  }

  @Test
  fun `explains a failed roll and retries it in 1 press`() {
    repository.respond(ApiResult.Failure(ApiError.RateLimited))
    showScreen()
    composeTestRule
        .onNodeWithText("The title server is getting too many requests. Wait a minute.")
        .assertIsDisplayed()

    repository.respond(ApiResult.Success(listOf(fakeTitle(1, plexUrl = plexUrl))))
    press(Key.DirectionCenter)

    composeTestRule.onNodeWithText("Title 1").assertIsDisplayed()
  }

  private fun showScreen() {
    val viewModel = ResultViewModel(Filters.Default, repository)
    composeTestRule.setContent {
      AppTheme { ResultRoute(Filters.Default, viewModel = viewModel) }
    }
  }

  private val noYoutubeApp = "No app on this TV can open YouTube links."

  private fun press(key: Key) = composeTestRule.pressRemote(key)
}
