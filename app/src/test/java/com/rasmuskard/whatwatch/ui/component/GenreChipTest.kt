package com.rasmuskard.whatwatch.ui.component

import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.roundToIntRect
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.tv.material3.Icon
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.Genre
import com.rasmuskard.whatwatch.data.GenreChoice
import com.rasmuskard.whatwatch.ui.screenPixels
import com.rasmuskard.whatwatch.ui.theme.AppColorScheme
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import kotlin.math.abs
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

/**
 * Finds icons and marks on the chip by shape: each is drawn on its own beside the chip, and the
 * drawing that correlates best with the chip's pixels is the one the chip shows.
 */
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
          composeTestRule.onNodeWithText(shown.apiName).requestFocus()
          val focused = iconMiss(Focused)
          listOfNotNull(atRest, focused).map { "${shown.apiName}: $it" }
        }

    assertEquals(emptyList<String>(), misses)
  }

  @Test
  fun `marks off, included and excluded with three different shapes`() {
    showChip()
    val marks =
        mapOf(
            GenreChoice.Off to R.drawable.chip_mark_off,
            GenreChoice.Included to R.drawable.chip_mark_check,
            GenreChoice.Excluded to R.drawable.chip_mark_cross,
        )

    val shown =
        GenreChoice.entries.associateWith {
          choice = it
          val pixels = composeTestRule.screenPixels()
          val chip = pixels.luma(composeTestRule.onNodeWithText(genre.apiName).pixelBounds())
          val templates = marks.values.associateWith { template(pixels, "mark:$it") }
          chip.shownWhere(templates, expected = marks.getValue(it))
        }

    assertEquals(marks, shown)
  }

  private fun showChip() {
    composeTestRule.setContent {
      AppTheme {
        Column(Modifier.background(AppColorScheme.surface)) {
          AppButton(ELSEWHERE, onClick = {})
          GenreChip(genre, choice, onChoiceChange = {})
          listOf(AtRest, Focused).forEach { look ->
            Templates(look.name, ICONS, FilterIconSize * look.scale, look.paper, look.ink)
          }
          Templates(
              "mark",
              ChipLook.entries.map { it.mark },
              MarkSize,
              AtRest.paper,
              AtRest.ink,
          )
        }
      }
    }
  }

  /** Null when the chip shows [genre]'s icon in [look]'s ink, or else what it shows. */
  private fun iconMiss(look: ChipState): String? {
    val pixels = composeTestRule.screenPixels()
    val bounds = composeTestRule.onNodeWithText(genre.apiName).pixelBounds()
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
    ChipState("focused", FOCUSED_SCALE, AppColorScheme.primary, AppColorScheme.onPrimary)

private val ICONS = Genre.entries.map { it.icon } + FilterIcon.AnyGenre.drawable

private fun iconName(@DrawableRes icon: Int) =
    Genre.entries.firstOrNull { it.icon == icon }?.apiName ?: "the any-genre icon"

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

/** Each pixel's brightness, so shapes match whatever their colours. */
private class Luma(val width: Int, val height: Int, private val values: FloatArray) {
  operator fun get(x: Int, y: Int) = values[y * width + x]

  /** The top left of the window that correlates best with [template]. */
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
private const val COLOUR_TOLERANCE = 8
private const val MATCH = 0.9f
private const val LUMA_RED = 0.2126f
private const val LUMA_GREEN = 0.7152f
private const val LUMA_BLUE = 0.0722f
private val MarkSize = 18.dp
