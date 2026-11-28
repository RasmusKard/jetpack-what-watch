package com.rasmuskard.whatwatch.ui.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.size
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.FakeImageLoaderRule
import com.rasmuskard.whatwatch.ui.theme.AppColorScheme
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PosterTest {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  @get:Rule val imageLoaderRule = FakeImageLoaderRule()

  @Before
  fun showEveryState() {
    composeTestRule.setContent {
      AppTheme {
        Row {
          POSTERS.forEach { (description, url) ->
            Poster(url, description, Modifier.width(200.dp))
          }
        }
      }
    }
  }

  @Test
  fun `draws a loaded poster and a placeholder for a missing or failed one`() {
    val centres =
        POSTERS.keys.associateWith {
          val pixels =
              composeTestRule.onNodeWithContentDescription(it).captureToImage().toPixelMap()
          pixels[pixels.width / 2, pixels.height / 2]
        }

    assertEquals(
        mapOf(
            LOADED to Color.Black,
            MISSING to AppColorScheme.surfaceVariant,
            FAILED to AppColorScheme.surfaceVariant,
        ),
        centres,
    )
  }

  @Test
  fun `sizes every poster 200 by 300 dp, loaded or not`() {
    val sizes =
        POSTERS.keys.associateWith {
          composeTestRule.onNodeWithContentDescription(it).getUnclippedBoundsInRoot().size
        }

    assertEquals(POSTERS.keys.associateWith { DpSize(200.dp, 300.dp) }, sizes)
  }

  @Test
  fun `names each poster to a screen reader and shows the TMDB logo and notice under it`() {
    POSTERS.keys.forEach {
      composeTestRule
          .onNodeWithContentDescription(it)
          .assertIsDisplayed()
          .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Image))
    }
    val attributions = composeTestRule.onAllNodes(hasContentDescription("TMDB") and hasText(NOTICE))
    attributions.assertCountEquals(POSTERS.size)
    POSTERS.keys.indices.forEach { attributions[it].assertIsDisplayed() }
  }

  private companion object {
    const val LOADED = "Poster of Loaded"
    const val MISSING = "Poster of Missing"
    const val FAILED = "Poster of Failed"
    const val NOTICE =
        "This application uses TMDB and the TMDB APIs but is not endorsed, certified, or " +
            "otherwise approved by TMDB."
    val POSTERS =
        mapOf(
            LOADED to "https://image.tmdb.org/t/p/w500/pYBoeSm1JSzp4PJ3mnsTsbcIGKZ.jpg",
            MISSING to null,
            FAILED to FakeImageLoaderRule.FAILING_URL,
        )
  }
}
