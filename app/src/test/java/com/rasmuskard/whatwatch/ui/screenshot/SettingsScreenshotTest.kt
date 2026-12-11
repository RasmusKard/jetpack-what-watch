package com.rasmuskard.whatwatch.ui.screenshot

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.rasmuskard.whatwatch.data.ApiError
import com.rasmuskard.whatwatch.demoTitles
import com.rasmuskard.whatwatch.ui.pressRemote
import com.rasmuskard.whatwatch.ui.result.TitleMarks
import com.rasmuskard.whatwatch.ui.savedtitle.SavedTitleScreen
import com.rasmuskard.whatwatch.ui.settings.SavedLists
import com.rasmuskard.whatwatch.ui.settings.SettingsScreen
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import org.junit.Test

class SettingsScreenshotTest : PosterScreenshotTest() {

  @Test
  fun language() {
    showSettings(SavedLists.Loaded(watchlist = demoTitles, notSuggested = demoTitles.take(1)))
    composeTestRule.onNodeWithText("English").assertIsDisplayed()

    composeTestRule.saveScreenshot("settings/language")
  }

  @Test
  fun watchlist() {
    showSettings(SavedLists.Loaded(watchlist = demoTitles))

    press(listOf(Key.DirectionDown, Key.DirectionRight))
    composeTestRule.onAllNodes(hasText(demoTitles.first().name)).assertCountEquals(2)

    composeTestRule.saveScreenshot("settings/watchlist")
  }

  @Test
  fun `watchlist empty`() {
    showSettings(SavedLists.Loaded())

    press(listOf(Key.DirectionDown))

    composeTestRule.saveScreenshot("settings/watchlist-empty")
  }

  @Test
  fun loading() {
    showSettings(SavedLists.Loading)

    press(listOf(Key.DirectionDown))
    composeTestRule.onNodeWithText("Loading titles…").assertIsDisplayed()

    composeTestRule.saveScreenshot("settings/loading")
  }

  @Test
  fun failed() {
    showSettings(SavedLists.Failed(ApiError.Unreachable))

    press(listOf(Key.DirectionDown))
    composeTestRule.onNodeWithText("The title server cannot be reached.").assertIsDisplayed()

    composeTestRule.saveScreenshot("settings/failed")
  }

  @Test
  fun `saved title`() {
    val title = demoTitles.first().copy(trailerUrl = "https://www.youtube.com/watch?v=a")
    composeTestRule.setContent {
      AppTheme {
        SavedTitleScreen(
            title,
            TitleMarks(watchlisted = true, notSuggested = false),
            onToggle = {},
            onWatchTrailer = {},
        )
      }
    }
    composeTestRule.onNodeWithContentDescription("Watch trailer").assertIsDisplayed()

    composeTestRule.saveScreenshot("saved-title/title")
  }

  private fun press(keys: List<Key>) = keys.forEach { composeTestRule.pressRemote(it) }

  private fun showSettings(lists: SavedLists) {
    composeTestRule.setContent { AppTheme { SettingsScreen(lists, onOpenTitle = {}) } }
    composeTestRule.waitForIdle()
  }
}
