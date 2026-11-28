package com.rasmuskard.whatwatch.ui.specimen

import androidx.compose.ui.input.InputMode
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MatchCountSpecimenTest {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  @Test
  fun `shows the text of each of the seven states`() {
    show()

    TEXTS.forEach { composeTestRule.onNodeWithText(it).assertIsDisplayed() }
  }

  @Test
  fun `makes each line a polite live region that cannot take focus`() {
    show()

    TEXTS.forEach {
      composeTestRule
          .onNodeWithText(it)
          .assert(
              SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite),
          )
          .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Focused))
          .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.RequestFocus))
    }
  }

  @Test
  fun `keeps every line inside the safe area`() {
    show()

    assertEquals(
        emptyList<String>(),
        TEXTS.filter { composeTestRule.onNodeWithText(it).isOutsideSafeArea() },
    )
  }

  @Test
  fun `keeps every line inside the safe area at font scale 1_2`() {
    show(fontScale = 1.2f)

    assertEquals(
        emptyList<String>(),
        TEXTS.filter { composeTestRule.onNodeWithText(it).isOutsideSafeArea() },
    )
  }

  private fun show(fontScale: Float = 1f) {
    composeTestRule.setContent {
      DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
        AppTheme { MatchCountSpecimen() }
      }
    }
  }

  private companion object {
    val TEXTS =
        listOf(
            "Counting titles…",
            "65,387 titles match",
            "1 title matches",
            "No titles match. Loosen a filter to roll.",
            "Match count unknown. The title server cannot be reached. Check the TV's internet connection.",
            "Match count unknown. The title server is getting too many requests. Wait a minute.",
            "Match count unknown. The title server sent an answer the app cannot read.",
        )
  }
}
