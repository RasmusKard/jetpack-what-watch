package com.rasmuskard.whatwatch.ui.filters

import androidx.compose.ui.input.key.Key
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.data.ApiResult
import com.rasmuskard.whatwatch.ui.ComposableRuns
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FiltersRecompositionTest : FiltersScreenHarness() {
  @get:Rule val runs = ComposableRuns()

  @Before
  fun showSettledScreen() {
    showScreen()
    answerCount(ApiResult.Success(MATCHES))
  }

  @Test
  fun `toggling a genre chip runs only that chip, not the other windows`() {
    press(listOf(Key.DirectionLeft, Key.DirectionCenter))

    val ran = runs.during(composeTestRule) { press(listOf(Key.DirectionCenter)) }

    assertEquals(ran.toString(), 1, ran["GenreChip"])
    assertNotRun(ran, "TypeHalf", "RangeControl", "VotesReel")
  }

  @Test
  fun `a step on the Rating minimum wheel runs only the Rating window`() {
    press(List(4) { Key.DirectionLeft } + Key.DirectionCenter)

    val ran = runs.during(composeTestRule) { press(listOf(Key.DirectionUp)) }

    assertEquals(ran.toString(), 1, ran["RangeControl"])
    assertNotRun(ran, "TypeHalf", "VotesReel", "GenreReel")
  }

  @Test
  fun `the match count arriving with the genre dialog open runs none of the windows`() {
    press(listOf(Key.DirectionLeft, Key.DirectionCenter, Key.DirectionCenter))

    val ran = runs.during(composeTestRule) { answerCount(ApiResult.Success(MATCHES + 1)) }

    assertNotRun(ran, "FilterWindows", "RangeControl", "GenreChip")
  }

  private fun assertNotRun(ran: Map<String, Int>, vararg names: String) =
      assertEquals(ran.toString(), emptyMap<String, Int>(), ran.filterKeys { it in names })
}

private const val MATCHES = 1_200
