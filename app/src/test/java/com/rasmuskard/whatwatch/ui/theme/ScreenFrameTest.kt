package com.rasmuskard.whatwatch.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScreenFrameTest {
  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun `keeps a full-size child inside the TV safe area`() {
    composeTestRule.setContent {
      AppTheme { ScreenFrame { Box(Modifier.fillMaxSize().testTag("child")) } }
    }

    assertEquals(
        DpRect(left = 0.dp, top = 0.dp, right = 960.dp, bottom = 540.dp),
        composeTestRule.onRoot().getUnclippedBoundsInRoot(),
    )
    assertEquals(
        DpRect(left = 48.dp, top = 27.dp, right = 960.dp - 48.dp, bottom = 540.dp - 27.dp),
        composeTestRule.onNodeWithTag("child").getUnclippedBoundsInRoot(),
    )
  }

  @Test
  fun `draws a full-size backdrop to the screen edges`() {
    composeTestRule.setContent {
      AppTheme { ScreenFrame(backdrop = { Box(Modifier.fillMaxSize().testTag("backdrop")) }) {} }
    }

    assertEquals(
        DpRect(left = 0.dp, top = 0.dp, right = 960.dp, bottom = 540.dp),
        composeTestRule.onNodeWithTag("backdrop").getUnclippedBoundsInRoot(),
    )
  }
}
