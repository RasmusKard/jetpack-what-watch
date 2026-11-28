package com.rasmuskard.whatwatch.ui.home

import androidx.compose.ui.input.InputMode
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.data.ApiError
import com.rasmuskard.whatwatch.data.fakeTitle
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HomeScreenTest {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  @Test
  fun `shows the loading line`() {
    show(HomeUiState.Loading)

    composeTestRule.onNodeWithText("Loading titles…").assertIsDisplayed()
  }

  @Test
  fun `shows each title's name, year and rating`() {
    show(
        HomeUiState.Titles(
            listOf(
                fakeTitle(0).copy(name = "Amazon Quest", year = 1949, rating = 6.0),
                fakeTitle(1).copy(name = "Severnyy sfinks", year = 2003, rating = 7.7),
                fakeTitle(2).copy(name = "Kindred", year = 2025, rating = 3.2),
            ),
        ),
    )

    for ((name, year, rating) in
        listOf(
            Triple("Amazon Quest", "1949", "6.0"),
            Triple("Severnyy sfinks", "2003", "7.7"),
            Triple("Kindred", "2025", "3.2"),
        )) {
      composeTestRule
          .onNode(
              hasText(name, substring = true) and
                  hasText(year, substring = true) and
                  hasText(rating, substring = true),
          )
          .assertIsDisplayed()
    }
  }

  @Test
  fun `names the error case when the fetch fails`() {
    show(HomeUiState.Error(ApiError.Unreachable))

    composeTestRule.onNodeWithText("Unreachable", substring = true).assertIsDisplayed()
  }

  @Test
  fun `announces the error message politely to screen readers`() {
    show(HomeUiState.Error(ApiError.Unreachable))

    composeTestRule
        .onNodeWithText("Unreachable", substring = true)
        .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
  }

  @Test
  fun `keeps 20 long title lines whole and inside the safe area at the largest text scale`() {
    val names = List(20) { "Title $it: " + "a very long name ".repeat(20) }
    show(HomeUiState.Titles(names.mapIndexed { index, name -> fakeTitle(index, name) }), 1.3f)

    val safeArea =
        DpRect(left = 48.dp, top = 27.dp, right = 960.dp - 48.dp, bottom = 540.dp - 27.dp)
    val bounds = names.map {
      composeTestRule.onNodeWithText(it, substring = true).getUnclippedBoundsInRoot()
    }
    assertEquals(
        emptyList<DpRect>(),
        bounds.filter {
          it.left < safeArea.left ||
              it.top < safeArea.top ||
              it.right > safeArea.right ||
              it.bottom > safeArea.bottom
        },
    )
    assertEquals(List(names.size) { bounds.first().height }, bounds.map { it.height })
  }

  private fun show(state: HomeUiState, fontScale: Float = 1f) {
    composeTestRule.setContent {
      DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
        AppTheme { HomeScreen(state) }
      }
    }
  }
}
