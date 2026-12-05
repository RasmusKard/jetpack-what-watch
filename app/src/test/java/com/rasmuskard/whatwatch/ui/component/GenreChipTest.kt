package com.rasmuskard.whatwatch.ui.component

import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.roundToIntRect
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import com.rasmuskard.whatwatch.data.Genre
import com.rasmuskard.whatwatch.data.GenreChoice
import com.rasmuskard.whatwatch.ui.screenPixels
import com.rasmuskard.whatwatch.ui.shownName
import com.rasmuskard.whatwatch.ui.theme.AppColorScheme
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import com.rasmuskard.whatwatch.ui.theme.Spacing
import kotlin.math.abs
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GenreChipTest {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  private var genre by mutableStateOf(Genre.Action)
  private var choice by mutableStateOf(GenreChoice.Off)

  @Test
  fun `shows each genre's own icon in the chip's text colour, at rest and focused`() {
    showChip()

    val misses =
        Genre.entries.flatMap { shown ->
          genre = shown
          composeTestRule.onNodeWithText(ELSEWHERE).requestFocus()
          val atRest = iconMiss(AtRest)
          composeTestRule.onNodeWithText(shown.shownName).requestFocus()
          val focused = iconMiss(Focused)
          listOfNotNull(atRest, focused).map { "${shown.shownName}: $it" }
        }

    assertEquals(emptyList<String>(), misses)
  }

  @Test
  fun `draws the icon bare when off, in Apricot when included, and slashed when excluded`() {
    showChip()
    val expected =
        mapOf(
            GenreChoice.Off to "bare in #ffc4b3ca",
            GenreChoice.Included to "bare in #fff3b07c",
            GenreChoice.Excluded to "slashed in #ffc4b3ca",
        )

    val shown =
        GenreChoice.entries.associateWith {
          choice = it
          composeTestRule.onNodeWithText(ELSEWHERE).requestFocus()
          val pixels = composeTestRule.screenPixels()
          val bounds = composeTestRule.onNodeWithText(genre.shownName).pixelBounds()
          val chip = pixels.luma(bounds)
          val templates = listOf(BARE, SLASHED).associateWith { template(pixels, it) }
          val slash = if (it == GenreChoice.Excluded) SLASHED else BARE
          val form = chip.shownWhere(templates, expected = slash)
          val at = bounds.topLeft + chip.bestMatch(templates.getValue(slash))
          val paper = pixels.getPixel(bounds.left + PAPER_INSET, bounds.center.y)
          val size = templates.getValue(slash).width
          val ink =
              (0 until size)
                  .flatMap { y -> (0 until size).map { x -> pixels.at(at, x, y) } }
                  .maxBy { distance(it, paper) }
          "$form in #${Integer.toHexString(ink)}"
        }

    assertEquals(expected, shown)
  }

  private fun showChip() {
    composeTestRule.setContent {
      AppTheme {
        Column(
            Modifier.background(AppColorScheme.surface),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
          AppButton(ELSEWHERE, onClick = {})
          GenreChip(genre, choice, onChoiceChange = {})
          listOf(AtRest, Focused).forEach { look ->
            Templates(look.name, ICONS, FilterIconSize * look.scale, look.paper, look.ink)
          }
          Row(Modifier.background(AppColorScheme.background)) {
            CompositionLocalProvider(LocalContentColor provides AppColorScheme.onSurfaceVariant) {
              listOf(BARE, SLASHED).forEach {
                Box(Modifier.testTag(it)) {
                  SlashableIcon(genre.icon, slashed = it == SLASHED, AppColorScheme.background)
                }
              }
            }
          }
        }
      }
    }
  }

  private fun iconMiss(look: ChipState): String? {
    val pixels = composeTestRule.screenPixels()
    val bounds = composeTestRule.onNodeWithText(genre.shownName).pixelBounds()
    val templates = ICONS.associateWith { template(pixels, "${look.name}:$it") }
    val chip = pixels.luma(bounds)
    val shown = chip.shownWhere(templates, expected = genre.icon)
    if (shown != genre.icon) return "${look.name} shows ${shown?.let(::iconName) ?: "no icon"}"
    val at = chip.bestMatch(templates.getValue(genre.icon))
    val size = templates.getValue(genre.icon).width
    val strongest =
        (0 until size)
            .flatMap { y -> (0 until size).map { x -> pixels.at(bounds.topLeft + at, x, y) } }
            .maxBy { distance(it, look.paper.toArgb()) }
    return if (distance(strongest, look.ink.toArgb()) <= COLOUR_TOLERANCE) null
    else "${look.name} draws the icon in #${Integer.toHexString(strongest)}"
  }

  private fun template(pixels: Bitmap, tag: String) =
      pixels.luma(composeTestRule.onNodeWithTag(tag).pixelBounds())

  private fun SemanticsNodeInteraction.pixelBounds() =
      fetchSemanticsNode().boundsInRoot.roundToIntRect()
}

private class ChipState(val name: String, val scale: Float, val paper: Color, val ink: Color)

private val AtRest =
    ChipState("at rest", 1f, AppColorScheme.surface, AppColorScheme.onSurfaceVariant)
private val Focused =
    ChipState("focused", FOCUSED_SCALE, AppColorScheme.surface, AppColorScheme.onSurfaceVariant)

private val ICONS = Genre.entries.map { it.icon } + FilterIcon.Genres.drawable

private fun iconName(@DrawableRes icon: Int) =
    Genre.entries.firstOrNull { it.icon == icon }?.shownName ?: "the Genres icon"

@Composable
private fun Templates(kind: String, drawables: List<Int>, size: Dp, paper: Color, ink: Color) {
  Row(Modifier.background(paper)) {
    drawables.forEach {
      Icon(
          painterResource(it),
          contentDescription = null,
          Modifier.size(size).testTag("$kind:$it"),
          tint = ink,
      )
    }
  }
}

private class Luma(val width: Int, val height: Int, private val values: FloatArray) {
  operator fun get(x: Int, y: Int) = values[y * width + x]

  fun bestMatch(template: Luma): IntOffset =
      (0..height - template.height)
          .flatMap { y -> (0..width - template.width).map { x -> IntOffset(x, y) } }
          .maxBy { correlation(template, it) }

  /**
   * The key of the template that correlates best with the window where the [expected] one matches
   * best, or null when none correlates there by [MATCH] or more.
   */
  fun <K> shownWhere(templates: Map<K, Luma>, expected: K): K? {
    val at = bestMatch(templates.getValue(expected))
    val (shown, score) = templates.mapValues { correlation(it.value, at) }.maxBy { it.value }
    return shown.takeIf { score >= MATCH }
  }

  private val mean = values.average().toFloat()
  private val spread = values.sumOf { ((it - mean) * (it - mean)).toDouble() }.toFloat()

  private fun correlation(template: Luma, at: IntOffset): Float {
    var sum = 0f
    var squares = 0f
    var products = 0f
    for (y in 0 until template.height) {
      for (x in 0 until template.width) {
        val v = this[at.x + x, at.y + y]
        sum += v
        squares += v * v
        products += v * (template[x, y] - template.mean)
      }
    }
    val windowSpread = squares - sum * sum / (template.width * template.height)
    return if (windowSpread <= 0f || template.spread == 0f) 0f
    else products / sqrt(windowSpread * template.spread)
  }
}

private fun Bitmap.luma(area: IntRect) =
    Luma(
        area.width,
        area.height,
        FloatArray(area.width * area.height) {
          val c = getPixel(area.left + it % area.width, area.top + it / area.width)
          LUMA_RED * (c shr 16 and 0xff) +
              LUMA_GREEN * (c shr 8 and 0xff) +
              LUMA_BLUE * (c and 0xff)
        },
    )

private fun Bitmap.at(origin: IntOffset, x: Int, y: Int) = getPixel(origin.x + x, origin.y + y)

private fun distance(a: Int, b: Int) =
    listOf(16, 8, 0).maxOf { abs((a shr it and 0xff) - (b shr it and 0xff)) }

private const val ELSEWHERE = "Elsewhere"
private const val BARE = "bare"
private const val SLASHED = "slashed"
private const val PAPER_INSET = 6
private const val COLOUR_TOLERANCE = 8
private const val MATCH = 0.9f
private const val LUMA_RED = 0.2126f
private const val LUMA_GREEN = 0.7152f
private const val LUMA_BLUE = 0.0722f
