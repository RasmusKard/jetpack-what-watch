package com.rasmuskard.whatwatch.ui.result

import androidx.compose.ui.input.InputMode
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.FakeImageLoaderRule
import com.rasmuskard.whatwatch.data.fakeTitle
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TitleViewTest {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  @get:Rule val imageLoaderRule = FakeImageLoaderRule()

  @Test
  fun `starts on Watch trailer when there is no lead button`() {
    show(trailerUrl = "https://www.youtube.com/watch?v=a")

    composeTestRule.onNodeWithContentDescription("Watch trailer").assertIsFocused()
  }

  @Test
  fun `starts on Add to watchlist when there is no lead button and no link`() {
    show(trailerUrl = null)

    composeTestRule.onNodeWithContentDescription("Add to watchlist").assertIsFocused()
  }

  private fun show(trailerUrl: String?) {
    composeTestRule.setContent {
      AppTheme {
        TitleView(
            ResultPage.Showing(fakeTitle(1), plexUrl = null, trailerUrl = trailerUrl),
            TitleMarks(watchlisted = false, notSuggested = false),
            LinkStatus(),
            TitleActions(
                onOpenLink = { _, _, _ -> },
                onToggleWatchlist = {},
                onToggleNotSuggested = {},
            ),
        )
      }
    }
  }
}
