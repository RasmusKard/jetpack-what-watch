package com.rasmuskard.whatwatch.ui

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Rect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.unit.dp
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.ui.screenshot.PosterScreenshotTest
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import java.io.File
import java.security.MessageDigest
import java.util.Locale
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * One variant: [file] names its outputs (`<file>.png` sheet, `<file>/` rows, `<file>.json`
 * sidecar).
 */
internal data class Variant(val file: String, val name: String, val about: String)

abstract class ExploreHarness : PosterScreenshotTest()

/** Marks the explored part, which the rows crop to and the checks look inside. */
internal fun Modifier.exploredPart(): Modifier = semantics { this[ExploredPart] = Unit }

/** Text for strings that are not in strings.xml yet, in the locale the explore run is rendering. */
@Composable
internal fun localized(en: String, et: String): String =
    if (stringResource(R.string.language_tag) == ESTONIAN.language) et else en

internal class ExploreSteps
internal constructor(
    private val rule: ComposeContentTestRule,
    private val locale: Locale,
    private val file: String,
) {
  internal val frames = mutableListOf<Frame>()

  fun press(key: Key) = rule.pressRemote(key)

  /**
   * Throws [AssertionError] naming [label], the language and the failing frame's PNG when a check
   * on the part fails.
   */
  fun shot(label: String) {
    if (rule.onAllNodes(isDialog()).fetchSemanticsNodes().isNotEmpty()) rule.focusDialogWindow()
    val pixels = rule.windowsPixels()
    try {
      rule.checkPart()
    } catch (error: AssertionError) {
      val failed =
          ContactSheet(columns = 1)
              .apply { add(label, pixels) }
              .writeTo(File(OUT, "$file.failed-${locale.language}-${label.slug()}.png"))
      val language = locale.getDisplayLanguage(Locale.ENGLISH)
      throw AssertionError(
          "\"$label\" in $language: ${error.message}; frame: ${failed.absolutePath}",
          error,
      )
    }
    frames += Frame(label, pixels, rule.partBounds())
  }

  internal fun walkRight() {
    shot("Start: ${rule.topFocusedName()}")
    repeat(MAX_PRESSES) {
      val before = rule.topFocusedId()
      press(Key.DirectionRight)
      if (rule.topFocusedId() == before) return
      shot("${rule.topFocusedName()} focused")
    }
  }
}

internal class Frame(val label: String, val pixels: Bitmap, val part: Rect)

/**
 * Renders [content] in English, then in Estonian, each from a fresh composition. Per language it
 * shoots the start, then presses Right and shoots each newly focused control until focus stops
 * moving, then runs [extra]. Every shot is checked first: no clipped text in the [exploredPart], a
 * whole focus ring on a focused control in it, and its controls in the safe area, the focused one
 * with its ring and scale. Writes into `build/outputs/explore/`: `<file>.png`, whole screens a row
 * per state; `<file>/<nn>-<label>.png` per state, the part with a 16 dp margin, English left and
 * Estonian right, at full size; and `<file>.json`, naming each row file with its SHA-256.
 */
internal fun ComposeContentTestRule.explore(
    variant: Variant,
    extra: ExploreSteps.() -> Unit = {},
    content: @Composable () -> Unit,
) {
  var locale by mutableStateOf(Locale.ENGLISH)
  setContent { AppTheme { InLocale(locale) { key(locale) { content() } } } }
  val languages =
      listOf(Locale.ENGLISH, ESTONIAN).map { language ->
        locale = language
        waitForIdle()
        ExploreSteps(this, language, variant.file).apply {
          walkRight()
          extra()
        }
      }
  val (english, estonian) = languages.map { it.frames }
  check(english.size == estonian.size) {
    "English has ${english.size} shots (${english.map { it.label }}), Estonian " +
        "${estonian.size} (${estonian.map { it.label }}): the sheets pair them row by row"
  }
  val pairs = english.zip(estonian)
  ContactSheet()
      .apply { pairs.flatMap { it.toList() }.forEach { add(it.label, it.pixels) } }
      .writeTo(File(OUT, "${variant.file}.png"))
  val margin = density.run { 16.dp.roundToPx() }
  val rows = pairs.mapIndexed { index, (en, et) ->
    val crop = cropRect(listOf(en.part, et.part), margin)
    val file = "${variant.file}/${"%02d".format(index + 1)}-${en.label.slug()}.png"
    val png =
        ContactSheet(cellWidth = crop.width(), cellHeight = crop.height())
            .apply {
              add(en.label, en.pixels.crop(crop))
              add(et.label, et.pixels.crop(crop))
            }
            .writeTo(File(OUT, file))
    RowFile(file, MessageDigest.getInstance("SHA-256").digest(png.readBytes()).toHexString())
  }
  File(OUT, "${variant.file}.json")
      .writeText(
          Json.encodeToString(Sidecar("${variant.file}.png", variant.name, variant.about, rows)),
      )
}

@Serializable
private class Sidecar(
    val sheet: String,
    val name: String,
    val about: String,
    val rows: List<RowFile>,
)

@Serializable private class RowFile(val file: String, val hash: String)

@Composable
private fun InLocale(locale: Locale, content: @Composable () -> Unit) {
  val base = LocalContext.current
  val configuration = LocalConfiguration.current
  val context =
      remember(base, configuration, locale) {
        base.createConfigurationContext(Configuration(configuration).apply { setLocale(locale) })
      }
  CompositionLocalProvider(
      LocalContext provides context,
      LocalConfiguration provides context.resources.configuration,
      LocalResources provides context.resources,
      content = content,
  )
}

private fun ComposeContentTestRule.checkPart() {
  partNode()
  assertShotChecks(isExploredPart or hasAnyAncestor(isExploredPart), "the explored part")
}

private fun ComposeContentTestRule.partNode(): SemanticsNode {
  val marked = onAllNodes(isExploredPart, useUnmergedTree = true).fetchSemanticsNodes()
  if (marked.size != 1) {
    throw AssertionError("${marked.size} nodes are marked with Modifier.exploredPart(); mark one")
  }
  return marked.single()
}

private fun ComposeContentTestRule.partBounds(): Rect =
    partNode().boundsInRoot.run { Rect(left.toInt(), top.toInt(), right.toInt(), bottom.toInt()) }

private fun ComposeContentTestRule.topFocusedNode(): SemanticsNode? =
    onAllNodes(isFocused() and inTopWindow()).fetchSemanticsNodes().singleOrNull()

private fun ComposeContentTestRule.topFocusedId(): Int? = topFocusedNode()?.id

private fun ComposeContentTestRule.topFocusedName(): String = topFocusedNode()?.name() ?: "nothing"

private fun String.slug(): String = lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')

private fun cropRect(parts: List<Rect>, margin: Int): Rect =
    Rect(parts.first()).apply {
      parts.forEach(::union)
      inset(-margin, -margin)
      check(intersect(0, 0, ContactSheet.SHOT_WIDTH, ContactSheet.SHOT_HEIGHT)) {
        "the explored part is off screen"
      }
    }

private fun Bitmap.crop(rect: Rect): Bitmap =
    Bitmap.createBitmap(this, rect.left, rect.top, rect.width(), rect.height())

private val OUT = File("build/outputs/explore")
private val ExploredPart = SemanticsPropertyKey<Unit>("ExploredPart")
private val isExploredPart = SemanticsMatcher.keyIsDefined(ExploredPart)
private const val MAX_PRESSES = 20
private val ESTONIAN = Locale.forLanguageTag("et")
