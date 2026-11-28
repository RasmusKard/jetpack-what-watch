package com.rasmuskard.whatwatch.ui.specimen

import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.TextUnit
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import com.rasmuskard.whatwatch.ui.theme.AppTypography
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TitleTextSpecimenTest {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  @Test
  fun `shows each sample's name, facts, genres, plot and IMDb id, leaving out what is missing`() {
    show()

    val shown = eachSample { readTexts().drop(SAMPLES.size) }
    assertEquals(SAMPLES.map { it.lines }, shown)
  }

  @Test
  fun `sets a short name in displayLarge, a usual one in displayMedium and a long one in displaySmall`() {
    show()

    val sizes = eachSample {
      composeTestRule.onNodeWithText(it.lines.first()).textLayout().layoutInput.style.fontSize
    }
    assertEquals(
        listOf<TextUnit>(
            AppTypography.displayLarge.fontSize,
            AppTypography.displayMedium.fontSize,
            AppTypography.displaySmall.fontSize,
        ),
        sizes.take(3),
    )
  }

  @Test
  fun `fits every sample whole inside the safe area at font scale 1`() {
    assertEverySampleFits(1f)
  }

  @Test
  fun `fits every sample whole inside the safe area at font scale 1_2`() {
    assertEverySampleFits(1.2f)
  }

  private fun assertEverySampleFits(fontScale: Float) {
    show(fontScale)

    val misfits = eachSample { sample ->
      (SAMPLES.map { it.button } + sample.lines).filter {
        val node = composeTestRule.onNodeWithText(it, useUnmergedTree = true)
        node.isOutsideSafeArea() || node.isCutByItsBox()
      }
    }
    assertEquals(emptyList<String>(), misfits.flatten())
  }

  private fun show(fontScale: Float = 1f) {
    composeTestRule.setContent {
      DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
        AppTheme { TitleTextSpecimen() }
      }
    }
  }

  private fun <T> eachSample(read: (Sample) -> T): List<T> = SAMPLES.mapIndexed { index, sample ->
    composeTestRule.onRoot().performKeyInput {
      if (index > 0) pressKey(Key.DirectionRight)
      pressKey(Key.DirectionCenter)
    }
    read(sample)
  }

  private fun readTexts(): List<String> =
      composeTestRule
          .onAllNodes(
              SemanticsMatcher.keyIsDefined(SemanticsProperties.Text),
              useUnmergedTree = true,
          )
          .fetchSemanticsNodes()
          .map { node -> node.config[SemanticsProperties.Text].joinToString { it.text } }

  private fun SemanticsNodeInteraction.textLayout(): TextLayoutResult {
    val results = mutableListOf<TextLayoutResult>()
    fetchSemanticsNode()
        .config
        .getOrNull(SemanticsActions.GetTextLayoutResult)
        ?.action
        ?.invoke(results)
    return results.single()
  }

  private fun SemanticsNodeInteraction.isCutByItsBox(): Boolean {
    val layout = textLayout()
    return layout.size.height < layout.multiParagraph.height
  }

  private class Sample(val button: String, val lines: List<String>)

  private companion object {
    val SAMPLES =
        listOf(
            Sample(
                "Short name",
                listOf(
                    "Amazon Quest",
                    "1949 movie, 75 min. Rated 6.0 from 52 votes.",
                    "Action, Adventure, Drama",
                    "Thomas Dekker is a diamond cutter attempting to reclaim his right to a portion " +
                        "of a rubber empire in the early part of the twentieth century. Tom travels " +
                        "to Brazil to uncover the fate of his father and along the way meets " +
                        "Teresa, a local girl who offers to be his guide in the jungle. Eventually, " +
                        "they encounter three armed men who take them to Lobato, a bandit who knew " +
                        "his father. Once convinced that Tom is his friend's son, Lobato tells him " +
                        "a lengthy story which culminates with his meeting Tom's father, who " +
                        "rescued him from drowning. With the help of \"flashbacks\" from an obscure South " +
                        "American feature, Tom learns what really became of his father.",
                    "IMDb tt0041116",
                ),
            ),
            Sample(
                "Usual name",
                listOf(
                    "The Shawshank Redemption",
                    "1994 movie, 142 min. Rated 9.3 from 3,100,000 votes.",
                    "Drama",
                    "A banker sentenced to life for a murder he says he did not commit befriends " +
                        "a fellow prisoner over two decades.",
                    "IMDb tt0111161",
                ),
            ),
            Sample(
                "Long name",
                listOf(
                    "Dr. Strangelove or: How I Learned to Stop Worrying and Love the Bomb",
                    "1964 movie, 95 min. Rated 8.4 from 550,000 votes.",
                    "Comedy, War",
                    "A general who has lost his mind orders a nuclear strike on the Soviet Union, " +
                        "and the President, his advisers and a British officer try to call the " +
                        "bombers back before the world ends.",
                    "IMDb tt0057012",
                ),
            ),
            Sample(
                "Missing fields",
                listOf(
                    "Severnyy sfinks",
                    "2003 TV series. Rated 7.7 from 11 votes.",
                    "IMDb tt1743283",
                ),
            ),
        )
  }
}
