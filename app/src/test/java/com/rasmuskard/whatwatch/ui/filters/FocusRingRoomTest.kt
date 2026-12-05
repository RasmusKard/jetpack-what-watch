package com.rasmuskard.whatwatch.ui.filters

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.Genre
import com.rasmuskard.whatwatch.data.GenreChoice
import com.rasmuskard.whatwatch.ui.assertFocusRingWhole
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FocusRingRoomTest : FiltersScreenHarness() {
  @Test
  fun `shows the whole ring on the first and last saved preset`() {
    listOf(Genre.Drama, Genre.Horror).forEach {
      viewModel.update(Filters.Default.withGenre(it, GenreChoice.Included))
      viewModel.savePreset()
    }
    viewModel.update(Filters.Default)
    showScreen()

    press(listOf(Key.DirectionDown))
    composeTestRule.assertFocusRingWhole(composeTestRule.onNodeWithText("Drama"))
    press(listOf(Key.DirectionDown))
    composeTestRule.assertFocusRingWhole(composeTestRule.onNodeWithText("Horror"))
  }

  @Test
  fun `shows the whole ring on the first and last filter`() {
    showScreen()

    press(listOf(Key.DirectionLeft, Key.DirectionLeft))
    composeTestRule.assertFocusRingWhole(composeTestRule.onNodeWithText("Movies"))
    press(List(4) { Key.DirectionDown })
    composeTestRule.assertFocusRingWhole(composeTestRule.onNodeWithText("Any genre"))
  }

  @Test
  fun `shows the whole ring on genres at the edges of the genre dialog`() {
    showScreen()
    press(listOf(Key.DirectionLeft) + List(4) { Key.DirectionDown } + Key.DirectionCenter)

    composeTestRule.assertFocusRingWhole(composeTestRule.onNodeWithText("Action"))
    press(List(3) { Key.DirectionRight })
    composeTestRule.assertFocusRingWhole(composeTestRule.onNodeWithText("Biography"))
    listOf("Drama", "Game-Show", "Musical", "Romance", "Talk-Show").forEach {
      press(listOf(Key.DirectionDown))
      composeTestRule.assertFocusRingWhole(composeTestRule.onNodeWithText(it))
    }
  }
}
