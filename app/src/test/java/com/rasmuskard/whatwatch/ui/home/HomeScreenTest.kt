package com.rasmuskard.whatwatch.ui.home

import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.FakeImageLoaderRule
import com.rasmuskard.whatwatch.data.CatalogItem
import com.rasmuskard.whatwatch.data.ItemId
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeScreenTest {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  @get:Rule val imageLoaderRule = FakeImageLoaderRule()

  private val items =
      List(3) { CatalogItem(ItemId("$it"), "Title $it", "https://example.com/$it.jpg") }

  @Test
  fun `shows a card for each item`() {
    composeTestRule.setContent { HomeScreen(HomeUiState.Success(items), onItemClick = {}) }

    items.forEach { composeTestRule.onNodeWithText(it.title).assertIsDisplayed() }
  }

  @Test
  fun `requests the artwork of each card`() {
    composeTestRule.setContent { HomeScreen(HomeUiState.Success(items), onItemClick = {}) }

    composeTestRule.waitUntil { imageLoaderRule.requestedData.size == items.size }
    assertEquals(items.map { it.imageUrl }.toSet(), imageLoaderRule.requestedData.toSet())
  }

  @Test
  fun `focuses the first card`() {
    composeTestRule.setContent { HomeScreen(HomeUiState.Success(items), onItemClick = {}) }

    composeTestRule.onNodeWithText("Title 0").assertIsFocused()
  }

  @Test
  fun `select opens the focused card`() {
    var opened: ItemId? = null
    composeTestRule.setContent {
      HomeScreen(HomeUiState.Success(items), onItemClick = { opened = it })
    }

    pressKeys(listOf(Key.DirectionRight, Key.DirectionCenter))

    assertEquals(ItemId("1"), opened)
  }

  @Test
  fun `restores focus to the last focused card`() {
    val restorationTester = StateRestorationTester(composeTestRule)
    restorationTester.setContent { HomeScreen(HomeUiState.Success(items), onItemClick = {}) }
    pressKeys(listOf(Key.DirectionRight, Key.DirectionRight))

    restorationTester.emulateSavedInstanceStateRestore()

    composeTestRule.onNodeWithText("Title 2").assertIsFocused()
  }

  private fun pressKeys(keys: List<Key>) {
    composeTestRule.onRoot().performKeyInput { keys.forEach { pressKey(it) } }
  }
}
