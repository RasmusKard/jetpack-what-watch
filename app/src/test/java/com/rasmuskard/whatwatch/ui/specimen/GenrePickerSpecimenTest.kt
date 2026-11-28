package com.rasmuskard.whatwatch.ui.specimen

import android.view.KeyEvent
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.ui.component.AppButton
import com.rasmuskard.whatwatch.ui.component.ChipGroup
import com.rasmuskard.whatwatch.ui.component.GenreChoice
import com.rasmuskard.whatwatch.ui.component.GenrePicker
import com.rasmuskard.whatwatch.ui.component.ToggleChip
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GenrePickerSpecimenTest {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  private val summary
    get() = composeTestRule.onNode(hasContentDescription("Genres: ", substring = true))

  @Test
  fun `includes Animation in at most 5 presses`() {
    showSpecimen()

    press(listOf(Key.DirectionCenter, Key.DirectionRight, Key.DirectionRight, Key.DirectionCenter))
    pressBack()

    assertDialogClosed()
    summary.assertIsFocused().assertDescription("Genres: Animation included")
    composeTestRule.onNodeWithText("Animation", useUnmergedTree = true).assertIsDisplayed()
  }

  @Test
  fun `excludes Western, the last genre, in at most 8 presses`() {
    showSpecimen()

    press(listOf(Key.DirectionCenter, Key.DirectionRight))
    press(List(5) { Key.DirectionDown })
    press(listOf(Key.DirectionCenter, Key.DirectionCenter))

    chip("Western").assertIsFocused().assertChoice("Excluded")
  }

  @Test
  fun `reads Any genre when nothing is chosen`() {
    showPicker(emptyMap())

    composeTestRule.onNodeWithText("Any genre", useUnmergedTree = true).assertIsDisplayed()
    summary.assertDescription("Genres: Any genre")
  }

  @Test
  fun `names the included genres in one tag`() {
    showPicker(mapOf("Drama" to GenreChoice.Included, "Comedy" to GenreChoice.Included))

    assertTags("Comedy · Drama")
    summary.assertDescription("Genres: Comedy and Drama included")
  }

  @Test
  fun `names the excluded genres in one tag`() {
    showPicker(mapOf("Horror" to GenreChoice.Excluded))

    assertTags("Horror")
    summary.assertDescription("Genres: Horror excluded")
  }

  @Test
  fun `names the included genres first, then the excluded ones`() {
    showPicker(
        mapOf(
            "Horror" to GenreChoice.Excluded,
            "Drama" to GenreChoice.Included,
            "Comedy" to GenreChoice.Included,
        ),
    )

    assertTags("Comedy · Drama", "Horror")
    summary.assertDescription("Genres: Comedy and Drama included, Horror excluded")
  }

  @Test
  fun `names three genres of a side and counts the rest, but speaks them all`() {
    showPicker(
        listOf("Action", "Comedy", "Drama", "Horror", "War").associateWith {
          GenreChoice.Included
        } + ("Western" to GenreChoice.Excluded),
    )

    assertTags("Action · Comedy · Drama +2", "Western")
    summary.assertDescription(
        "Genres: Action, Comedy, Drama, Horror, and War included, Western excluded",
    )
  }

  @Test
  fun `arrows on the closed summary move focus to the buttons and change nothing`() {
    showSpecimen()

    press(Key.DirectionLeft)
    summary.assertIsFocused()
    press(Key.DirectionRight)
    summary.assertIsFocused()
    press(Key.DirectionUp)
    composeTestRule.onNodeWithText("Button above").assertIsFocused()
    press(listOf(Key.DirectionDown, Key.DirectionDown))
    composeTestRule.onNodeWithText("Button below").assertIsFocused()

    assertDialogClosed()
    summary.assertDescription("Genres: Any genre")
  }

  @Test
  fun `Done closes the modal and returns focus to the summary`() {
    showSpecimen()

    press(listOf(Key.DirectionCenter, Key.DirectionCenter))
    press(List(6) { Key.DirectionDown })
    composeTestRule.onNodeWithText("Done").assertIsFocused()
    press(Key.DirectionCenter)

    assertDialogClosed()
    summary.assertIsFocused().assertDescription("Genres: Action included")
  }

  @Test
  fun `back closes the modal, keeps the change and returns focus to the summary`() {
    showSpecimen()

    press(listOf(Key.DirectionCenter, Key.DirectionCenter))
    pressBack()

    assertDialogClosed()
    summary.assertIsFocused().assertDescription("Genres: Action included")
    composeTestRule.onNodeWithText("Button above").assertIsDisplayed()
  }

  @Test
  fun `left and right stop at the ends of a line of chips`() {
    showSpecimen()

    press(listOf(Key.DirectionCenter, Key.DirectionLeft))
    chip("Action").assertIsFocused()
    press(List(6) { Key.DirectionRight })
    chip("Comedy").assertIsFocused()

    press(List(6) { Key.DirectionLeft })
    press(listOf(Key.DirectionDown, Key.DirectionLeft))
    chip("Crime").assertIsFocused()
    press(List(6) { Key.DirectionRight })
    chip("Fantasy").assertIsFocused()
  }

  @Test
  fun `lines the genre chips up in columns of one width`() {
    showSpecimen()
    press(Key.DirectionCenter)

    val bounds = SampleGenres.map { chip(it).getUnclippedBoundsInRoot() }
    val columns = bounds.take(GENRE_COLUMNS).map { it.left }

    assertEquals(1, bounds.map { it.width }.distinct().size)
    assertEquals(SampleGenres.indices.map { columns[it % GENRE_COLUMNS] }, bounds.map { it.left })
  }

  @Test
  fun `down moves to the chip below in the same column and up moves back`() {
    showSpecimen()

    press(listOf(Key.DirectionCenter, Key.DirectionDown))
    chip("Crime").assertIsFocused()
    press(listOf(Key.DirectionRight, Key.DirectionRight, Key.DirectionRight, Key.DirectionDown))
    chip("Horror").assertIsFocused()

    press(Key.DirectionUp)
    chip("Family").assertIsFocused()
    press(listOf(Key.DirectionLeft, Key.DirectionLeft, Key.DirectionLeft, Key.DirectionUp))
    chip("Action").assertIsFocused()
  }

  @Test
  fun `down from a column with no chip in the last line reaches Done, and up comes back`() {
    showSpecimen()

    press(listOf(Key.DirectionCenter, Key.DirectionRight, Key.DirectionRight))
    press(List(4) { Key.DirectionDown })
    chip("Sport").assertIsFocused()
    press(Key.DirectionDown)
    composeTestRule.onNodeWithText("Done").assertIsFocused()

    press(Key.DirectionUp)
    chip("Sport").assertIsFocused()
  }

  @Test
  fun `up from the first line stays in the modal and down from the last line reaches Done`() {
    showSpecimen()

    press(listOf(Key.DirectionCenter, Key.DirectionUp))
    composeTestRule.onNodeWithText("Action").assertIsFocused()
    composeTestRule.onAllNodes(isDialog()).assertCountEquals(1)

    press(List(6) { Key.DirectionDown })
    composeTestRule.onNodeWithText("Done").assertIsFocused()
  }

  @Test
  fun `coming back to a chip group focuses the chip that had focus last`() {
    composeTestRule.setContent {
      AppTheme {
        Column {
          val above = remember { FocusRequester() }
          LaunchedEffect(Unit) { above.requestFocus() }
          AppButton("Above", onClick = {}, Modifier.focusRequester(above))
          ChipGroup {
            ToggleChip("First", selected = false, onClick = {})
            ToggleChip("Second", selected = false, onClick = {})
          }
        }
      }
    }

    press(listOf(Key.DirectionDown, Key.DirectionRight, Key.DirectionUp))
    composeTestRule.onNodeWithText("Above").assertIsFocused()
    press(Key.DirectionDown)

    composeTestRule.onNodeWithText("Second").assertIsFocused()
  }

  @Test
  fun `lays out the summary and the open modal inside the safe area`() {
    showSpecimen()
    val outside = mutableListOf<String>()
    if (summary.isOutsideSafeArea()) outside += "summary"

    press(Key.DirectionCenter)
    (SampleGenres + listOf("Genres", "Done"))
        .filter { composeTestRule.onNodeWithText(it).isOutsideSafeArea() }
        .let { outside += it }

    assertEquals(emptyList<String>(), outside)
  }

  private fun showSpecimen() {
    composeTestRule.setContent { AppTheme { GenrePickerSpecimen() } }
  }

  private fun showPicker(choices: Map<String, GenreChoice>) {
    composeTestRule.setContent {
      AppTheme { GenrePicker(SampleGenres, choices, onChoiceChange = { _, _ -> }) }
    }
  }

  private fun press(key: Key) = press(listOf(key))

  private fun press(keys: List<Key>) {
    keys.forEach { key ->
      val dialogOpen = composeTestRule.onAllNodes(isDialog()).fetchSemanticsNodes().isNotEmpty()
      val target = if (dialogOpen) composeTestRule.onNode(isDialog()) else composeTestRule.onRoot()
      target.performKeyInput { pressKey(key) }
    }
  }

  private fun pressBack() {
    val dialog = ShadowDialog.getLatestDialog()
    dialog.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK))
    dialog.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK))
    composeTestRule.waitForIdle()
  }

  private fun chip(name: String) =
      composeTestRule.onNode(hasText(name) and hasAnyAncestor(isDialog()))

  private fun assertDialogClosed() {
    composeTestRule.onAllNodes(isDialog()).assertCountEquals(0)
  }

  private fun assertTags(vararg texts: String) {
    val shown =
        composeTestRule
            .onAllNodes(
                SemanticsMatcher.keyIsDefined(SemanticsProperties.Text),
                useUnmergedTree = true,
            )
            .fetchSemanticsNodes()
            .flatMap { node -> node.config[SemanticsProperties.Text].map { it.text } }
    assertEquals(texts.toList(), shown)
  }
}

private const val GENRE_COLUMNS = 5

private fun SemanticsNodeInteraction.assertDescription(spoken: String): SemanticsNodeInteraction =
    assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf(spoken)))

private fun SemanticsNodeInteraction.assertChoice(spoken: String): SemanticsNodeInteraction =
    assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, spoken))
