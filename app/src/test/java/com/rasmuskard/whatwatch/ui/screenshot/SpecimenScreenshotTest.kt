package com.rasmuskard.whatwatch.ui.screenshot

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil3.asImage
import com.rasmuskard.whatwatch.FakeImageLoaderRule
import com.rasmuskard.whatwatch.ui.pressRemote
import com.rasmuskard.whatwatch.ui.specimen.BoardNotes
import com.rasmuskard.whatwatch.ui.specimen.ComponentSpecimen
import com.rasmuskard.whatwatch.ui.specimen.GenrePickerSpecimen
import com.rasmuskard.whatwatch.ui.specimen.IconSpecimen
import com.rasmuskard.whatwatch.ui.specimen.LongNotes
import com.rasmuskard.whatwatch.ui.specimen.PosterSpecimen
import com.rasmuskard.whatwatch.ui.specimen.PresetNameSpecimen
import com.rasmuskard.whatwatch.ui.specimen.RangeControlSpecimen
import com.rasmuskard.whatwatch.ui.specimen.ThemeSpecimen
import com.rasmuskard.whatwatch.ui.specimen.TitleTextSpecimen
import com.rasmuskard.whatwatch.ui.specimen.VotesWheelSpecimen
import com.rasmuskard.whatwatch.ui.specimen.WhatsNewSpecimen
import com.rasmuskard.whatwatch.ui.specimen.version
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SpecimenScreenshotTest {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  @get:Rule
  val imageLoaderRule =
      FakeImageLoaderRule(fails = { it.toString().endsWith(MISSING_ASSET) }, image = ::asset)

  @Test fun theme() = shoot("specimen/theme") { ThemeSpecimen() }

  @Test fun component() = shoot("specimen/component") { ComponentSpecimen() }

  @Test fun `title text, short`() = shoot("specimen/title-text") { TitleTextSpecimen() }

  @Test fun `title text, usual`() = titleText(steps = 1, "The Shawshank Redemption", "usual")

  @Test
  fun `title text, long`() =
      titleText(
          steps = 2,
          "Dr. Strangelove or: How I Learned to Stop Worrying and Love the Bomb",
          "long",
      )

  @Test
  fun `title text, missing fields`() = titleText(steps = 3, "Severnyy sfinks", "missing-fields")

  @Test fun poster() = shoot("specimen/poster") { PosterSpecimen() }

  @Test fun `genre picker`() = shoot("specimen/genre-picker") { GenrePickerSpecimen() }

  @Test
  fun `genre picker dialog`() =
      shoot("specimen/genre-picker-dialog", listOf(Key.DirectionCenter)) { GenrePickerSpecimen() }

  @Test fun `votes wheel`() = shoot("specimen/votes-wheel") { VotesWheelSpecimen() }

  @Test
  fun `votes wheel open`() =
      shoot("specimen/votes-wheel-open", listOf(Key.DirectionCenter)) { VotesWheelSpecimen() }

  @Test fun `range control`() = shoot("specimen/range-control") { RangeControlSpecimen() }

  @Test
  fun `range control wheels`() =
      shoot("specimen/range-control-wheels", listOf(Key.DirectionCenter)) { RangeControlSpecimen() }

  @Test fun icon() = shoot("specimen/icon") { IconSpecimen() }

  @Test fun `preset name`() = shoot("specimen/preset-name") { PresetNameSpecimen() }

  @Test
  fun `what's new`() =
      shoot("specimen/whats-new") { WhatsNewSpecimen(BoardNotes, version("0.3.0")) }

  @Test
  fun `what's new dialog`() =
      shoot("specimen/whats-new-dialog", listOf(Key.DirectionUp, Key.DirectionCenter)) {
        WhatsNewSpecimen(BoardNotes, version("0.3.0"))
      }

  @Test
  fun `long what's new dialog`() =
      shoot("specimen/long-whats-new-dialog", listOf(Key.DirectionUp, Key.DirectionCenter)) {
        WhatsNewSpecimen(LongNotes, version("0.1.0"))
      }

  private fun titleText(steps: Int, name: String, state: String) {
    composeTestRule.setContent { AppTheme { TitleTextSpecimen() } }
    repeat(steps) { composeTestRule.pressRemote(Key.DirectionDown) }
    composeTestRule.onNodeWithText(name).assertIsDisplayed()

    composeTestRule.saveScreenshot("specimen/title-text-$state")
  }

  /**  */
  private fun shoot(name: String, keys: List<Key> = emptyList(), specimen: @Composable () -> Unit) {
    composeTestRule.setContent { AppTheme { specimen() } }
    composeTestRule.waitForIdle()
    keys.forEach { composeTestRule.pressRemote(it) }
    if (Key.DirectionCenter in keys) composeTestRule.onNode(isDialog()).assertExists()

    composeTestRule.saveScreenshot(name)
  }
}

private const val ASSET_PREFIX = "file:///android_asset/"
private const val MISSING_ASSET = "missing_poster.jpg"

private fun asset(data: Any) =
    ApplicationProvider.getApplicationContext<Context>()
        .assets
        .open(data.toString().removePrefix(ASSET_PREFIX))
        .use { BitmapFactory.decodeStream(it).asImage() }
