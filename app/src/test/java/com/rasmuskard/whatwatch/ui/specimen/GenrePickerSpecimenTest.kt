package com.rasmuskard.whatwatch.ui.specimen

import android.content.Context
import android.content.res.Configuration
import android.view.KeyEvent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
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
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.data.Genre
import com.rasmuskard.whatwatch.data.GenreChoice
import com.rasmuskard.whatwatch.ui.component.AppButton
import com.rasmuskard.whatwatch.ui.component.ChipGroup
import com.rasmuskard.whatwatch.ui.component.GenrePicker
import com.rasmuskard.whatwatch.ui.component.ToggleChip
import com.rasmuskard.whatwatch.ui.pressRemote
import com.rasmuskard.whatwatch.ui.shownName
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
  fun `excludes Western, the last genre, in at most 11 presses`() {
    showSpecimen()

    press(listOf(Key.DirectionCenter, Key.DirectionRight, Key.DirectionRight))
    press(List(6) { Key.DirectionDown })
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
  fun `names the included genres on one line`() {
    showPicker(mapOf(Genre.Drama to GenreChoice.Included, Genre.Comedy to GenreChoice.Included))

    assertTags("Comedy", "Drama")
    summary.assertDescription("Genres: Comedy and Drama included")
  }

  @Test
  fun `names the excluded genres struck through`() {
    showPicker(mapOf(Genre.Horror to GenreChoice.Excluded))

    assertTags("Horror")
    assertEquals(
        TextDecoration.LineThrough,
        tag("Horror").textLayout().layoutInput.style.textDecoration,
    )
    summary.assertDescription("Genres: Horror excluded")
  }

  @Test
  fun `names the included genres first, then the excluded ones on the line below`() {
    showPicker(
        mapOf(
            Genre.Horror to GenreChoice.Excluded,
            Genre.Drama to GenreChoice.Included,
            Genre.Comedy to GenreChoice.Included,
        ),
    )

    assertTags("Comedy", "Drama", "Horror")
    assertEquals(null, tag("Drama").textLayout().layoutInput.style.textDecoration)
    assertTrue(
        tag("Horror").getUnclippedBoundsInRoot().top >=
            tag("Drama").getUnclippedBoundsInRoot().bottom,
    )
    summary.assertDescription("Genres: Comedy and Drama included, Horror excluded")
  }

  @Test
  fun `names the genres that fit and counts the rest, but speaks them all`() {
    val included = listOf(Genre.Action, Genre.Comedy, Genre.Drama, Genre.Horror, Genre.War)
    showPicker(
        included.associateWith { GenreChoice.Included } + (Genre.Western to GenreChoice.Excluded),
        Modifier.width(NARROW_SUMMARY),
    )

    val shown = shownTexts()
    val more = shown[shown.indexOf("Western") - 1]
    val named = shown.takeWhile { it != more }
    assertEquals(included.take(named.size).map { it.shownName }, named)
    assertEquals("+${included.size - named.size}", more)
    assertTrue(named.isNotEmpty() && named.size < included.size)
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
    press(List(7) { Key.DirectionDown })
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
    chip("Biography").assertIsFocused()

    press(List(6) { Key.DirectionLeft })
    press(listOf(Key.DirectionDown, Key.DirectionLeft))
    chip("Comedy").assertIsFocused()
    press(List(6) { Key.DirectionRight })
    chip("Drama").assertIsFocused()
  }

  @Test
  fun `lines the genre chips up in columns of one width`() {
    showSpecimen()
    press(Key.DirectionCenter)

    val bounds = Genre.entries.map { chip(it.shownName).getUnclippedBoundsInRoot() }
    val columns = bounds.take(GENRE_COLUMNS).map { it.left }

    assertEquals(1, bounds.map { it.width }.distinct().size)
    assertEquals(Genre.entries.indices.map { columns[it % GENRE_COLUMNS] }, bounds.map { it.left })
  }

  @Test
  fun `down moves to the chip below in the same column and up moves back`() {
    showSpecimen()

    press(listOf(Key.DirectionCenter, Key.DirectionDown))
    chip("Comedy").assertIsFocused()
    press(listOf(Key.DirectionRight, Key.DirectionRight, Key.DirectionRight, Key.DirectionDown))
    chip("Game-Show").assertIsFocused()

    press(Key.DirectionUp)
    chip("Drama").assertIsFocused()
    press(listOf(Key.DirectionLeft, Key.DirectionLeft, Key.DirectionLeft, Key.DirectionUp))
    chip("Action").assertIsFocused()
  }

  @Test
  fun `down from a column with no chip in the last line reaches Done, and up comes back`() {
    showSpecimen()

    press(List(4) { if (it == 0) Key.DirectionCenter else Key.DirectionRight })
    press(List(5) { Key.DirectionDown })
    chip("Talk-Show").assertIsFocused()
    press(Key.DirectionDown)
    composeTestRule.onNodeWithText("Done").assertIsFocused()

    press(Key.DirectionUp)
    chip("Talk-Show").assertIsFocused()
  }

  @Test
  fun `up from the first line stays in the modal, and down from the last line reaches Done, then Clear`() {
    showSpecimen()

    press(listOf(Key.DirectionCenter, Key.DirectionUp))
    composeTestRule.onNodeWithText("Action").assertIsFocused()
    composeTestRule.onAllNodes(isDialog()).assertCountEquals(1)

    press(List(7) { Key.DirectionDown })
    composeTestRule.onNodeWithText("Done").assertIsFocused()
    press(Key.DirectionLeft)
    composeTestRule.onNodeWithText("Clear").assertIsFocused()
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
    (shownChips() + listOf("Genres", "Done", "Clear"))
        .filter { composeTestRule.onNodeWithText(it).isOutsideSafeArea() }
        .let { outside += it }

    assertEquals(emptyList<String>(), outside)
    assertTrue(shownChips().size > Genre.entries.size / 2)
  }

  @Test
  fun `reaches Done then Clear at text scale 1_2 in at most 8 downs and a left`() {
    setFontScale(LARGE_TEXT_SCALE)
    try {
      showSpecimen()

      press(Key.DirectionCenter)
      var downs = 0
      while (downs < ACTION_ROW_DOWNS && !isFocused("Done")) {
        press(Key.DirectionDown)
        downs++
      }

      composeTestRule.onNodeWithText("Done").assertIsFocused().assertIsDisplayed()
      press(Key.DirectionLeft)
      composeTestRule.onNodeWithText("Clear").assertIsFocused().assertIsDisplayed()
      press(listOf(Key.DirectionRight, Key.DirectionCenter))

      assertDialogClosed()
      summary.assertIsFocused()
    } finally {
      setFontScale(1f)
    }
  }

  @Test
  fun `a screen reader scrolls the chips to the hidden lines`() {
    showSpecimen()
    press(Key.DirectionCenter)
    val hidden = Genre.entries.map { it.shownName } - shownChips().toSet()
    val group =
        composeTestRule.onNode(
            hasAnyAncestor(isDialog()) and SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollBy),
        )

    group.performSemanticsAction(SemanticsActions.ScrollBy) {
      it(0f, group.fetchSemanticsNode().size.height.toFloat())
    }

    assertTrue(hidden.isNotEmpty())
    assertTrue(shownChips().containsAll(hidden))
    assertNoChipCut()
  }

  @Test
  fun `stops at line ends and leaves for Done from a gap column with the chips scrolled`() =
      withFontScale(LARGE_TEXT_SCALE) {
        showSpecimen()

        press(listOf(Key.DirectionCenter, Key.DirectionRight, Key.DirectionRight))
        press(List(6) { Key.DirectionDown })
        press(Key.DirectionRight)
        chip("Western").assertIsFocused()
        press(listOf(Key.DirectionLeft, Key.DirectionLeft, Key.DirectionLeft))
        chip("Thriller").assertIsFocused()
        press(listOf(Key.DirectionUp, Key.DirectionLeft))
        chip("Sci-Fi").assertIsFocused()
        press(List(3) { Key.DirectionRight })
        chip("Talk-Show").assertIsFocused()
        press(Key.DirectionRight)
        chip("Talk-Show").assertIsFocused()
        assertTrue("Action" !in shownChips())
        press(Key.DirectionDown)

        composeTestRule.onNodeWithText("Done").assertIsFocused()
      }

  @Test
  fun `reaches every chip showing only whole lines at text scale 1_0`() = assertReachesEveryChip(1f)

  @Test
  fun `reaches every chip showing only whole lines at text scale 1_2`() =
      assertReachesEveryChip(LARGE_TEXT_SCALE)

  @Test
  fun `reaches Western in at most 9 presses and Done in 1 more at text scale 1_0`() =
      assertReachesWesternThenDone(1f)

  @Test
  fun `reaches Western in at most 9 presses and Done in 1 more at text scale 1_2`() =
      assertReachesWesternThenDone(LARGE_TEXT_SCALE)

  private fun assertReachesEveryChip(fontScale: Float) =
      withFontScale(fontScale) {
        showSpecimen()
        press(Key.DirectionCenter)
        val top = chip(Genre.entries.first().shownName).getUnclippedBoundsInRoot().top
        val columns =
            Genre.entries.count { chip(it.shownName).getUnclippedBoundsInRoot().top == top }
        val walk =
            Genre.entries.indices.drop(1).map { index ->
              val line = index / columns
              when {
                index % columns == 0 -> Key.DirectionDown
                line % 2 == 0 -> Key.DirectionRight
                else -> Key.DirectionLeft
              }
            }

        assertNoChipCut()
        val reached =
            listOf(focusedChip()) +
                walk.map {
                  press(it)
                  assertNoChipCut()
                  focusedChip()
                }

        assertEquals(Genre.entries.map { it.shownName }.toSet(), reached.toSet())
      }

  private fun assertReachesWesternThenDone(fontScale: Float) =
      withFontScale(fontScale) {
        showSpecimen()

        press(List(3) { if (it == 0) Key.DirectionCenter else Key.DirectionRight })
        press(List(6) { Key.DirectionDown })
        assertNoChipCut()
        assertEquals("Western", focusedChip())
        press(Key.DirectionDown)

        composeTestRule.onNodeWithText("Done").assertIsFocused().assertIsDisplayed()
      }

  private fun assertNoChipCut() {
    val cut =
        Genre.entries
            .map { it.shownName }
            .filter { name ->
              val node = chip(name).fetchSemanticsNode()
              val shown = node.boundsInRoot
              !shown.isEmpty &&
                  (shown.width < node.size.width - 1 || shown.height < node.size.height - 1)
            }
    assertEquals(emptyList<String>(), cut)
  }

  private fun focusedChip(): String {
    val focused =
        composeTestRule
            .onNode(
                hasAnyAncestor(isDialog()) and
                    SemanticsMatcher.expectValue(SemanticsProperties.Focused, true),
            )
            .assertIsDisplayed()
    return focused.fetchSemanticsNode().config[SemanticsProperties.Text].single().text
  }

  private fun shownChips() =
      Genre.entries
          .map { it.shownName }
          .filter { !chip(it).fetchSemanticsNode().boundsInRoot.isEmpty }

  private fun withFontScale(scale: Float, test: () -> Unit) {
    setFontScale(scale)
    try {
      test()
    } finally {
      setFontScale(1f)
    }
  }

  private fun isFocused(text: String) =
      composeTestRule
          .onAllNodes(
              hasText(text) and SemanticsMatcher.expectValue(SemanticsProperties.Focused, true),
          )
          .fetchSemanticsNodes()
          .isNotEmpty()

  /**
   * The dialog's own window takes its density from the resources, not from the composition, so a
   * [androidx.compose.ui.test.DeviceConfigurationOverride] would not reach it.
   */
  private fun setFontScale(scale: Float) {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val config = Configuration(context.resources.configuration).apply { fontScale = scale }
    context.resources.updateConfiguration(config, context.resources.displayMetrics)
  }

  private fun showSpecimen() {
    composeTestRule.setContent { AppTheme { GenrePickerSpecimen() } }
  }

  private fun showPicker(choices: Map<Genre, GenreChoice>, modifier: Modifier = Modifier) {
    composeTestRule.setContent {
      AppTheme {
        GenrePicker(Genre.entries, choices, onChoiceChange = { _, _ -> }, onClear = {}, modifier)
      }
    }
  }

  private fun tag(name: String) = composeTestRule.onNodeWithText(name, useUnmergedTree = true)

  private fun press(key: Key) = press(listOf(key))

  private fun press(keys: List<Key>) = keys.forEach { composeTestRule.pressRemote(it) }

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
    assertEquals(texts.toList(), shownTexts())
  }

  private fun shownTexts() =
      composeTestRule
          .onAllNodes(
              SemanticsMatcher.keyIsDefined(SemanticsProperties.Text),
              useUnmergedTree = true,
          )
          .fetchSemanticsNodes()
          .flatMap { node -> node.config[SemanticsProperties.Text].map { it.text } }
}

private const val GENRE_COLUMNS = 4
private const val LARGE_TEXT_SCALE = 1.2f
private const val ACTION_ROW_DOWNS = 8
private val NARROW_SUMMARY = 260.dp

private fun SemanticsNodeInteraction.assertDescription(spoken: String): SemanticsNodeInteraction =
    assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf(spoken)))

private fun SemanticsNodeInteraction.assertChoice(spoken: String): SemanticsNodeInteraction =
    assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, spoken))
