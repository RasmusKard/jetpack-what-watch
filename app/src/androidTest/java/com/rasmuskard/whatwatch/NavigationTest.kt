package com.rasmuskard.whatwatch

import android.view.KeyEvent
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.platform.app.InstrumentationRegistry
import com.rasmuskard.whatwatch.data.FakeCatalog
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test

@HiltAndroidTest
class NavigationTest {
  @get:Rule(order = 0) val hiltRule = HiltAndroidRule(this)

  @get:Rule(order = 1)
  val composeTestRule =
      createAndroidComposeRule<MainActivity>(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  @Test
  fun backFromDetailsFocusesTheOpenedCard() {
    val opened = FakeCatalog[1].title
    composeTestRule.onNodeWithText(FakeCatalog[0].title).assertIsFocused()

    pressKey(KeyEvent.KEYCODE_DPAD_RIGHT)
    pressKey(KeyEvent.KEYCODE_DPAD_CENTER)
    composeTestRule
        .onNodeWithText(composeTestRule.activity.getString(R.string.back))
        .assertIsFocused()
    composeTestRule.onNodeWithText(opened).assertExists()

    pressKey(KeyEvent.KEYCODE_BACK)
    composeTestRule.onNodeWithText(opened).assertIsFocused()
  }

  private fun pressKey(keyCode: Int) {
    InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(keyCode)
    composeTestRule.waitForIdle()
  }
}
