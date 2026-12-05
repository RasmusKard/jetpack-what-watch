package com.rasmuskard.whatwatch.ui.filters

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.requestFocus
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.Genre
import com.rasmuskard.whatwatch.data.GenreChoice
import com.rasmuskard.whatwatch.ui.assertFocusRingWhole
import com.rasmuskard.whatwatch.ui.assertNoFocusRing
import com.rasmuskard.whatwatch.ui.focusDialogWindow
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
    press(listOf(Key.DirectionRight))
    composeTestRule.assertFocusRingWhole(composeTestRule.onNodeWithText("Horror"))
  }

  @Test
  fun `shows the whole ring on the reels at both ends and on the header`() {
    showScreen()

    composeTestRule.assertFocusRingWhole(composeTestRule.onNodeWithText("Roll"))
    press(List(6) { Key.DirectionLeft })
    composeTestRule.assertFocusRingWhole(composeTestRule.onNodeWithText("Movies"))
    press(listOf(Key.DirectionUp))
    composeTestRule.assertFocusRingWhole(composeTestRule.onNodeWithText("Eesti keel"))
  }

  @Test
  fun `shows the whole ring on genres at the edges of the genre dialog`() {
    showScreen()
    press(listOf(Key.DirectionLeft) + List(4) { Key.DirectionDown } + Key.DirectionCenter)
    composeTestRule.focusDialogWindow()

    composeTestRule.assertFocusRingWhole(composeTestRule.onNodeWithText("Action"))
    press(List(3) { Key.DirectionRight })
    composeTestRule.assertFocusRingWhole(composeTestRule.onNodeWithText("Biography"))
    listOf("Drama", "Game-Show", "Musical", "Romance", "Talk-Show").forEach {
      press(listOf(Key.DirectionDown))
      composeTestRule.assertFocusRingWhole(composeTestRule.onNodeWithText(it))
    }
  }

  @Test
  fun `shows only the wheel's ring while a wheel window is open, none on the reel behind`() {
    showScreen()
    val rating = composeTestRule.onNodeWithContentDescription("Rating, 5.0 or more")
    rating.requestFocus()

    press(listOf(Key.DirectionCenter))
    composeTestRule.focusDialogWindow()

    composeTestRule.onAllNodes(isDialog()).assertCountEquals(1)
    composeTestRule.assertFocusRingWhole(
        composeTestRule.onNodeWithContentDescription("Minimum 5.0"),
    )
    composeTestRule.assertNoFocusRing(rating)
  }
}
