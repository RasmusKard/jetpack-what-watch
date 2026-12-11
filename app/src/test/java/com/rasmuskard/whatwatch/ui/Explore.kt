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
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isFocusable
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.unit.dp
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.ui.component.focusReach
import com.rasmuskard.whatwatch.ui.screenshot.PosterScreenshotTest
import com.rasmuskard.whatwatch.ui.specimen.isOutsideSafeArea
import com.rasmuskard.whatwatch.ui.specimen.textLayout
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import java.io.File
import java.util.Locale
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * One variant: [file] names its outputs (`<file>.png` sheet, `<file>.part.png` strip, `<file>.json`
 * sidecar).
 */
internal data class Variant(val file: String, val name: String, val about: String)

abstract class ExploreHarness : PosterScreenshotTest()

/** Marks the explored part, which the strip crops to and the checks look inside. */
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
   * on the part fails. An open dialog gets window focus first, as on a device.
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
          "\"$label\" in $language: ${error.message}; frame: ${failed.path}",
          error,
      )
    }
    frames += Frame(label, pixels, rule.partBounds())
  }

  internal fun walkRight() {
    shot("Start: ${rule.focusedName()}")
    repeat(MAX_PRESSES) {
      val before = rule.focusedId()
      press(Key.DirectionRight)
      if (rule.focusedId() == before) return
      shot("${rule.focusedName()} focused")
    }
  }
}

internal class Frame(val label: String, val pixels: Bitmap, val part: Rect)

/**
 * Renders [content] in English, then in Estonian, each from a fresh composition. Per language it
 * shoots the start, then presses Right and shoots each newly focused control until focus stops
 * moving, then runs [extra]. Every shot is checked first: no clipped text in the [exploredPart], a
 * whole focus ring on a focused control in it, and its controls in the safe area, the focused one
 * with its ring and scale. Writes `<file>.png` (whole screens), `<file>.part.png` (the part with a
 * 16 dp margin) and `<file>.json` into `build/outputs/explore/`, each sheet a row per state,
 * English left.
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
  val rows = english.zip(estonian).flatMap { it.toList() }
  ContactSheet()
      .apply { rows.forEach { add(it.label, it.pixels) } }
      .writeTo(File(OUT, "${variant.file}.png"))
  val strip = stripRect(rows.map { it.part }, margin = density.run { 16.dp.roundToPx() })
  ContactSheet(cellWidth = strip.width(), cellHeight = strip.height())
      .apply { rows.forEach { add(it.label, it.pixels.crop(strip)) } }
      .writeTo(File(OUT, "${variant.file}.part.png"))
  File(OUT, "${variant.file}.json")
      .writeText(
          Json.encodeToString(
              Sidecar(
                  "${variant.file}.png",
                  "${variant.file}.part.png",
                  variant.name,
                  variant.about,
              ),
          ),
      )
}

@Serializable
private class Sidecar(val sheet: String, val strip: String, val name: String, val about: String)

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
  val texts =
      inPart(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), unmerged = true)
  val clipped =
      List(texts.fetchSemanticsNodes().size) { texts[it] }
          .filter { it.textLayout().hasVisualOverflow }
          .map { it.fetchSemanticsNode().name() }
  if (clipped.isNotEmpty()) throw AssertionError("text cut short in the explored part: $clipped")
  val top = topRoot()
  val focused = inPart(isFocused())
  val shown = focused.fetchSemanticsNodes().indexOfFirst { it.root === top }
  if (shown >= 0) assertFocusRingWhole(focused[shown])
  val outside =
      inPart(isFocusable())
          .fetchSemanticsNodes()
          .filter { it.drawnBounds(top).isOutsideSafeArea(density) }
          .map { it.name() }
  if (outside.isNotEmpty()) throw AssertionError("controls outside the safe area: $outside")
}

private fun ComposeContentTestRule.inPart(
    matcher: SemanticsMatcher,
    unmerged: Boolean = false,
): SemanticsNodeInteractionCollection =
    onAllNodes(
        matcher and (isExploredPart or hasAnyAncestor(isExploredPart)),
        unmerged,
    )

private fun ComposeContentTestRule.partNode(): SemanticsNode {
  val marked = onAllNodes(isExploredPart, useUnmergedTree = true).fetchSemanticsNodes()
  if (marked.size != 1) {
    throw AssertionError("${marked.size} nodes are marked with Modifier.exploredPart(); mark one")
  }
  return marked.single()
}

private fun ComposeContentTestRule.partBounds(): Rect =
    partNode().boundsInRoot.run { Rect(left.toInt(), top.toInt(), right.toInt(), bottom.toInt()) }

/** The node's clipped bounds, grown by the ring and scale of the focus look when it shows. */
private fun SemanticsNode.drawnBounds(top: RootForTest?): androidx.compose.ui.geometry.Rect {
  val bounds = boundsInRoot
  if (config.getOrNull(SemanticsProperties.Focused) != true || root !== top) return bounds
  return with(layoutInfo.density) {
    val x = focusReach(bounds.width.toDp()).toPx()
    val y = focusReach(bounds.height.toDp()).toPx()
    bounds.copy(bounds.left - x, bounds.top - y, bounds.right + x, bounds.bottom + y)
  }
}

/** The focused node in the top window: each window keeps its own. */
private fun ComposeContentTestRule.focusedNode(): SemanticsNode? {
  val top = topRoot()
  return onAllNodes(isFocused()).fetchSemanticsNodes().singleOrNull { it.root === top }
}

/** The window opened last, which takes the remote's keys. */
private fun ComposeContentTestRule.topRoot() =
    onAllNodes(isRoot()).fetchSemanticsNodes().last().root

private fun ComposeContentTestRule.focusedId(): Int? = focusedNode()?.id

private fun ComposeContentTestRule.focusedName(): String = focusedNode()?.name() ?: "nothing"

private fun SemanticsNode.name(): String =
    (config.getOrNull(SemanticsProperties.ContentDescription)
            ?: config.getOrNull(SemanticsProperties.Text)?.map { it.text })
        ?.joinToString(" ")
        ?.takeIf { it.isNotBlank() } ?: "unnamed"

private fun String.slug(): String = lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')

private fun stripRect(parts: List<Rect>, margin: Int): Rect =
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
