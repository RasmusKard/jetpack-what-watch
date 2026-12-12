package com.rasmuskard.whatwatch.ui.specimen

import androidx.compose.ui.input.InputMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.ui.isOutsideSafeArea
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ThemeSpecimenTest {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  @Test
  fun `shows every colour, colour role, text style, shape and spacing step inside the safe area`() {
    composeTestRule.setContent { AppTheme { ThemeSpecimen() } }

    val samples =
        (COLORS + COLOR_ROLES + TEXT_STYLES + SHAPES).associateWith { hasText(it) } +
            SPACING_STEPS.associateWith { hasTextStartingWith("$it ") }
    val outsideSafeArea = samples.filterValues { composeTestRule.onNode(it).isOutsideSafeArea() }
    assertEquals(emptySet<String>(), outsideSafeArea.keys)
  }

  private fun hasTextStartingWith(prefix: String) =
      SemanticsMatcher("text starts with \"$prefix\"") { node ->
        node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text.startsWith(prefix) }
      }

  private companion object {
    val COLORS =
        listOf(
            "aubergine",
            "plum",
            "linen",
            "heather",
            "dusk",
            "ice",
            "apricot",
            "lilac",
            "gold",
            "leaf",
            "rose",
            "black",
            "filter type",
            "filter rating",
            "filter year",
            "filter votes",
            "filter genres",
        )
    val COLOR_ROLES =
        listOf(
            "primary",
            "onPrimary",
            "primaryContainer",
            "onPrimaryContainer",
            "inversePrimary",
            "secondary",
            "onSecondary",
            "secondaryContainer",
            "onSecondaryContainer",
            "tertiary",
            "onTertiary",
            "tertiaryContainer",
            "onTertiaryContainer",
            "background",
            "onBackground",
            "surface",
            "onSurface",
            "surfaceVariant",
            "onSurfaceVariant",
            "surfaceTint",
            "inverseSurface",
            "inverseOnSurface",
            "error",
            "onError",
            "errorContainer",
            "onErrorContainer",
            "border",
            "borderVariant",
            "scrim",
        )
    val TEXT_STYLES =
        listOf(
            "displayLarge",
            "displayMedium",
            "displaySmall",
            "headlineLarge",
            "headlineMedium",
            "headlineSmall",
            "titleLarge",
            "titleMedium",
            "titleSmall",
            "bodyLarge",
            "bodyMedium",
            "bodySmall",
            "labelLarge",
            "labelMedium",
            "labelSmall",
            "roll",
            "factValue",
            "wordmark",
        )
    val SHAPES = listOf("extraSmall", "small", "medium", "large", "extraLarge", "button")
    val SPACING_STEPS =
        listOf("xxs", "xs", "sm", "md", "lg", "xl", "xxl", "safeAreaHorizontal", "safeAreaVertical")
  }
}
