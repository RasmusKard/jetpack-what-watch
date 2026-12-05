package com.rasmuskard.whatwatch.ui.filters

import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.isDialog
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
class SettingsTest : FiltersScreenHarness() {
  @Before
  fun startAppCompatActivity() {
    // From API 33, AppCompat reaches the system's LocaleManager through a live AppCompat activity.
    Robolectric.buildActivity(AppCompatActivity::class.java).setup()
  }

  @Test
  fun `switches the app to Estonian in 4 presses`() {
    showScreen()

    press(listOf(Key.DirectionUp))
    composeTestRule.onNodeWithContentDescription("Settings").assertIsFocused()
    press(listOf(Key.DirectionCenter))
    composeTestRule.onNodeWithText("Language").assertIsDisplayed()
    composeTestRule.onNodeWithText("English").assertIsFocused().assertIsSelected()
    composeTestRule.onNodeWithText("Eesti keel").assertIsNotSelected()
    press(listOf(Key.DirectionDown, Key.DirectionCenter))

    assertEquals("et", AppCompatDelegate.getApplicationLocales().toLanguageTags())
  }

  @Test
  fun `offers the languages as radio buttons`() {
    showScreen()
    press(listOf(Key.DirectionUp, Key.DirectionCenter))

    val radio = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)
    composeTestRule.onNodeWithText("English").assert(radio)
    composeTestRule.onNodeWithText("Eesti keel").assert(radio)
  }

  @Test
  fun `closes with Back and returns focus to the cog`() {
    showScreen()
    press(listOf(Key.DirectionUp, Key.DirectionCenter))

    press(listOf(Key.Back))

    composeTestRule.onNode(isDialog()).assertDoesNotExist()
    composeTestRule.onNodeWithContentDescription("Settings").assertIsFocused()
  }

  @Test
  fun `returns from the cog to Roll in 1 press`() {
    showScreen()
    press(listOf(Key.DirectionUp))

    press(listOf(Key.DirectionDown))

    composeTestRule.onNodeWithText("Roll").assertIsFocused()
  }

  @Test
  @Config(qualifiers = "+et")
  fun `shows the filters in Estonian and switches back to English in 4 presses`() {
    showScreen()

    composeTestRule.onNodeWithText("Soovita").assertIsDisplayed()
    composeTestRule.onNodeWithText("Reiting").assertIsDisplayed()
    composeTestRule.onNodeWithContentDescription("Reiting, alates 7,0").assertIsDisplayed()
    composeTestRule.onNodeWithText("Kõik žanrid").assertIsDisplayed()

    press(listOf(Key.DirectionUp))
    composeTestRule.onNodeWithContentDescription("Seaded").assertIsFocused()
    press(listOf(Key.DirectionCenter))
    composeTestRule.onNodeWithText("Eesti keel").assertIsFocused().assertIsSelected()
    press(listOf(Key.DirectionUp, Key.DirectionCenter))

    assertEquals("en", AppCompatDelegate.getApplicationLocales().toLanguageTags())
  }
}
