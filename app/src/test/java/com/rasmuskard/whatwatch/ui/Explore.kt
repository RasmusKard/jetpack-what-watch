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
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.isFocusable
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rasmuskard.whatwatch.FakeImageLoaderRule
import com.rasmuskard.whatwatch.posterImage
import com.rasmuskard.whatwatch.ui.specimen.isOutsideSafeArea
import com.rasmuskard.whatwatch.ui.specimen.textLayout
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import java.io.File
import java.util.Locale
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

/**
 * One variant: [file] names its outputs (`<file>.png` sheet, `<file>.part.png` strip, `<file>.json`
 * sidecar).
 */
internal data class Variant(val file: String, val name: String, val about: String)

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
abstract class ExploreHarness {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  @get:Rule val imageLoaderRule = FakeImageLoaderRule(image = ::posterImage)
}

/** Marks the explored part, which the strip crops to and the checks look inside. */
internal fun Modifier.exploredPart(): Modifier = semantics { this[ExploredPart] = Unit }

/** Text for strings that are not in strings.xml yet, in the locale the explore run is rendering. */
@Composable
internal fun localized(en: String, et: String): String =
    if (LocalConfiguration.current.locales[0].language == ESTONIAN.language) et else en

internal class ExploreSteps
internal constructor(private val rule: ComposeContentTestRule, private val language: String) {
  internal val frames = mutableListOf<Frame>()

  fun press(key: Key) = rule.pressRemote(key)

  /** Throws [AssertionError] naming [label] and the language when a check on the part fails. */
  fun shot(label: String) {
    try {
      rule.checkPart()
    } catch (error: AssertionError) {
      throw AssertionError("\"$label\" in $language: ${error.message}", error)
    }
    frames += Frame(label, rule.screenPixels(), rule.partBounds())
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
 * whole focus ring on a focused control in it, and its controls in the safe area. Writes
 * `<file>.png` (whole screens), `<file>.part.png` (the part with a 16 dp margin) and `<file>.json`
 * into `build/outputs/explore/`, each sheet a row per state, English left.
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
        ExploreSteps(this, language.getDisplayLanguage(Locale.ENGLISH)).apply {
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
  val out = File("build/outputs/explore")
  ContactSheet()
      .apply { rows.forEach { add(it.label, it.pixels) } }
      .writeTo(File(out, "${variant.file}.png"))
  val strip = stripRect(rows.map { it.part }, margin = density.run { 16.dp.roundToPx() })
  ContactSheet(cellWidth = strip.width(), cellHeight = strip.height())
      .apply { rows.forEach { add(it.label, it.pixels.crop(strip)) } }
      .writeTo(File(out, "${variant.file}.part.png"))
  File(out, "${variant.file}.json")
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
  val focused = inPart(isFocused())
  if (focused.fetchSemanticsNodes().isNotEmpty()) assertFocusRingWhole(focused[0])
  val controls = inPart(isFocusable())
  val outside =
      List(controls.fetchSemanticsNodes().size) { controls[it] }
          .filter { it.isOutsideSafeArea() }
          .map { it.fetchSemanticsNode().name() }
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

private fun ComposeContentTestRule.focusedNode(): SemanticsNode? =
    onAllNodes(isFocused()).fetchSemanticsNodes().singleOrNull()

private fun ComposeContentTestRule.focusedId(): Int? = focusedNode()?.id

private fun ComposeContentTestRule.focusedName(): String = focusedNode()?.name() ?: "nothing"

private fun SemanticsNode.name(): String =
    (config.getOrNull(SemanticsProperties.ContentDescription)
            ?: config.getOrNull(SemanticsProperties.Text)?.map { it.text })
        ?.joinToString(" ")
        ?.takeIf { it.isNotBlank() } ?: "unnamed"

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

private val ExploredPart = SemanticsPropertyKey<Unit>("ExploredPart")
private val isExploredPart = SemanticsMatcher.keyIsDefined(ExploredPart)
private const val MAX_PRESSES = 20
private val ESTONIAN = Locale.forLanguageTag("et")
