package com.rasmuskard.whatwatch.ui.screenshot

import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.ui.pressRemote
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import com.rasmuskard.whatwatch.ui.trailer.PlaybackStatus
import com.rasmuskard.whatwatch.ui.trailer.SubtitleTrack
import com.rasmuskard.whatwatch.ui.trailer.Trailer
import com.rasmuskard.whatwatch.ui.trailer.TrailerActions
import com.rasmuskard.whatwatch.ui.trailer.TrailerScreen
import com.rasmuskard.whatwatch.ui.trailer.TrailerUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TrailerScreenshotTest {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  private val english = SubtitleTrack("en", "English")
  private val playing =
      TrailerUiState(
          PlaybackStatus.Playing,
          second = { 72f },
          duration = 151f,
          tracks = listOf(english),
      )

  @Test
  fun loading() {
    showScreen(TrailerUiState())
    composeTestRule.onNodeWithText("Loading the trailer…").assertIsDisplayed()

    composeTestRule.saveScreenshot("trailer/loading")
  }

  @Test
  fun `controls while playing`() {
    showScreen(playing)
    composeTestRule.pressRemote(Key.DirectionCenter)
    composeTestRule.onNodeWithContentDescription("Pause").assertIsDisplayed()

    composeTestRule.saveScreenshot("trailer/playing")
  }

  @Test
  fun paused() {
    showScreen(playing.copy(status = PlaybackStatus.Paused))
    composeTestRule.onNodeWithContentDescription("Play").assertIsDisplayed()

    composeTestRule.saveScreenshot("trailer/paused")
  }

  @Test
  fun `subtitles dialog`() {
    showScreen(playing.copy(status = PlaybackStatus.Paused))
    listOf(Key.DirectionUp, Key.DirectionCenter).forEach { composeTestRule.pressRemote(it) }
    composeTestRule.onNode(isDialog()).assertExists()

    composeTestRule.saveScreenshot("trailer/subtitles-dialog")
  }

  @Test
  fun ended() {
    showScreen(playing.copy(status = PlaybackStatus.Ended))
    composeTestRule.onNodeWithText("Trailer over").assertIsDisplayed()

    composeTestRule.saveScreenshot("trailer/ended")
  }

  private fun showScreen(state: TrailerUiState) {
    val actions =
        TrailerActions(
            onPlayPause = {},
            onSeek = {},
            onWatchAgain = {},
            onBack = {},
            onSubtitles = {},
        )
    composeTestRule.setContent {
      AppTheme {
        TrailerScreen(
            Trailer("https://www.youtube.com/watch?v=a", "The Shawshank Redemption", 1994),
            state,
            actions,
        )
      }
    }
    composeTestRule.waitForIdle()
  }
}
