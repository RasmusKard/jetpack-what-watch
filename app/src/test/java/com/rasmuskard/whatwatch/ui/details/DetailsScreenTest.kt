package com.rasmuskard.whatwatch.ui.details

import android.content.Context
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.CatalogItem
import com.rasmuskard.whatwatch.data.ItemId
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DetailsScreenTest {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  private val item = CatalogItem(ItemId("1"), "Title 1", "https://example.com/1.jpg")
  private val back = string(R.string.back)

  @Test
  fun `shows the item title and focuses back`() {
    composeTestRule.setContent { DetailsScreen(DetailsUiState.Success(item), onBack = {}) }

    composeTestRule.onNodeWithText(item.title).assertIsDisplayed()
    composeTestRule.onNodeWithText(back).assertIsFocused()
  }

  @Test
  fun `select on back goes back`() {
    var wentBack = false
    composeTestRule.setContent {
      DetailsScreen(DetailsUiState.Success(item), onBack = { wentBack = true })
    }

    composeTestRule.onRoot().performKeyInput { pressKey(Key.DirectionCenter) }

    assertTrue(wentBack)
  }

  @Test
  fun `tells the user when the item is gone`() {
    composeTestRule.setContent { DetailsScreen(DetailsUiState.NotFound, onBack = {}) }

    composeTestRule.onNodeWithText(string(R.string.item_not_found)).assertIsDisplayed()
  }

  private fun string(id: Int): String =
      ApplicationProvider.getApplicationContext<Context>().getString(id)
}
