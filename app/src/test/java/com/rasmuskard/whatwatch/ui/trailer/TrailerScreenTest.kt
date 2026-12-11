package com.rasmuskard.whatwatch.ui.trailer

import android.app.Application
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.ui.component.focusReach
import com.rasmuskard.whatwatch.ui.pressRemote
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class TrailerScreenTest {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  private val application = ApplicationProvider.getApplicationContext<Application>()
  private val trailer =
      Trailer("https://www.youtube.com/watch?v=a", "The Shawshank Redemption", 1994)
  private val english = SubtitleTrack("en", "English")
  private val playing = TrailerUiState(PlaybackStatus.Playing, second = { 72f }, duration = 151f)
  private val calls = mutableListOf<String>()
  private var state by mutableStateOf(playing)

  @Test
  fun `pauses in 2 presses, the first showing the controls`() {
    showScreen()

    press(Key.DirectionCenter)
    composeTestRule.onNodeWithText("The Shawshank Redemption").assertIsDisplayed()
    composeTestRule.onNodeWithText("(1994)").assertIsDisplayed()
    composeTestRule.onNodeWithText("1:12").assertIsDisplayed()
    composeTestRule.onNodeWithText("2:31").assertIsDisplayed()
    composeTestRule.onNodeWithContentDescription("Pause").assertIsDisplayed()
    assertEquals(emptyList<String>(), calls)
    press(Key.DirectionCenter)

    assertEquals(listOf("play/pause"), calls)
  }

  @Test
  fun `skips 10 s ahead in 2 presses and back in 1 more`() {
    showScreen()

    press(listOf(Key.DirectionCenter, Key.DirectionRight, Key.DirectionLeft))

    assertEquals(listOf("seek 10.0", "seek -10.0"), calls)
  }

  @Test
  fun `turns on English subtitles in 5 presses`() {
    state = playing.copy(tracks = listOf(english))
    showScreen()

    press(listOf(Key.DirectionCenter, Key.DirectionUp))
    composeTestRule.onNodeWithText("Subtitles: Off").assertIsFocused()
    press(Key.DirectionCenter)
    composeTestRule.onNodeWithText("Off").assertIsFocused().assertIsSelected()
    press(listOf(Key.DirectionDown, Key.DirectionCenter))

    assertEquals(listOf("subtitles English"), calls)
    composeTestRule.onNode(isDialog()).assertDoesNotExist()
    composeTestRule.onNodeWithText("Subtitles: Off").assertIsFocused()
  }

  @Test
  fun `keeps the focused subtitles row's ring inside the safe area`() {
    state = playing.copy(tracks = listOf(english))
    showScreen()

    press(listOf(Key.DirectionCenter, Key.DirectionUp, Key.DirectionCenter))

    val row = composeTestRule.onNodeWithText("Off").assertIsFocused().getUnclippedBoundsInRoot()
    val reach = focusReach(row.right - row.left)
    assertTrue("Off's ring ends at ${row.right + reach}", row.right + reach <= 912.dp)
  }

  @Test
  fun `names the subtitles shown on the button`() {
    state = playing.copy(tracks = listOf(english), subtitles = english)
    showScreen()

    press(Key.DirectionCenter)

    composeTestRule.onNodeWithText("Subtitles: English").assertIsDisplayed()
  }

  @Test
  fun `offers no Subtitles button when the video has no subtitles`() {
    showScreen()

    press(Key.DirectionCenter)

    composeTestRule.onNodeWithText("Subtitles", substring = true).assertDoesNotExist()
  }

  @Test
  fun `hides the controls 3 s after the last press while playing`() {
    showScreen()
    composeTestRule.mainClock.autoAdvance = false
    press(Key.DirectionCenter)
    composeTestRule.mainClock.advanceTimeBy(2_500)
    press(Key.DirectionRight)
    composeTestRule.mainClock.advanceTimeBy(2_500)
    composeTestRule.onNodeWithText("2:31").assertIsDisplayed()

    composeTestRule.mainClock.advanceTimeBy(1_000)

    composeTestRule.onNodeWithText("2:31").assertDoesNotExist()
  }

  @Test
  fun `keeps the controls while paused, with play on the bar`() {
    state = playing.copy(status = PlaybackStatus.Paused)
    showScreen()
    composeTestRule.mainClock.advanceTimeBy(10_000)

    composeTestRule.onNodeWithContentDescription("Play").assertIsDisplayed()
  }

  @Test
  fun `the media key plays and pauses without showing the controls`() {
    showScreen()

    press(Key.MediaPlayPause)

    assertEquals(listOf("play/pause"), calls)
    composeTestRule.onNodeWithText("2:31").assertDoesNotExist()
  }

  @Test
  fun `says it is loading the trailer until it plays`() {
    state = TrailerUiState()
    showScreen()

    composeTestRule.onNodeWithText("Loading the trailer…").assertIsDisplayed()
    press(Key.DirectionCenter)
    assertEquals(emptyList<String>(), calls)

    state = playing
    composeTestRule.onNodeWithText("Loading the trailer…").assertDoesNotExist()
  }

  @Test
  fun `goes back to the title in 1 press once the trailer is over`() {
    state = playing.copy(status = PlaybackStatus.Ended)
    showScreen()
    composeTestRule.onNodeWithText("Trailer over").assertIsDisplayed()
    composeTestRule.onNodeWithText("Back to the title").assertIsFocused()

    press(Key.DirectionCenter)

    assertEquals(listOf("back"), calls)
  }

  @Test
  fun `keeps the focused button's ring inside the safe area once the trailer is over`() {
    state = playing.copy(status = PlaybackStatus.Ended)
    showScreen()

    val back =
        composeTestRule
            .onNodeWithText("Back to the title")
            .assertIsFocused()
            .getUnclippedBoundsInRoot()
    val reach = focusReach(back.right - back.left)
    assertTrue("Back's ring starts at ${back.left - reach}", back.left - reach >= 48.dp)
  }

  @Test
  fun `watches again in 2 presses once the trailer is over`() {
    state = playing.copy(status = PlaybackStatus.Ended)
    showScreen()

    press(listOf(Key.DirectionRight, Key.DirectionCenter))

    assertEquals(listOf("watch again"), calls)
  }

  @Test
  fun `hands a link it cannot play to the YouTube app and leaves`() {
    showRoute()

    val opened = shadowOf(application).nextStartedActivity
    assertEquals(Intent.ACTION_VIEW, opened.action)
    assertEquals(URL_WITHOUT_VIDEO_ID, opened.dataString)
    assertEquals(listOf("done"), calls)
  }

  @Test
  fun `says so when no app opens a link it cannot play`() {
    shadowOf(application).checkActivities(true)
    showRoute()

    composeTestRule.onNodeWithText("No app on this TV can open YouTube links.").assertIsDisplayed()
    assertEquals(emptyList<String>(), calls)
  }

  private fun press(keys: List<Key>) = keys.forEach { composeTestRule.pressRemote(it) }

  private fun press(key: Key) = composeTestRule.pressRemote(key)

  private fun showScreen() {
    val actions =
        TrailerActions(
            onPlayPause = { calls += "play/pause" },
            onSeek = { calls += "seek $it" },
            onWatchAgain = { calls += "watch again" },
            onBack = { calls += "back" },
            onSubtitles = { calls += "subtitles ${it?.name}" },
        )
    composeTestRule.setContent { AppTheme { TrailerScreen(trailer, state, actions) } }
    composeTestRule.waitForIdle()
  }

  private fun showRoute() {
    composeTestRule.setContent {
      AppTheme {
        TrailerRoute(
            trailer.copy(url = URL_WITHOUT_VIDEO_ID),
            rememberWarmPlayer(),
            onDone = { calls += "done" },
        )
      }
    }
    composeTestRule.waitForIdle()
  }
}

private const val URL_WITHOUT_VIDEO_ID = "https://www.youtube.com/playlist?list=a"
