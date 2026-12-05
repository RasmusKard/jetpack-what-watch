package com.rasmuskard.whatwatch.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.rasmuskard.whatwatch.ui.specimen.colorRoles
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppColorSchemeTest {
  @Test
  fun `every body text pair meets the WCAG body text contrast`() {
    val roles = AppColorScheme.colorRoles().associate { it.name to it.value }
    val failing =
        BODY_TEXT_ON.flatMap { (background, texts) -> texts.split(' ').map { it to background } }
            .associate { (text, background) ->
              "$text on $background" to contrast(roles.getValue(text), roles.getValue(background))
            }
            .filterValues { it < 4.5 }
            .mapValues { (it.value * 100).roundToInt() / 100.0 }
    assertEquals(emptyMap<String, Double>(), failing)
  }

  @Test
  fun `every filter colour meets the WCAG body text contrast on the screen and on a window`() {
    val filterColors = with(FilterColors) { listOf(Type, Rating, Year, Votes, Genres) }
    val failing = filterColors.flatMap { text ->
      listOf(Palette.Aubergine, Palette.Plum).filter { contrast(text, it) < 4.5 }
    }
    assertEquals(emptyList<Color>(), failing)
  }

  @Test
  fun `the focus ring and both outlines meet the WCAG component contrast on the screen and on a window`() {
    val stateParts = listOf(Palette.Ice, AppColorScheme.border, AppColorScheme.borderVariant)
    stateParts.forEach { part ->
      listOf(Palette.Aubergine, Palette.Plum).forEach { assertTrue(contrast(part, it) >= 3.0) }
    }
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
    val BODY_TEXT_ON: Map<String, String> =
        listOf("primary", "secondary", "tertiary", "error")
            .flatMap { listOf(it, "${it}Container") }
            .associateWith { "on" + it.replaceFirstChar(Char::uppercaseChar) } +
            mapOf(
                "background" to
                    "onBackground onSurface onSurfaceVariant primary secondary tertiary error",
                "surface" to "onSurface onSurfaceVariant primary secondary tertiary error",
                "surfaceVariant" to "onSurface onSurfaceVariant",
                "inverseSurface" to "inverseOnSurface inversePrimary",
            )
  }
}
