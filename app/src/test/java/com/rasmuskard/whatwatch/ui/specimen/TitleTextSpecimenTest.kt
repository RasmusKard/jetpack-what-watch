package com.rasmuskard.whatwatch.ui.specimen

import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.TextUnit
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import com.rasmuskard.whatwatch.ui.theme.AppTypography
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TitleTextSpecimenTest {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  @Test
  fun `shows each sample's type, name, facts, genres and plot, leaving out what is missing`() {
    show()

    val shown = eachSample { readTexts().filterNot { it in BUTTONS } }
    assertEquals(SAMPLES.map { it.lines + "Titles you rolled" }, shown)
  }

  @Test
  fun `reads each sample's facts to a screen reader as one sentence, then its genres`() {
    show()

    val spoken = eachSample { sample ->
      readSpoken().filterNot {
        it == "Poster of ${sample.lines[1]}" ||
            it == "Poster from TMDB" ||
            it.startsWith("Press ") ||
            it in BUTTONS
      }
    }
    assertEquals(SAMPLES.map { it.spoken }, spoken)
  }

  @Test
  fun `sets a name in displayMedium, and one over 30 characters in displaySmall`() {
    show()

    val sizes = eachSample {
      composeTestRule.onNodeWithText(it.lines[1]).textLayout().layoutInput.style.fontSize
    }
    assertEquals(
        listOf<TextUnit>(
            AppTypography.displayMedium.fontSize,
            AppTypography.displayMedium.fontSize,
            AppTypography.displaySmall.fontSize,
            AppTypography.displayMedium.fontSize,
        ),
        sizes,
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

  @Test
  @Config(qualifiers = "+et")
  fun `fits every sample whole inside the safe area in Estonian at font scale 1_2`() {
    assertEverySampleFits(1.2f)
  }

  @Test
  @Config(qualifiers = "+et")
  fun `sets every fact and genre whole in Estonian at font scale 1_2`() {
    show(1.2f)

    val cut = eachSample {
      val texts = composeTestRule.onAllNodes(HAS_TEXT and hasAnyAncestor(SPOKEN_AS_ONE), true)
      List(texts.fetchSemanticsNodes().size) { texts[it] }
          .filter { it.textLayout().hasVisualOverflow }
          .map { it.fetchSemanticsNode().config[SemanticsProperties.Text].joinToString() }
    }
    assertEquals(emptyList<String>(), cut.flatten())
  }

  private fun assertEverySampleFits(fontScale: Float) {
    show(fontScale)

    val misfits = eachSample { sample ->
      val texts = composeTestRule.onAllNodes(HAS_TEXT, useUnmergedTree = true)
      val buttonsTop =
          composeTestRule.onAllNodes(hasClickAction())[0].getUnclippedBoundsInRoot().top
      readTexts().filterIndexed { index, _ ->
        val node = texts[index]
        node.isOutsideSafeArea() || node.textLayout().hasVisualOverflow
      } +
          listOfNotNull(
              sample.lines.last().takeIf {
                composeTestRule
                    .onNodeWithText(it, useUnmergedTree = true)
                    .getUnclippedBoundsInRoot()
                    .bottom > buttonsTop
              },
          )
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
      if (index > 0) pressKey(Key.DirectionDown)
    }
    read(sample)
  }

  private fun readTexts(): List<String> =
      composeTestRule.onAllNodes(HAS_TEXT, useUnmergedTree = true).fetchSemanticsNodes().map { node
        ->
        node.config[SemanticsProperties.Text].joinToString { it.text }.replace('\u00A0', ' ')
      }

  private fun readSpoken(): List<String> =
      composeTestRule
          .onAllNodes(
              SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription),
              useUnmergedTree = true,
          )
          .fetchSemanticsNodes()
          .map { it.config[SemanticsProperties.ContentDescription].joinToString() }

  private class Sample(val lines: List<String>, val spoken: List<String>)

  private companion object {
    val HAS_TEXT = SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)
    val SPOKEN_AS_ONE =
        SemanticsMatcher("is spoken as one") {
          it.config.isMergingSemanticsOfDescendants &&
              SemanticsProperties.ContentDescription in it.config
        }
    val BUTTONS =
        setOf(
            "Roll again",
            "Watch trailer",
            "Open in Plex",
            "Add to watchlist",
            "Don't suggest again",
        )

    fun facts(rating: String, year: String, runtime: String, votes: String) =
        arrayOf("Rating", rating, "Year", year, "Runtime", runtime, "Votes", votes)

    val SAMPLES =
        listOf(
            Sample(
                listOf(
                    "Movie",
                    "Amazon Quest",
                    *facts("6.0", "1949", "1h 15m", "52"),
                    "Action",
                    "Adventure",
                    "Drama",
                    "Thomas Dekker is a diamond cutter attempting to reclaim his right to a portion " +
                        "of a rubber empire in the early part of the twentieth century. Tom travels " +
                        "to Brazil to uncover the fate of his father and along the way meets " +
                        "Teresa, a local girl who offers to be his guide in the jungle. Eventually, " +
                        "they encounter three armed men who take them to Lobato, a bandit who knew " +
                        "his father. Once convinced that Tom is his friend's son, Lobato tells him " +
                        "a lengthy story which culminates with his meeting Tom's father, who " +
                        "rescued him from drowning. With the help of \"flashbacks\" from an obscure South " +
                        "American feature, Tom learns what really became of his father.",
                ),
                listOf("1949 Movie, 75 min. Rated 6.0 from 52 votes.", "Action, Adventure, Drama"),
            ),
            Sample(
                listOf(
                    "Movie",
                    "The Shawshank Redemption",
                    *facts("9.3", "1994", "2h 22m", "3.1M"),
                    "Drama",
                    "A banker sentenced to life for a murder he says he did not commit befriends " +
                        "a fellow prisoner over two decades.",
                ),
                listOf("1994 Movie, 142 min. Rated 9.3 from 3,100,000 votes.", "Drama"),
            ),
            Sample(
                listOf(
                    "Movie",
                    "Dr. Strangelove or: How I Learned to Stop Worrying and Love the Bomb",
                    *facts("8.4", "1964", "1h 35m", "550K"),
                    "Comedy",
                    "War",
                    "A general who has lost his mind orders a nuclear strike on the Soviet Union, " +
                        "and the President, his advisers and a British officer try to call the " +
                        "bombers back before the world ends.",
                ),
                listOf("1964 Movie, 95 min. Rated 8.4 from 550,000 votes.", "Comedy, War"),
            ),
            Sample(
                listOf(
                    "TV show",
                    "Severnyy sfinks",
                    "Rating",
                    "7.7",
                    "Year",
                    "2003",
                    "Votes",
                    "11",
                ),
                listOf("2003 TV show. Rated 7.7 from 11 votes."),
            ),
        )
  }
}
