package com.rasmuskard.whatwatch.ui.result

import android.app.Application
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.FakeImageLoaderRule
import com.rasmuskard.whatwatch.data.ApiError
import com.rasmuskard.whatwatch.data.ApiResult
import com.rasmuskard.whatwatch.data.FakeTitleRepository
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.Genre
import com.rasmuskard.whatwatch.data.Title
import com.rasmuskard.whatwatch.data.TitleId
import com.rasmuskard.whatwatch.data.fakeTitle
import com.rasmuskard.whatwatch.ui.pressRemote
import com.rasmuskard.whatwatch.ui.specimen.isCutByItsBox
import com.rasmuskard.whatwatch.ui.specimen.isOutsideSafeArea
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
  private val watchedTrailers = mutableListOf<String>()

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
    showPlexTitle()

    press(Key.DirectionDown)
    press(Key.DirectionCenter)

    assertEquals(plexUrl, openedUrl())
  }

  @Test
  fun `says so when no app opens the Plex link`() {
    shadowOf(application).checkActivities(true)
    showPlexTitle()

    press(Key.DirectionDown)
    press(Key.DirectionCenter)

    composeTestRule.onNodeWithText("No app on this TV can open Plex links.").assertIsDisplayed()
  }

  @Test
  fun `shows Watch trailer between Roll again and Open in Plex once a trailer is found`() {
    showPlexTitle()
    composeTestRule.onNodeWithText("Watch trailer").assertDoesNotExist()

    repository.respondTrailer(TitleId("tt1"), ApiResult.Success(trailerUrl))
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Roll again").assertIsFocused()
    press(Key.DirectionDown)
    composeTestRule.onNodeWithText("Watch trailer").assertIsFocused()
    press(Key.DirectionDown)
    composeTestRule.onNodeWithText("Open in Plex").assertIsFocused()
  }

  @Test
  fun `shows no Watch trailer button when the title has no trailer`() {
    showPlexTitle()

    repository.respondTrailer(TitleId("tt1"), ApiResult.Success(null))
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Watch trailer").assertDoesNotExist()
    composeTestRule.onNodeWithText("Open in Plex").assertIsDisplayed()
  }

  @Test
  fun `plays the trailer in the app in 2 presses`() {
    repository.respondTrailer(TitleId("tt1"), ApiResult.Success(trailerUrl))
    showPlexTitle()

    press(Key.DirectionDown)
    press(Key.DirectionCenter)

    assertEquals(listOf(trailerUrl), watchedTrailers)
    assertNull(shadowOf(application).nextStartedActivity)
  }

  @Test
  fun `comes back from the trailer with focus on Watch trailer`() {
    repository.respondTrailer(TitleId("tt1"), ApiResult.Success(trailerUrl))
    repository.respond(ApiResult.Success(listOf(fakeTitle(1, plexUrl = plexUrl))))
    val viewModel = ResultViewModel(Filters.Default, repository)
    var watching by mutableStateOf(false)
    composeTestRule.setContent {
      val saveableStateHolder = rememberSaveableStateHolder()
      AppTheme {
        if (!watching) {
          saveableStateHolder.SaveableStateProvider("result") {
            ResultRoute(
                Filters.Default,
                onWatchTrailer = { watching = true },
                viewModel = viewModel,
            )
          }
        }
      }
    }
    press(Key.DirectionDown)
    press(Key.DirectionCenter)
    composeTestRule.onNodeWithText("Watch trailer").assertDoesNotExist()

    watching = false

    composeTestRule.onNodeWithText("Watch trailer").assertIsFocused()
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

  @Test
  fun `goes back to the previous roll in 1 press`() {
    repository.respond(ApiResult.Success(List(2) { fakeTitle(it, plexUrl = plexUrl) }))
    showScreen()
    press(Key.DirectionCenter)
    composeTestRule.onNodeWithText("Title 1").assertIsDisplayed()

    press(Key.DirectionLeft)

    composeTestRule.onNodeWithText("Title 0").assertIsDisplayed()
    composeTestRule.onNodeWithText("Roll again").assertIsFocused()
  }

  @Test
  fun `shows an earlier roll with the links found for it`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(0), fakeTitle(1, plexUrl = plexUrl))))
    repository.respondTrailer(TitleId("tt0"), ApiResult.Success(trailerUrl))
    showScreen()
    repository.respondPlex(ApiResult.Success(plexUrl))
    press(Key.DirectionCenter)
    composeTestRule.onNodeWithText("Title 1").assertIsDisplayed()

    press(Key.DirectionLeft)

    composeTestRule.onNodeWithText("Title 0").assertIsDisplayed()
    composeTestRule.onNodeWithText("Watch trailer").assertIsDisplayed()
    composeTestRule.onNodeWithText("Open in Plex").assertIsDisplayed()
  }

  @Test
  fun `rolls after stepping back onto a new title at the end of the history`() {
    repository.respond(ApiResult.Success(List(3) { fakeTitle(it, plexUrl = plexUrl) }))
    showScreen()
    press(Key.DirectionCenter)
    press(Key.DirectionLeft)

    press(Key.DirectionCenter)

    composeTestRule.onNodeWithText("Title 2").assertIsDisplayed()
    composeTestRule.onNodeWithContentDescription(previousArrow).assertIsDisplayed()
    composeTestRule.onNodeWithContentDescription(nextArrow).assertDoesNotExist()
    press(Key.DirectionLeft)
    composeTestRule.onNodeWithText("Title 1").assertIsDisplayed()
    press(Key.DirectionLeft)
    composeTestRule.onNodeWithText("Title 0").assertIsDisplayed()
  }

  @Test
  fun `shows an arrow only toward earlier or later rolls`() {
    repository.respond(ApiResult.Success(List(3) { fakeTitle(it, plexUrl = plexUrl) }))
    showScreen()
    composeTestRule.onNodeWithContentDescription(previousArrow).assertDoesNotExist()
    composeTestRule.onNodeWithContentDescription(nextArrow).assertDoesNotExist()

    press(Key.DirectionCenter)
    press(Key.DirectionCenter)
    composeTestRule.onNodeWithContentDescription(previousArrow).assertIsDisplayed()
    composeTestRule.onNodeWithContentDescription(nextArrow).assertDoesNotExist()

    press(Key.DirectionLeft)
    composeTestRule.onNodeWithContentDescription(previousArrow).assertIsDisplayed()
    composeTestRule.onNodeWithContentDescription(nextArrow).assertIsDisplayed()

    press(Key.DirectionLeft)
    composeTestRule.onNodeWithText("Title 0").assertIsDisplayed()
    composeTestRule.onNodeWithContentDescription(previousArrow).assertDoesNotExist()
    composeTestRule.onNodeWithContentDescription(nextArrow).assertIsDisplayed()

    press(Key.DirectionLeft)
    composeTestRule.onNodeWithText("Title 0").assertIsDisplayed()
  }

  @Test
  fun `left and right never move focus between the buttons`() {
    repository.respondTrailer(TitleId("tt1"), ApiResult.Success(trailerUrl))
    showPlexTitle()

    press(Key.DirectionRight)
    composeTestRule.onNodeWithText("Roll again").assertIsFocused()
    press(Key.DirectionDown)
    press(Key.DirectionLeft)
    composeTestRule.onNodeWithText("Watch trailer").assertIsFocused()
    press(Key.DirectionRight)
    composeTestRule.onNodeWithText("Watch trailer").assertIsFocused()
  }

  @Test
  fun `leaves a failed roll with left and comes back to it with right`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(0, plexUrl = plexUrl))))
    repository.respond(ApiResult.Failure(ApiError.RateLimited))
    showScreen()
    press(Key.DirectionCenter)
    composeTestRule.onNodeWithText(rateLimited).assertIsDisplayed()

    press(Key.DirectionLeft)
    composeTestRule.onNodeWithText("Title 0").assertIsDisplayed()

    press(Key.DirectionRight)
    composeTestRule.onNodeWithText(rateLimited).assertIsDisplayed()
    composeTestRule.onNodeWithText("Try again").assertIsFocused()
  }

  @Test
  fun `steps back while the next roll loads, then forward to it`() {
    repository.respond(ApiResult.Success(List(2) { fakeTitle(it, plexUrl = plexUrl) }))
    showScreen()
    repository.holdSeen()
    press(Key.DirectionCenter)
    composeTestRule.onNodeWithText("Loading titles…").assertIsDisplayed()

    press(Key.DirectionLeft)
    composeTestRule.onNodeWithText("Title 0").assertIsDisplayed()
    repository.releaseSeen()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Title 0").assertIsDisplayed()

    press(Key.DirectionRight)
    composeTestRule.onNodeWithText("Title 1").assertIsDisplayed()
    composeTestRule.onNodeWithText("Roll again").assertIsFocused()
  }

  @Test
  fun `fits long titles with every button and arrow inside the safe area at font scale 1_2`() {
    val long =
        fakeTitle(1, name = "Dr. Strangelove or: How I Learned to Stop Worrying and Love the Bomb")
            .copy(
                runtimeMinutes = 95,
                genres = listOf(Genre.Comedy, Genre.War, Genre.Drama, Genre.Thriller),
                plot = "A general who has lost his mind orders a nuclear strike. ".repeat(6),
            )
    val usual = long.copy(id = TitleId("tt2"), name = "The Shawshank Redemption: Director's Cut")
    val short = long.copy(id = TitleId("tt3"), name = "Amazon Quests")
    repository.respond(ApiResult.Success(listOf(short, usual, long)))
    listOf(short, usual, long).forEach {
      repository.respondPlex(ApiResult.Success(plexUrl))
      repository.respondTrailer(it.id, ApiResult.Success(trailerUrl))
    }
    val viewModel = ResultViewModel(Filters.Default, repository)
    composeTestRule.setContent {
      DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(1.2f)) {
        AppTheme { ResultRoute(Filters.Default, onWatchTrailer = {}, viewModel = viewModel) }
      }
    }
    press(Key.DirectionCenter)
    press(Key.DirectionCenter)
    val atEnd = misfits(long, previousArrow)
    press(Key.DirectionLeft)
    val inMiddle = misfits(usual, previousArrow, nextArrow)
    press(Key.DirectionLeft)
    val atStart = misfits(short, nextArrow)

    assertEquals(emptyList<String>(), atEnd + inMiddle + atStart)
  }

  private fun misfits(title: Title, vararg arrows: String): List<String> =
      listOf(title.name, requireNotNull(title.plot), "Roll again", "Watch trailer", "Open in Plex")
          .filter {
            val text = composeTestRule.onNodeWithText(it, useUnmergedTree = true)
            text.isOutsideSafeArea() || text.isCutByItsBox()
          } + arrows.filter { composeTestRule.onNodeWithContentDescription(it).isOutsideSafeArea() }

  private fun showPlexTitle() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(1, plexUrl = plexUrl))))
    showScreen()
  }

  private fun openedUrl(): String? {
    val opened = shadowOf(application).nextStartedActivity
    assertEquals(Intent.ACTION_VIEW, opened.action)
    return opened.dataString
  }

  private fun showScreen() {
    val viewModel = ResultViewModel(Filters.Default, repository)
    composeTestRule.setContent {
      AppTheme {
        ResultRoute(
            Filters.Default,
            onWatchTrailer = { watchedTrailers += it },
            viewModel = viewModel,
        )
      }
    }
  }

  private val rateLimited = "The title server is getting too many requests. Wait a minute."
  private val previousArrow = "Press left for the title you rolled before"
  private val nextArrow = "Press right for the title you rolled after"

  private fun press(key: Key) = composeTestRule.pressRemote(key)
}
