package com.rasmuskard.whatwatch.ui.result

import android.app.Application
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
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
import com.rasmuskard.whatwatch.data.SavedTitlesStore
import com.rasmuskard.whatwatch.data.Title
import com.rasmuskard.whatwatch.data.TitleId
import com.rasmuskard.whatwatch.data.fakeTitle
import com.rasmuskard.whatwatch.ui.pressRemote
import com.rasmuskard.whatwatch.ui.specimen.isCutByItsBox
import com.rasmuskard.whatwatch.ui.specimen.isOutsideSafeArea
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import com.rasmuskard.whatwatch.ui.trailer.Trailer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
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
  private val watchedTrailers = mutableListOf<Trailer>()
  private var filterChanges = 0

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

    composeTestRule.onNodeWithContentDescription("Open in Plex").assertDoesNotExist()
    composeTestRule.onNodeWithText("Roll again").assertIsFocused()

    repository.respondPlex(TitleId("tt1"), ApiResult.Success(null))
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithContentDescription("Open in Plex").assertDoesNotExist()
    composeTestRule.onNodeWithText("Roll again").assertIsFocused()
  }

  @Test
  fun `rolls onto the next title with its trailer and Plex buttons in 1 press`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(0, plexUrl = plexUrl), fakeTitle(1))))
    showScreen()
    repository.respondTrailer(TitleId("tt1"), ApiResult.Success(trailerUrl))
    repository.respondPlex(TitleId("tt1"), ApiResult.Success(plexUrl))
    assertEquals(listOf(TitleId("tt1")), repository.plexRequests)

    press(Key.DirectionCenter)

    composeTestRule.onNodeWithText("Title 1").assertIsDisplayed()
    composeTestRule.onNodeWithContentDescription("Watch trailer").assertIsDisplayed()
    composeTestRule.onNodeWithContentDescription("Open in Plex").assertIsDisplayed()
  }

  @Test
  fun `Roll again only rolls, through a whole batch, when every title has both links`() {
    val linked = { index: Int -> fakeTitle(index, plexUrl = plexUrl, trailerUrl = trailerUrl) }
    repository.respond(ApiResult.Success(List(20, linked)))
    repository.respond(ApiResult.Success(List(2) { linked(20 + it) }))
    showScreen()

    repeat(21) {
      press(Key.DirectionCenter)
      composeTestRule.onNodeWithText("Title ${it + 1}").assertIsDisplayed()
      composeTestRule.onNodeWithText("Roll again").assertIsFocused()
    }

    assertEquals(emptyList<Trailer>(), watchedTrailers)
    assertNull(shadowOf(application).nextStartedActivity)
  }

  @Test
  fun `loads the poster of the next title before Roll again`() {
    val next = "https://image.tmdb.org/t/p/w500/1.jpg"
    repository.respond(
        ApiResult.Success(
            listOf(fakeTitle(0, plexUrl = plexUrl), fakeTitle(1).copy(posterUrl = next)),
        ),
    )

    showScreen()
    composeTestRule.waitForIdle()

    assertTrue(next in imageLoaderRule.requestedData)
  }

  @Test
  fun `credits TMDB with its logo under the poster`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(1))))
    showScreen()

    val poster =
        composeTestRule
            .onNodeWithContentDescription("Poster of ", substring = true)
            .getUnclippedBoundsInRoot()
    val logo =
        composeTestRule
            .onNodeWithContentDescription("Poster from TMDB")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Image))
            .getUnclippedBoundsInRoot()
    assertTrue(logo.top >= poster.bottom)
  }

  @Test
  fun `shows Open in Plex once a lookup finds the link`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(1))))
    showScreen()

    repository.respondPlex(TitleId("tt1"), ApiResult.Success(plexUrl))
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithContentDescription("Open in Plex").assertIsDisplayed()
    composeTestRule.onNodeWithText("Roll again").assertIsFocused()
  }

  @Test
  fun `opens the Plex link in 2 presses`() {
    showPlexTitle()

    press(Key.DirectionRight)
    press(Key.DirectionCenter)

    assertEquals(plexUrl, openedUrl())
  }

  @Test
  fun `says so when no app opens the Plex link`() {
    shadowOf(application).checkActivities(true)
    showPlexTitle()

    press(Key.DirectionRight)
    press(Key.DirectionCenter)

    composeTestRule.onNodeWithText("No app on this TV can open Plex links.").assertIsDisplayed()
  }

  @Test
  fun `adds the title to the watchlist in 3 presses and takes it off in 1 more`() {
    showPlexTitle()

    press(Key.DirectionRight)
    press(Key.DirectionRight)
    press(Key.DirectionCenter)

    composeTestRule.onNodeWithContentDescription("On your watchlist").assertIsFocused()
    composeTestRule.onNodeWithText("On your watchlist").assertIsDisplayed()
    press(Key.DirectionCenter)
    composeTestRule.onNodeWithContentDescription("Add to watchlist").assertIsFocused()
    composeTestRule.onNodeWithText("Add to watchlist").assertIsDisplayed()
  }

  @Test
  fun `reaches Don't suggest again in 3 presses and names it under the buttons`() {
    showPlexTitle()

    repeat(3) { press(Key.DirectionRight) }

    composeTestRule.onNodeWithContentDescription("Don't suggest again").assertIsFocused()
    composeTestRule.onNodeWithText("Don't suggest again").assertIsDisplayed()
  }

  @Test
  fun `marks the title Don't suggest again in 4 presses and takes the mark off in 1 more`() {
    showPlexTitle()

    repeat(3) { press(Key.DirectionRight) }
    press(Key.DirectionCenter)

    composeTestRule.onNodeWithContentDescription("No longer suggested").assertIsFocused()
    composeTestRule.onNodeWithText("No longer suggested").assertIsDisplayed()
    press(Key.DirectionCenter)
    composeTestRule.onNodeWithContentDescription("Don't suggest again").assertIsFocused()
    composeTestRule.onNodeWithText("Don't suggest again").assertIsDisplayed()
  }

  @Test
  fun `names no button under the row while Roll again has focus`() {
    showPlexTitle()
    press(Key.DirectionRight)
    composeTestRule.onNodeWithText("Open in Plex").assertIsDisplayed()

    press(Key.DirectionLeft)

    composeTestRule.onNodeWithText("Open in Plex").assertDoesNotExist()
  }

  @Test
  fun `shows Watch trailer between Roll again and Open in Plex once a trailer is found`() {
    showPlexTitle()
    composeTestRule.onNodeWithContentDescription("Watch trailer").assertDoesNotExist()

    repository.respondTrailer(TitleId("tt1"), ApiResult.Success(trailerUrl))
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Roll again").assertIsFocused()
    press(Key.DirectionRight)
    composeTestRule.onNodeWithContentDescription("Watch trailer").assertIsFocused()
    press(Key.DirectionRight)
    composeTestRule.onNodeWithContentDescription("Open in Plex").assertIsFocused()
  }

  @Test
  fun `shows no Watch trailer button when the title has no trailer`() {
    showPlexTitle()

    repository.respondTrailer(TitleId("tt1"), ApiResult.Success(null))
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithContentDescription("Watch trailer").assertDoesNotExist()
    composeTestRule.onNodeWithContentDescription("Open in Plex").assertIsDisplayed()
  }

  @Test
  fun `plays the trailer in the app in 2 presses`() {
    repository.respondTrailer(TitleId("tt1"), ApiResult.Success(trailerUrl))
    showPlexTitle()

    press(Key.DirectionRight)
    press(Key.DirectionCenter)

    assertEquals(listOf(Trailer(trailerUrl, "Title 1", 2000)), watchedTrailers)
    assertNull(shadowOf(application).nextStartedActivity)
  }

  @Test
  fun `comes back from the trailer with focus on Watch trailer`() {
    repository.respondTrailer(TitleId("tt1"), ApiResult.Success(trailerUrl))
    repository.respond(ApiResult.Success(listOf(fakeTitle(1, plexUrl = plexUrl))))
    val viewModel = ResultViewModel(Filters.Default, repository, SavedTitlesStore())
    var watching by mutableStateOf(false)
    composeTestRule.setContent {
      val saveableStateHolder = rememberSaveableStateHolder()
      AppTheme {
        if (!watching) {
          saveableStateHolder.SaveableStateProvider("result") {
            ResultRoute(
                Filters.Default,
                onWatchTrailer = { watching = true },
                onChangeFilters = {},
                viewModel = viewModel,
            )
          }
        }
      }
    }
    press(Key.DirectionRight)
    press(Key.DirectionCenter)
    composeTestRule.onNodeWithContentDescription("Watch trailer").assertDoesNotExist()

    watching = false

    composeTestRule.onNodeWithContentDescription("Watch trailer").assertIsFocused()
  }

  @Test
  fun `says when no title matches and goes back to the filters in 1 press`() {
    repository.respond(ApiResult.Success(emptyList()))
    showScreen()

    composeTestRule.onNodeWithText("No title matches these filters.").assertIsDisplayed()
    composeTestRule.mainClock.advanceTimeBy(500)
    press(Key.DirectionCenter)

    assertEquals(1, filterChanges)
  }

  @Test
  fun `explains a failed roll and retries it in 1 press`() {
    repository.respond(ApiResult.Failure(ApiError.RateLimited))
    showScreen()
    composeTestRule.onNodeWithText(rateLimited).assertIsDisplayed()
    composeTestRule.onNodeWithText("Wait a minute.").assertIsDisplayed()

    repository.respond(ApiResult.Success(listOf(fakeTitle(1, plexUrl = plexUrl))))
    press(Key.DirectionCenter)

    composeTestRule.onNodeWithText("Title 1").assertIsDisplayed()
  }

  @Test
  fun `goes back to the filters from a failed roll in 2 presses`() {
    repository.respond(ApiResult.Failure(ApiError.Unreachable))
    showScreen()
    composeTestRule.onNodeWithText("The title server cannot be reached.").assertIsDisplayed()
    composeTestRule.onNodeWithText("Check the TV’s internet connection.").assertIsDisplayed()

    press(Key.DirectionRight)
    press(Key.DirectionCenter)

    assertEquals(1, filterChanges)
  }

  @Test
  fun `shows Titles you rolled only once there is a history`() {
    repository.respond(ApiResult.Success(List(2) { fakeTitle(it, plexUrl = plexUrl) }))
    showScreen()
    composeTestRule.onNodeWithText("Titles you rolled").assertDoesNotExist()

    press(Key.DirectionCenter)

    composeTestRule.onNodeWithText("Titles you rolled").assertIsDisplayed()
  }

  @Test
  fun `shows the previous roll with 1 press of up and returns with 1 press of down`() {
    repository.respond(ApiResult.Success(List(2) { fakeTitle(it, plexUrl = plexUrl) }))
    showScreen()
    press(Key.DirectionCenter)
    composeTestRule.onNodeWithText("Title 1").assertIsDisplayed()

    press(Key.DirectionUp)
    composeTestRule.onNodeWithText("Title 0").assertIsDisplayed()
    composeTestRule.onNodeWithText("Roll again").assertIsFocused()

    press(Key.DirectionDown)
    composeTestRule.onNodeWithText("Title 1").assertIsDisplayed()
    composeTestRule.onNodeWithText("Roll again").assertIsFocused()
  }

  @Test
  fun `shows an earlier roll with the links found for it`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(0), fakeTitle(1, plexUrl = plexUrl))))
    repository.respondTrailer(TitleId("tt0"), ApiResult.Success(trailerUrl))
    showScreen()
    repository.respondPlex(TitleId("tt0"), ApiResult.Success(plexUrl))
    press(Key.DirectionCenter)
    composeTestRule.onNodeWithText("Title 1").assertIsDisplayed()

    press(Key.DirectionUp)

    composeTestRule.onNodeWithText("Title 0").assertIsDisplayed()
    composeTestRule.onNodeWithContentDescription("Watch trailer").assertIsDisplayed()
    composeTestRule.onNodeWithContentDescription("Open in Plex").assertIsDisplayed()
  }

  @Test
  fun `rolls after stepping back onto a new title at the end of the history`() {
    repository.respond(ApiResult.Success(List(3) { fakeTitle(it, plexUrl = plexUrl) }))
    showScreen()
    press(Key.DirectionCenter)
    press(Key.DirectionUp)

    press(Key.DirectionCenter)

    composeTestRule.onNodeWithText("Title 2").assertIsDisplayed()
    composeTestRule.onNodeWithContentDescription(previousArrow).assertIsDisplayed()
    composeTestRule.onNodeWithContentDescription(nextArrow).assertDoesNotExist()
    press(Key.DirectionUp)
    composeTestRule.onNodeWithText("Title 1").assertIsDisplayed()
    press(Key.DirectionUp)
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

    press(Key.DirectionUp)
    composeTestRule.onNodeWithContentDescription(previousArrow).assertIsDisplayed()
    composeTestRule.onNodeWithContentDescription(nextArrow).assertIsDisplayed()

    press(Key.DirectionUp)
    composeTestRule.onNodeWithText("Title 0").assertIsDisplayed()
    composeTestRule.onNodeWithContentDescription(previousArrow).assertDoesNotExist()
    composeTestRule.onNodeWithContentDescription(nextArrow).assertIsDisplayed()

    press(Key.DirectionUp)
    composeTestRule.onNodeWithText("Title 0").assertIsDisplayed()
  }

  @Test
  fun `leaves back to the navigation instead of moving focus off the buttons`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(0, plexUrl = plexUrl))))
    showScreen()

    press(Key.Back)

    composeTestRule.onNodeWithText("Roll again").assertIsFocused()
  }

  @Test
  fun `up and down never move focus between the buttons`() {
    repository.respondTrailer(TitleId("tt1"), ApiResult.Success(trailerUrl))
    showPlexTitle()

    press(Key.DirectionDown)
    composeTestRule.onNodeWithText("Roll again").assertIsFocused()
    press(Key.DirectionRight)
    press(Key.DirectionUp)
    composeTestRule.onNodeWithContentDescription("Watch trailer").assertIsFocused()
    press(Key.DirectionDown)
    composeTestRule.onNodeWithContentDescription("Watch trailer").assertIsFocused()
  }

  @Test
  fun `leaves a failed roll with up and comes back to it with down`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(0, plexUrl = plexUrl))))
    repeat(2) { repository.respond(ApiResult.Failure(ApiError.RateLimited)) }
    showScreen()
    press(Key.DirectionCenter)
    composeTestRule.onNodeWithText(rateLimited).assertIsDisplayed()

    press(Key.DirectionUp)
    composeTestRule.onNodeWithText("Title 0").assertIsDisplayed()

    press(Key.DirectionDown)
    composeTestRule.onNodeWithText(rateLimited).assertIsDisplayed()
    composeTestRule.onNodeWithText("Try again").assertIsFocused()
  }

  @Test
  fun `offers Change filters while the next roll loads, steps back, then forward to it`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(0, plexUrl = plexUrl))))
    showScreen()
    press(Key.DirectionCenter)
    composeTestRule.onNodeWithText("Loading titles…").assertIsDisplayed()
    composeTestRule.onNodeWithText("Change filters").assertIsFocused()

    press(Key.DirectionUp)
    composeTestRule.onNodeWithText("Title 0").assertIsDisplayed()
    repository.respond(ApiResult.Success(listOf(fakeTitle(1, plexUrl = plexUrl))))
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Title 0").assertIsDisplayed()

    press(Key.DirectionDown)
    composeTestRule.onNodeWithText("Title 1").assertIsDisplayed()
    composeTestRule.onNodeWithText("Roll again").assertIsFocused()
  }

  @Test
  fun `stays on the result screen when a double press of Roll again lands on Change filters`() {
    repository.respond(ApiResult.Success(listOf(fakeTitle(0, plexUrl = plexUrl))))
    showScreen()
    composeTestRule.mainClock.autoAdvance = false

    press(Key.DirectionCenter)
    composeTestRule.mainClock.advanceTimeBy(100)
    press(Key.DirectionCenter)
    composeTestRule.mainClock.autoAdvance = true

    composeTestRule.onNodeWithText("Loading titles…").assertIsDisplayed()
    assertEquals(0, filterChanges)
    composeTestRule.mainClock.advanceTimeBy(500)
    press(Key.DirectionCenter)
    assertEquals(1, filterChanges)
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
      repository.respondPlex(it.id, ApiResult.Success(plexUrl))
      repository.respondTrailer(it.id, ApiResult.Success(trailerUrl))
    }
    val viewModel = ResultViewModel(Filters.Default, repository, SavedTitlesStore())
    composeTestRule.setContent {
      DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(1.2f)) {
        AppTheme {
          ResultRoute(
              Filters.Default,
              onWatchTrailer = {},
              onChangeFilters = {},
              viewModel = viewModel,
          )
        }
      }
    }
    press(Key.DirectionCenter)
    press(Key.DirectionCenter)
    val atEnd = misfits(long, previousArrow)
    press(Key.DirectionUp)
    val inMiddle = misfits(usual, previousArrow, nextArrow)
    press(Key.DirectionUp)
    val atStart = misfits(short, nextArrow)

    assertEquals(emptyList<String>(), atEnd + inMiddle + atStart)
  }

  @Test
  @Config(qualifiers = "+et")
  fun `keeps every button whole and inside the safe area in Estonian at font scale 1_3`() {
    repository.respondTrailer(TitleId("tt1"), ApiResult.Success(trailerUrl))
    repository.respond(ApiResult.Success(listOf(fakeTitle(1, plexUrl = plexUrl))))
    val viewModel = ResultViewModel(Filters.Default, repository, SavedTitlesStore())
    composeTestRule.setContent {
      DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(1.3f)) {
        AppTheme {
          ResultRoute(
              Filters.Default,
              onWatchTrailer = {},
              onChangeFilters = {},
              viewModel = viewModel,
          )
        }
      }
    }

    val buttons = composeTestRule.onAllNodes(hasClickAction())
    val misfits =
        (0..4).map { buttons[it] }.filter { it.isOutsideSafeArea() } +
            composeTestRule.onAllNodes(hasClickAction()).fetchSemanticsNodes().filter {
              it.size.width == 0
            }
    assertEquals(5, buttons.fetchSemanticsNodes().size)
    assertEquals(emptyList<Any>(), misfits)
  }

  private fun misfits(title: Title, vararg arrows: String): List<String> {
    val plot = composeTestRule.onNodeWithText(requireNotNull(title.plot), useUnmergedTree = true)
    val buttonsTop = composeTestRule.onNodeWithText("Roll again").getUnclippedBoundsInRoot().top
    val plotOverButtons =
        listOf("${title.name}: plot over the buttons").filter {
          plot.getUnclippedBoundsInRoot().bottom > buttonsTop
        }
    return listOf(title.name, title.plot, "Roll again").filter {
      val text = composeTestRule.onNodeWithText(it, useUnmergedTree = true)
      text.isOutsideSafeArea() || text.isCutByItsBox()
    } +
        (listOf("Watch trailer", "Open in Plex", "Add to watchlist", "Don't suggest again") +
                arrows)
            .filter { composeTestRule.onNodeWithContentDescription(it).isOutsideSafeArea() } +
        plotOverButtons
  }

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
    val viewModel = ResultViewModel(Filters.Default, repository, SavedTitlesStore())
    composeTestRule.setContent {
      AppTheme {
        ResultRoute(
            Filters.Default,
            onWatchTrailer = { watchedTrailers += it },
            onChangeFilters = { filterChanges++ },
            viewModel = viewModel,
        )
      }
    }
  }

  private val rateLimited = "The title server is getting too many requests."
  private val previousArrow = "Press up for the title you rolled before"
  private val nextArrow = "Press down for the title you rolled after"

  private fun press(key: Key) = composeTestRule.pressRemote(key)
}
