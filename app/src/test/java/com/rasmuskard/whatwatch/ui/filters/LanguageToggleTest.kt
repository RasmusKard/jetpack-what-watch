package com.rasmuskard.whatwatch.ui.filters

import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
class LanguageToggleTest : FiltersScreenHarness() {
  @Before
  fun startAppCompatActivity() {
    // From API 33, AppCompat reaches the system's LocaleManager through a live AppCompat activity.
    Robolectric.buildActivity(AppCompatActivity::class.java).setup()
  }

  @Test
  fun `switches the app to Estonian in 7 presses`() {
    showScreen()

    press(listOf(Key.DirectionLeft) + List(5) { Key.DirectionDown })
    composeTestRule.onNodeWithText("Eesti keel").assertIsFocused()
    press(listOf(Key.DirectionCenter))

    assertEquals("et", AppCompatDelegate.getApplicationLocales().toLanguageTags())
  }

  @Test
  fun `returns from the toggle to the genres in 1 press`() {
    showScreen()
    press(listOf(Key.DirectionLeft) + List(5) { Key.DirectionDown })

    press(listOf(Key.DirectionUp))

    composeTestRule.onNodeWithText("Any genre").assertIsFocused()
  }

  @Test
  @Config(qualifiers = "+et")
  fun `shows the filters in Estonian and switches back to English in 7 presses`() {
    showScreen()

    composeTestRule.onNodeWithText("Veereta").assertIsDisplayed()
    composeTestRule.onNodeWithText("Hinne").assertIsDisplayed()
    composeTestRule.onNodeWithText("5,0 või rohkem").assertIsDisplayed()
    composeTestRule.onNodeWithText("Kõik žanrid").assertIsDisplayed()

    press(listOf(Key.DirectionLeft) + List(5) { Key.DirectionDown })
    composeTestRule.onNodeWithText("English").assertIsFocused()
    press(listOf(Key.DirectionCenter))

    assertEquals("en", AppCompatDelegate.getApplicationLocales().toLanguageTags())
  }
}
