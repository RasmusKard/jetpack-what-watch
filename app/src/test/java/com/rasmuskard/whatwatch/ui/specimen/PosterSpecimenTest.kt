package com.rasmuskard.whatwatch.ui.specimen

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.FakeImageLoaderRule
import com.rasmuskard.whatwatch.ui.isOutsideSafeArea
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import org.junit.Assert.assertEquals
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

  @Test
  fun `shows every caption, poster and logo whole and inside the safe area`() {
    show(fontScale = 1f)

    assertEquals(EXPECTED_PARTS, partsWithProblems())
  }

  @Test
  fun `shows every caption, poster and logo whole and inside the safe area at font scale 1_2`() {
    show(fontScale = 1.2f)

    assertEquals(EXPECTED_PARTS, partsWithProblems())
  }

  @Test
  fun `loads the sample poster from a 2 by 3 image bundled with the app`() {
    show(fontScale = 1f)
    composeTestRule.waitForIdle()
    val asset =
        imageLoaderRule.requestedData.first().toString().removePrefix("file:///android_asset/")

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    ApplicationProvider.getApplicationContext<Context>().assets.open(asset).use {
      BitmapFactory.decodeStream(it, null, bounds)
    }

    assertEquals(500 to 750, bounds.outWidth to bounds.outHeight)
  }

  private fun show(fontScale: Float) {
    composeTestRule.setContent {
      DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
        AppTheme { PosterSpecimen() }
      }
    }
  }

  private fun partsWithProblems(): List<String> {
    val parts = composeTestRule.onAllNodes(hasTextOrDescription, useUnmergedTree = true)
    return List(parts.fetchSemanticsNodes().size) { parts[it] }
        .map { part ->
          val config = part.fetchSemanticsNode().config
          val label =
              (config.getOrNull(SemanticsProperties.Text)
                      ?: config.getOrNull(SemanticsProperties.ContentDescription))
                  .orEmpty()
                  .joinToString()
          when {
            part.isOutsideSafeArea() -> "$label: outside the safe area"
            part.textLayout()?.didOverflowHeight == true -> "$label: cut"
            else -> label
          }
        }
  }

  private fun SemanticsNodeInteraction.textLayout(): TextLayoutResult? {
    val layouts = mutableListOf<TextLayoutResult>()
    val getLayout = fetchSemanticsNode().config.getOrNull(SemanticsActions.GetTextLayoutResult)
    getLayout?.action?.invoke(layouts)
    return layouts.singleOrNull()
  }

  private companion object {
    val hasTextOrDescription =
        SemanticsMatcher.keyIsDefined(SemanticsProperties.Text) or
            SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription)
    val EXPECTED_PARTS =
        listOf("Loaded", "No poster URL", "Failed load").flatMap {
          listOf(it, "Sample poster, $it", "Poster from TMDB")
        }
  }
}
