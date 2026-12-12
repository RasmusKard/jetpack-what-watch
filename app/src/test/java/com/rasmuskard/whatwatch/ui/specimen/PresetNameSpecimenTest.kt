package com.rasmuskard.whatwatch.ui.specimen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.ProvideTextStyle
import com.rasmuskard.whatwatch.ui.component.PresetName
import com.rasmuskard.whatwatch.ui.isCutShort
import com.rasmuskard.whatwatch.ui.isOutsideSafeArea
import com.rasmuskard.whatwatch.ui.textLayout
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PresetNameSpecimenTest {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  @Test
  fun `names every reference preset as the table does at the panel's 336 dp text width`() {
    composeTestRule.setContent { AppTheme { PresetNameSpecimen() } }

    assertEquals(
        listOf(
            "Horror, Rating 8.0+",
            "Comedy, TV shows, Year 1990–1999",
            "Horror, TV shows, Rating 7.5+, Year 1990+",
            "Action, Adventure +2, Rating 6.5+",
            "Western, Year 1979 or earlier",
            "Movies and TV shows, Rating up to 6.0",
            "Votes 50K+",
            "Romance",
            "Year Any year",
        ),
        names().map { it.text },
    )
  }

  @Test
  fun `shows every reference name whole on one line, inside the safe area`() {
    composeTestRule.setContent { AppTheme { PresetNameSpecimen() } }

    val problems =
        names()
            .map { it.text }
            .filter { name ->
              val node = composeTestRule.onNodeWithText(name, useUnmergedTree = true)
              node.isOutsideSafeArea() || node.isCutShort()
            }

    assertEquals(emptyList<String>(), problems)
  }

  @Test
  fun `strikes through excluded genres`() {
    composeTestRule.setContent { AppTheme { PresetNameSpecimen() } }

    val romance = names().single { it.text == "Romance" }

    assertEquals(
        listOf(TextDecoration.LineThrough to (0 until romance.length)),
        romance.spanStyles.map { it.item.textDecoration to (it.start until it.end) },
    )
  }

  @Test
  fun `reads out the shown parts, icons by filter name unless Any, excluded genres as excluded`() {
    composeTestRule.setContent { AppTheme { PresetNameSpecimen() } }

    assertEquals(
        listOf(
            "Horror, Rating 8.0+",
            "Comedy, TV shows, Year 1990–1999",
            "Horror, TV shows, Rating 7.5+, Year 1990+",
            "Action, Adventure +2, Rating 6.5+",
            "Western, Year 1979 or earlier",
            "Movies and TV shows, Rating up to 6.0",
            "Votes 50,000+",
            "Romance excluded",
            "Any year",
        ),
        composeTestRule
            .onAllNodes(
                SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription),
                useUnmergedTree = true,
            )
            .fetchSemanticsNodes()
            .sortedBy { it.boundsInRoot.top }
            .flatMap { it.config[SemanticsProperties.ContentDescription] },
    )
  }

  @Test
  fun `drops whole parts from the end as the width shrinks, never cutting a word`() {
    var width by mutableStateOf(MAX_WIDTH)
    composeTestRule.setContent {
      AppTheme {
        ProvideTextStyle(MaterialTheme.typography.labelLarge) {
          Box(Modifier.width(width)) { PresetName(ReferencePresets[2]) }
        }
      }
    }
    val wholeParts =
        listOf("Horror", "TV shows", "Rating 7.5+", "Year 1990+", "Votes 20K+").runningReduce {
            name,
            part ->
          "$name, $part"
        }

    val shown =
        (MAX_WIDTH.value.toInt() downTo MIN_WIDTH.value.toInt() step WIDTH_STEP).map {
          width = it.dp
          composeTestRule.waitForIdle()
          val name = names().single().text
          assertTrue(
              "$name overflows at $it dp",
              !composeTestRule
                  .onNodeWithText(name, useUnmergedTree = true)
                  .textLayout()
                  .hasVisualOverflow,
          )
          name
        }

    assertEquals(wholeParts.reversed(), shown.distinct())
  }

  private fun names(): List<AnnotatedString> =
      composeTestRule
          .onAllNodes(
              SemanticsMatcher.keyIsDefined(SemanticsProperties.Text),
              useUnmergedTree = true,
          )
          .fetchSemanticsNodes()
          .sortedBy { it.boundsInRoot.top }
          .flatMap { it.config[SemanticsProperties.Text] }

  private companion object {
    val MAX_WIDTH: Dp = 440.dp
    val MIN_WIDTH: Dp = 60.dp
    const val WIDTH_STEP = 4
  }
}
