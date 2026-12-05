package com.rasmuskard.whatwatch.ui.filters

import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.onNodeWithContentDescription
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
  fun `switches the app to Estonian in 2 presses`() {
    showScreen()

    press(listOf(Key.DirectionUp))
    composeTestRule.onNodeWithText("Eesti keel").assertIsFocused()
    press(listOf(Key.DirectionCenter))

    assertEquals("et", AppCompatDelegate.getApplicationLocales().toLanguageTags())
  }

  @Test
  fun `returns from the toggle to Roll in 1 press`() {
    showScreen()
    press(listOf(Key.DirectionUp))

    press(listOf(Key.DirectionDown))

    composeTestRule.onNodeWithText("Roll").assertIsFocused()
  }

  @Test
  @Config(qualifiers = "+et")
  fun `shows the filters in Estonian and switches back to English in 2 presses`() {
    showScreen()

    composeTestRule.onNodeWithText("Soovita").assertIsDisplayed()
    composeTestRule.onNodeWithText("Reiting").assertIsDisplayed()
    composeTestRule.onNodeWithContentDescription("Reiting, alates 5,0").assertIsDisplayed()
    composeTestRule.onNodeWithText("Kõik žanrid").assertIsDisplayed()

    press(listOf(Key.DirectionUp))
    composeTestRule.onNodeWithText("English").assertIsFocused()
    press(listOf(Key.DirectionCenter))

    assertEquals("en", AppCompatDelegate.getApplicationLocales().toLanguageTags())
  }
}
