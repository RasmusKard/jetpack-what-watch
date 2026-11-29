package com.rasmuskard.whatwatch.ui.component

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.BuildConfig
import com.rasmuskard.whatwatch.FakeImageLoaderRule
import com.rasmuskard.whatwatch.ui.colorsIn
import com.rasmuskard.whatwatch.ui.screenPixels
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import com.rasmuskard.whatwatch.ui.theme.ScreenFrame
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PosterWallTest {
  @get:Rule val composeTestRule = createComposeRule()

  private var apiHasWall = true

  @get:Rule val imageLoaderRule = FakeImageLoaderRule(fails = { !apiHasWall })

  @Test
  fun `asks the API for the wall of the current UTC day`() {
    showWall()

    assertEquals(
        listOf("${BuildConfig.API_BASE_URL}/rpc/poster_wall?day=${LocalDate.now(ZoneOffset.UTC)}"),
        imageLoaderRule.requestedData,
    )
  }

  @Test
  fun `shows placeholder posters while the API has no wall image`() {
    apiHasWall = false
    showWall()

    val colors = wallColors()

    assertTrue("only ${colors.size} colours", colors.size > 2)
  }

  @Test
  fun `covers the placeholder posters with the wall image once it loads`() {
    showWall()

    assertEquals(1, wallColors().size)
  }

  private fun showWall() {
    composeTestRule.setContent {
      AppTheme { ScreenFrame(backdrop = { PosterWall(Modifier.fillMaxSize()) }) {} }
    }
  }

  private fun wallColors(): Set<Int> {
    val pixels = composeTestRule.screenPixels()
    return pixels.colorsIn(0 until pixels.width step 4, 0 until pixels.height step 4)
  }
}
