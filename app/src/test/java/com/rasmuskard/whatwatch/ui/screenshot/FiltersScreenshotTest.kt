package com.rasmuskard.whatwatch.ui.screenshot

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.requestFocus
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.data.ApiResult
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.Genre
import com.rasmuskard.whatwatch.data.GenreChoice
import com.rasmuskard.whatwatch.data.TitleKinds
import com.rasmuskard.whatwatch.ui.filters.FiltersScreenHarness
import com.rasmuskard.whatwatch.ui.holdRemote
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FiltersScreenshotTest : FiltersScreenHarness() {
  @Test
  fun default() {
    showScreen()
    answerCount(ApiResult.Success(1_234))

    composeTestRule.saveScreenshot("filters/default")
  }

  @Test
  fun changed() {
    viewModel.update(
        Filters.Default.withGenre(Genre.Drama, GenreChoice.Included)
            .withGenre(Genre.Horror, GenreChoice.Excluded)
            .copy(kinds = TitleKinds.Shows, minVotes = 30_000),
    )
    showScreen()
    answerCount(ApiResult.Success(87))

    composeTestRule.saveScreenshot("filters/changed")
  }

  @Test
  fun `no matches`() {
    viewModel.update(Filters.Default.copy(kinds = TitleKinds.Shows))
    showScreen()
    answerCount(ApiResult.Success(0))

    composeTestRule.saveScreenshot("filters/no-matches")
  }

  @Test
  fun `genres dialog`() {
    viewModel.update(
        Filters.Default.withGenre(Genre.Drama, GenreChoice.Included)
            .withGenre(Genre.Horror, GenreChoice.Excluded),
    )
    showScreen()

    press(listOf(Key.DirectionLeft, Key.DirectionCenter))

    composeTestRule.saveScreenshot("filters/genres-dialog")
  }

  @Test
  fun `votes wheel`() {
    showScreen()
    composeTestRule.onNodeWithContentDescription("Votes, 10,000 votes or more").requestFocus()

    press(listOf(Key.DirectionCenter))

    composeTestRule.saveScreenshot("filters/votes-wheel")
  }

  @Test
  fun `year wheels`() {
    showScreen()

    press(List(3) { Key.DirectionLeft } + Key.DirectionCenter)

    composeTestRule.saveScreenshot("filters/year-wheels")
  }

  @Test
  fun settings() {
    showScreen()

    press(listOf(Key.DirectionUp, Key.DirectionCenter))

    composeTestRule.saveScreenshot("filters/settings")
  }

  @Test
  fun presets() {
    savePresets(
        Filters.Default.withGenre(Genre.Drama, GenreChoice.Included),
        Filters.Default.copy(kinds = TitleKinds.Shows),
    )
    showScreen()

    press(listOf(Key.DirectionDown))

    composeTestRule.saveScreenshot("filters/presets")
  }

  @Test
  fun `preset menu`() {
    savePresets(Filters.Default.withGenre(Genre.Drama, GenreChoice.Included))
    showScreen()

    press(listOf(Key.DirectionDown))
    composeTestRule.holdRemote(Key.DirectionCenter)
    composeTestRule.onNodeWithText("Delete preset").assertExists()

    composeTestRule.saveScreenshot("filters/preset-menu")
  }

  private fun savePresets(vararg presets: Filters) {
    presets.forEach {
      viewModel.update(it)
      viewModel.savePreset()
    }
    viewModel.update(Filters.Default)
  }
}
