package com.rasmuskard.whatwatch.ui.screenshot

import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.FakeImageLoaderRule
import com.rasmuskard.whatwatch.demoTitles
import com.rasmuskard.whatwatch.navigation.Route
import com.rasmuskard.whatwatch.posterImage
import com.rasmuskard.whatwatch.ui.pressRemote
import com.rasmuskard.whatwatch.ui.savedtitle.SavedTitleScreen
import com.rasmuskard.whatwatch.ui.settings.SavedLists
import com.rasmuskard.whatwatch.ui.settings.SettingsScreen
import com.rasmuskard.whatwatch.ui.specimen.textLayout
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsScreenshotTest {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  @get:Rule val imageLoaderRule = FakeImageLoaderRule(image = ::posterImage)

  @Test
  fun language() {
    showSettings(SavedLists(watchlist = demoTitles, notSuggested = demoTitles.take(1)))
    composeTestRule.onNodeWithText("English").assertIsDisplayed()

    composeTestRule.saveScreenshot("settings/language")
  }

  @Test
  fun watchlist() {
    showSettings(SavedLists(watchlist = demoTitles))

    press(listOf(Key.DirectionDown, Key.DirectionRight))
    composeTestRule.onAllNodes(hasText(demoTitles.first().name)).assertCountEquals(2)
    val cut =
        listOf("Rating", "Year", "Runtime", "1h 18m", "Votes").filter {
          composeTestRule.onNodeWithText(it, useUnmergedTree = true).textLayout().hasVisualOverflow
        }
    assertEquals(emptyList<String>(), cut)

    composeTestRule.saveScreenshot("settings/watchlist")
  }

  @Test
  fun `watchlist empty`() {
    showSettings(SavedLists())

    press(listOf(Key.DirectionDown))

    composeTestRule.saveScreenshot("settings/watchlist-empty")
  }

  @Test
  fun `saved title`() {
    val title = demoTitles.first().copy(trailerUrl = "https://www.youtube.com/watch?v=a")
    composeTestRule.setContent {
      AppTheme {
        SavedTitleScreen(
            Route.SavedTitle(title, watchlisted = true, notSuggested = false),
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
