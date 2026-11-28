package com.rasmuskard.whatwatch.ui.specimen

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.FakeImageLoaderRule
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PosterSpecimenTest {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  @get:Rule val imageLoaderRule = FakeImageLoaderRule()

  @Before
  fun showSpecimen() {
    composeTestRule.setContent { AppTheme { PosterSpecimen() } }
  }

  @Test
  fun `lays out every caption, poster and attribution inside the safe area`() {
    val nodes =
        CAPTIONS.flatMap { caption ->
          listOf(
              caption to composeTestRule.onNodeWithText(caption),
              "poster $caption" to
                  composeTestRule.onNodeWithContentDescription("Sample poster, $caption"),
          )
        } +
            CAPTIONS.indices.map {
              "attribution $it" to composeTestRule.onAllNodesWithContentDescription("TMDB")[it]
            }

    val outsideSafeArea = nodes.filter { (_, node) -> node.isOutsideSafeArea() }.map { it.first }

    assertEquals(emptyList<String>(), outsideSafeArea)
  }

  @Test
  fun `loads the sample poster from a 2 by 3 image bundled with the app`() {
    composeTestRule.waitForIdle()
    val asset =
        imageLoaderRule.requestedData.first().toString().removePrefix("file:///android_asset/")

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    ApplicationProvider.getApplicationContext<Context>().assets.open(asset).use {
      BitmapFactory.decodeStream(it, null, bounds)
    }

    assertEquals(500 to 750, bounds.outWidth to bounds.outHeight)
  }

  private companion object {
    val CAPTIONS = listOf("Loaded", "No poster URL", "Failed load")
  }
}
