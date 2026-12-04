package com.rasmuskard.whatwatch.ui.trailer

import android.app.Application
import android.content.Intent
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class TrailerScreenTest {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  private val application = ApplicationProvider.getApplicationContext<Application>()
  private val urlWithoutVideoId = "https://www.youtube.com/playlist?list=a"
  private var doneCalls = 0

  @Test
  fun `hands a link it cannot play to the YouTube app and leaves`() {
    showTrailer()

    val opened = shadowOf(application).nextStartedActivity
    assertEquals(Intent.ACTION_VIEW, opened.action)
    assertEquals(urlWithoutVideoId, opened.dataString)
    assertEquals(1, doneCalls)
  }

  @Test
  fun `says so when no app opens a link it cannot play`() {
    shadowOf(application).checkActivities(true)
    showTrailer()

    composeTestRule.onNodeWithText("No app on this TV can open YouTube links.").assertIsDisplayed()
    assertEquals(0, doneCalls)
  }

  private fun showTrailer() {
    composeTestRule.setContent {
      AppTheme { TrailerRoute(urlWithoutVideoId, onDone = { doneCalls++ }) }
    }
    composeTestRule.waitForIdle()
  }
}
