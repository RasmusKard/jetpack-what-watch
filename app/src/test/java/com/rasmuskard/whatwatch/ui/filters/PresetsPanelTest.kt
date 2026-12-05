package com.rasmuskard.whatwatch.ui.filters

import android.view.KeyEvent as NativeKeyEvent
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.data.ApiResult
import com.rasmuskard.whatwatch.data.Bounds
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.Genre
import com.rasmuskard.whatwatch.data.GenreChoice
import com.rasmuskard.whatwatch.ui.assertFocusRingWhole
import com.rasmuskard.whatwatch.ui.component.focusReach
import com.rasmuskard.whatwatch.ui.holdRemote
import com.rasmuskard.whatwatch.ui.screenPixels
import com.rasmuskard.whatwatch.ui.specimen.textLayout
import com.rasmuskard.whatwatch.ui.theme.AppColorScheme
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PresetsPanelTest : FiltersScreenHarness() {
  private val drama = Filters.Default.withGenre(Genre.Drama, GenreChoice.Included)
  private val horror = Filters.Default.withGenre(Genre.Horror, GenreChoice.Included)
  private val comedy = Filters.Default.withGenre(Genre.Comedy, GenreChoice.Included)

  @Test
  fun `loads the first preset from Roll in 2 presses`() {
    savePresets(drama, horror)
    showScreen()

    press(listOf(Key.DirectionDown, Key.DirectionCenter))

    composeTestRule.onNode(isFocused()).assertTextEquals("Drama")
    composeTestRule.onNodeWithContentDescription("Genres: Drama included").assertIsDisplayed()
    assertEquals(drama, viewModel.uiState.value.filters)
  }

  @Test
  fun `fills the preset that holds the current filters, as Save as preset is disabled`() {
    val votes = listOf(20_000, 50_000).map { Filters.Default.copy(minVotes = it) }
    savePresets(*votes.toTypedArray())
    viewModel.update(votes[1])
    showScreen()
    val pixels = composeTestRule.screenPixels()

    assertEquals(
        listOf(AppColorScheme.background, AppColorScheme.secondaryContainer).map { it.toArgb() },
        listOf("Votes 20K+", "Votes 50K+").map { fillOf(it, pixels) },
    )
    composeTestRule.onNodeWithText("Save as preset").assertIsNotEnabled()
  }

  @Test
  fun `deletes a preset by holding OK on it and choosing Delete preset, in 3 presses from Roll`() {
    savePresets(drama, horror)
    showScreen()

    press(listOf(Key.DirectionDown))
    composeTestRule.holdRemote(Key.DirectionCenter)
    composeTestRule.onNodeWithText("Delete preset").assertIsFocused()
    press(listOf(Key.DirectionCenter))

    composeTestRule.onNodeWithText("Delete preset").assertDoesNotExist()
    composeTestRule.onNodeWithText("Drama").assertDoesNotExist()
    composeTestRule.onNodeWithText("Horror").assertIsFocused()
    assertEquals(listOf(horror), store.presets().map { it.filters })
  }

  @Test
  fun `after deleting a preset in the middle of the row, focus lands on the one after it`() {
    savePresets(drama, horror, comedy)
    showScreen()

    press(listOf(Key.DirectionDown, Key.DirectionRight))
    deleteFocusedPreset()

    composeTestRule.onNodeWithText("Horror").assertDoesNotExist()
    composeTestRule.onNodeWithText("Comedy").assertIsFocused()
  }

  @Test
  fun `after deleting the last preset in the row, focus lands on the one before it`() {
    savePresets(drama, horror, comedy)
    showScreen()

    press(listOf(Key.DirectionDown, Key.DirectionRight, Key.DirectionRight))
    deleteFocusedPreset()

    composeTestRule.onNodeWithText("Comedy").assertDoesNotExist()
    composeTestRule.onNodeWithText("Horror").assertIsFocused()
  }

  @Test
  fun `after deleting the only preset, focus lands on Roll and the row says it is empty`() {
    savePresets(drama)
    showScreen()

    press(listOf(Key.DirectionDown))
    deleteFocusedPreset()

    composeTestRule.onNodeWithText("Roll").assertIsFocused()
    composeTestRule.onNodeWithText("No saved presets yet.").assertIsDisplayed()
    assertEquals(emptyList<Filters>(), store.presets().map { it.filters })
  }

  @Test
  fun `with no matches, after deleting the only preset, focus lands on Save as preset`() {
    savePresets(drama)
    viewModel.update(drama)
    showScreen()
    answerCount(ApiResult.Success(0))
    press(listOf(Key.DirectionDown, Key.DirectionRight))
    composeTestRule.onNode(isFocused()).assertTextEquals("Drama")

    deleteFocusedPreset()

    composeTestRule.onNodeWithText("Save as preset").assertIsFocused()
    composeTestRule.onNodeWithText("Roll").assertIsNotEnabled()
  }

  @Test
  fun `back from the preset menu deletes nothing and returns focus to the preset in 3 presses`() {
    savePresets(drama, horror)
    showScreen()

    press(listOf(Key.DirectionDown, Key.DirectionRight))
    composeTestRule.holdRemote(Key.DirectionCenter)
    press(listOf(Key.Back))

    composeTestRule.onNodeWithText("Delete preset").assertDoesNotExist()
    composeTestRule.onNodeWithText("Horror").assertIsFocused()
    assertEquals(listOf(drama, horror), store.presets().map { it.filters })
  }

  @Test
  fun `the release of the OK hold that opened the menu does not delete the preset`() {
    savePresets(drama)
    showScreen()
    press(listOf(Key.DirectionDown))
    composeTestRule.holdRemote(Key.DirectionCenter)

    val menu =
        checkNotNull(composeTestRule.onNode(isDialog()).fetchSemanticsNode().root) {
          "the open menu has no root to send keys to"
        }
    composeTestRule.runOnUiThread {
      val repeat =
          NativeKeyEvent(0, 0, NativeKeyEvent.ACTION_DOWN, NativeKeyEvent.KEYCODE_DPAD_CENTER, 3)
      menu.sendKeyEvent(KeyEvent(repeat))
      menu.sendKeyEvent(
          KeyEvent(NativeKeyEvent(NativeKeyEvent.ACTION_UP, NativeKeyEvent.KEYCODE_DPAD_CENTER)),
      )
    }

    composeTestRule.onNodeWithText("Delete preset").assertIsFocused()
    assertEquals(listOf(drama), store.presets().map { it.filters })
  }

  @Test
  fun `saves changed filters as a preset in 2 presses from Roll, and focus lands on it`() {
    val votes = Filters.Default.copy(minVotes = 50_000)
    viewModel.update(votes)
    showScreen()

    press(listOf(Key.DirectionDown))
    composeTestRule.onNodeWithText("Save as preset").assertIsFocused()
    press(listOf(Key.DirectionCenter))

    composeTestRule.onNodeWithText("50K+", substring = true).assertIsFocused()
    composeTestRule.onNodeWithText("Save as preset").assertIsNotEnabled()
    assertEquals(listOf(votes), store.presets().map { it.filters })
  }

  @Test
  fun `disables Save as preset at the default filters, and Down from Roll then stays on Roll`() {
    showScreen()

    composeTestRule.onNodeWithText("Save as preset").assertIsNotEnabled()
    press(listOf(Key.DirectionDown))
    composeTestRule.onNodeWithText("Roll").assertIsFocused()
  }

  @Test
  fun `moving down into the preset row lands on its first item, then on the item focused there last, in 1 press`() {
    savePresets(drama, horror, comedy)
    viewModel.update(Filters.Default.copy(minVotes = 50_000))
    showScreen()

    press(listOf(Key.DirectionDown))
    composeTestRule.onNodeWithText("Save as preset").assertIsFocused()
    press(listOf(Key.DirectionRight, Key.DirectionRight, Key.DirectionRight, Key.DirectionUp))
    composeTestRule.onNodeWithText("Save as preset").assertIsNotFocused()
    press(listOf(Key.DirectionDown))
    composeTestRule.onNodeWithText("Horror").assertIsFocused()
  }

  @Test
  fun `keeps focus in the preset row when Right or Left reaches its end, with Save and Reset disabled`() {
    savePresets(drama, horror)
    showScreen()

    press(listOf(Key.DirectionDown, Key.DirectionRight, Key.DirectionRight))
    composeTestRule.onNodeWithText("Horror").assertIsFocused()
    press(listOf(Key.DirectionLeft, Key.DirectionLeft))
    composeTestRule.onNodeWithText("Drama").assertIsFocused()
  }

  @Test
  fun `from Roll, loads the 8th of 9 presets in 11 presses`() {
    val years = 2001..2009
    savePresets(*years.map { Filters.Default.copy(years = Bounds(it, it)) }.toTypedArray())
    viewModel.update(drama)
    showScreen()

    press(listOf(Key.DirectionDown) + List(9) { Key.DirectionRight } + Key.DirectionCenter)

    assertEquals(Filters.Default.copy(years = Bounds(2008, 2008)), viewModel.uiState.value.filters)
    composeTestRule.onNode(isFocused()).assert(hasText("2008", substring = true))
  }

  @Test
  fun `heads the row with the preset count, and the focused preset's place in it`() {
    savePresets(drama, horror, comedy)
    showScreen()
    composeTestRule.onNodeWithText("Saved presets · 3").assertIsDisplayed()

    press(listOf(Key.DirectionDown, Key.DirectionRight))
    composeTestRule.onNodeWithText("Saved presets · 2 of 3").assertIsDisplayed()

    press(listOf(Key.DirectionUp))
    composeTestRule.onNodeWithText("Saved presets · 3").assertIsDisplayed()
  }

  @Test
  fun `starts the row at the left edge of its heading`() {
    showScreen()

    assertEquals(
        composeTestRule.onNodeWithText("Saved presets").getUnclippedBoundsInRoot().left,
        composeTestRule.onNodeWithText("Save as preset").getUnclippedBoundsInRoot().left,
    )
  }

  @Test
  fun `with 20 presets, keeps each focused item and its whole ring inside the safe area both ways`() {
    val years = 2001..2020
    savePresets(*years.map { Filters.Default.copy(years = Bounds(it, it)) }.toTypedArray())
    viewModel.update(drama)
    showScreen()
    val row = listOf("Save as preset", "Reset filters") + years.map { "$it" }

    press(listOf(Key.DirectionDown))
    assertRingInsideSafeArea(row.first())
    row.drop(1).forEach {
      press(listOf(Key.DirectionRight))
      assertRingInsideSafeArea(it)
    }
    row.reversed().drop(1).forEach {
      press(listOf(Key.DirectionLeft))
      assertRingInsideSafeArea(it)
    }
  }

  @Test
  fun `gives a preset's name at least 268 dp, and Save and Reset one line each, at text scale 1_0`() {
    assertPanelTextFits(fontScale = 1.0f)
  }

  @Test
  fun `gives a preset's name at least 268 dp, and Save and Reset one line each, at text scale 1_2`() {
    assertPanelTextFits(fontScale = 1.2f)
  }

  private fun assertPanelTextFits(fontScale: Float) {
    savePresets(drama)
    composeTestRule.setContent {
      DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
        AppTheme { FiltersRoute(onRoll = {}, viewModel = viewModel) }
      }
    }

    val nameWidth =
        composeTestRule
            .onNodeWithText("Drama", useUnmergedTree = true)
            .textLayout()
            .layoutInput
            .constraints
            .maxWidth
    val nameWidthDp = with(composeTestRule.density) { nameWidth.toDp() }
    assertTrue("name gets $nameWidthDp", nameWidthDp >= 268.dp)
    assertEquals(
        listOf(1, 1),
        listOf("Save as preset", "Reset filters").map {
          composeTestRule.onNodeWithText(it).textLayout().lineCount
        },
    )
  }

  private fun assertRingInsideSafeArea(text: String) {
    val bounds =
        composeTestRule
            .onNodeWithText(text, substring = true)
            .assertIsFocused()
            .getUnclippedBoundsInRoot()
    val reach = focusReach(bounds.right - bounds.left)
    assertTrue(
        "$text spans ${bounds.left}..${bounds.right} with a ${reach} ring",
        bounds.left - reach >= 48.dp && bounds.right + reach <= 912.dp,
    )
    composeTestRule.assertFocusRingWhole(composeTestRule.onNodeWithText(text, substring = true))
  }

  private fun deleteFocusedPreset() {
    composeTestRule.holdRemote(Key.DirectionCenter)
    press(listOf(Key.DirectionCenter))
  }

  private fun savePresets(vararg presets: Filters) {
    presets.forEach {
      viewModel.update(it)
      viewModel.savePreset()
    }
    viewModel.update(Filters.Default)
  }
}
