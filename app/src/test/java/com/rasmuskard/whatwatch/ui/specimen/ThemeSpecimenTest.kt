package com.rasmuskard.whatwatch.ui.specimen

import androidx.compose.ui.input.InputMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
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
  fun `shows every colour role, text style, shape and spacing step inside the safe area`() {
    composeTestRule.setContent { AppTheme { ThemeSpecimen() } }

    val samples =
        (COLOR_ROLES + TEXT_STYLES + SHAPES).associateWith { hasText(it) } +
            SPACING_STEPS.associateWith { hasTextStartingWith("$it ") }
    val outsideSafeArea = samples.filterValues { matcher ->
      val bounds = composeTestRule.onNode(matcher).assertIsDisplayed().getUnclippedBoundsInRoot()
      bounds.left < 48.dp || bounds.top < 27.dp || bounds.right > 912.dp || bounds.bottom > 513.dp
    }
    assertEquals(emptySet<String>(), outsideSafeArea.keys)
  }

  private fun hasTextStartingWith(prefix: String) =
      SemanticsMatcher("text starts with \"$prefix\"") { node ->
        node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text.startsWith(prefix) }
      }

  private companion object {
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
        )
    val SHAPES = listOf("extraSmall", "small", "medium", "large", "extraLarge")
    val SPACING_STEPS =
        listOf("xxs", "xs", "sm", "md", "lg", "xl", "xxl", "safeAreaHorizontal", "safeAreaVertical")
  }
}
