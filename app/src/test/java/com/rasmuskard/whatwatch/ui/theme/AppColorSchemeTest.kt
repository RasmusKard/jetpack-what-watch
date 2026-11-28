package com.rasmuskard.whatwatch.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.tv.material3.ColorScheme
import kotlin.math.roundToInt
import kotlin.reflect.KProperty1
import org.junit.Assert.assertEquals
import org.junit.Test

class AppColorSchemeTest {
  @Test
  fun `every body text pair meets the WCAG body text contrast`() {
    val failing =
        BODY_TEXT_PAIRS.associate { (text, background) ->
              "${text.name} on ${background.name}" to
                  contrast(text.get(AppColorScheme), background.get(AppColorScheme))
            }
            .filterValues { it < 4.5 }
            .mapValues { (it.value * 100).roundToInt() / 100.0 }
    assertEquals(emptyMap<String, Double>(), failing)
  }

  @Test
  fun `contrast follows the WCAG formula`() {
    assertEquals(21.0, contrast(Color.White, Color.Black), 0.001)
    assertEquals(4.48, contrast(Color(0xFF777777), Color.White), 0.005)
  }

  private fun contrast(text: Color, background: Color): Double {
    val (darker, lighter) = listOf(text.luminance(), background.luminance()).sorted()
    return (lighter + 0.05) / (darker + 0.05)
  }

  private companion object {
    val BODY_TEXT_PAIRS:
        List<Pair<KProperty1<ColorScheme, Color>, KProperty1<ColorScheme, Color>>> =
        listOf(
            ColorScheme::onPrimary to ColorScheme::primary,
            ColorScheme::onPrimaryContainer to ColorScheme::primaryContainer,
            ColorScheme::onSecondary to ColorScheme::secondary,
            ColorScheme::onSecondaryContainer to ColorScheme::secondaryContainer,
            ColorScheme::onTertiary to ColorScheme::tertiary,
            ColorScheme::onTertiaryContainer to ColorScheme::tertiaryContainer,
            ColorScheme::onError to ColorScheme::error,
            ColorScheme::onErrorContainer to ColorScheme::errorContainer,
            ColorScheme::onBackground to ColorScheme::background,
            ColorScheme::onSurface to ColorScheme::background,
            ColorScheme::onSurface to ColorScheme::surface,
            ColorScheme::onSurface to ColorScheme::surfaceVariant,
            ColorScheme::onSurfaceVariant to ColorScheme::background,
            ColorScheme::onSurfaceVariant to ColorScheme::surface,
            ColorScheme::onSurfaceVariant to ColorScheme::surfaceVariant,
            ColorScheme::primary to ColorScheme::background,
            ColorScheme::primary to ColorScheme::surface,
            ColorScheme::secondary to ColorScheme::background,
            ColorScheme::secondary to ColorScheme::surface,
            ColorScheme::tertiary to ColorScheme::background,
            ColorScheme::tertiary to ColorScheme::surface,
            ColorScheme::error to ColorScheme::background,
            ColorScheme::error to ColorScheme::surface,
            ColorScheme::inverseOnSurface to ColorScheme::inverseSurface,
            ColorScheme::inversePrimary to ColorScheme::inverseSurface,
        )
  }
}
