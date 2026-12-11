package com.rasmuskard.whatwatch.ui

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect as ComposeRect
import androidx.compose.ui.graphics.toArgb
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
import com.rasmuskard.whatwatch.ui.theme.Palette
import java.io.File
import java.security.MessageDigest
import java.util.Locale
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.runners.model.MultipleFailureException

/**
 * One look of the explored part. [content] renders it with one of its page's states. Its outputs
 * are named after [name]: `<slug>.png` sheet, `<slug>/` rows, `<slug>.json` sidecar.
 */
internal class Variant<S>(
    val name: String,
    val about: String,
    val content: @Composable (state: S) -> Unit,
) {
  val file = name.slug()
}

/**
 * The page every variant of one part is compared on, titled [title] on the review page. [host]
 * renders the screen around the part. Each variant is rendered once per entry of [states], a
 * fixture by its name, and per language; each time [walk] runs with that fixture. Shots of a page
 * with more than one state are labelled `<state>: <shot>`.
 */
internal class ExplorePage<S>(
    val title: String,
    val states: Map<String, S>,
    val host: @Composable (part: @Composable () -> Unit) -> Unit = { it() },
    val walk: ExploreSteps.(state: S) -> Unit = { walkRight() },
)

abstract class ExploreHarness : PosterScreenshotTest() {
  /**
   * Renders every one of [variants] on this page in English, then in Estonian, each from a fresh
   * composition, and runs the page's walk. Every shot is checked first: no clipped text in the
   * [exploredPart], a whole focus ring on a focused control in it, and its controls in the safe
   * area, the focused one with its ring and scale. Both languages must take the same shots with the
   * same control focused in each. Writes into `build/outputs/explore/`, per variant: `<file>.png`,
   * whole screens a row per shot; `<file>/<nn>-<label>.png` per shot, the part with a 16 dp margin,
   * English left and Estonian right, at full size; and `<file>.json`, naming the page, the variant
   * and each row file with its SHA-256. After the last variant, throws the [AssertionError] of the
   * one that failed, named after it, or a [MultipleFailureException] of each when several did.
   */
  internal fun <S> ExplorePage<S>.render(vararg variants: Variant<S>) = composeTestRule.run {
    explore(this@render, variants.toList()) { variant, pairs ->
      writeOutputs(this@render, variant, pairs)
    }
  }

  /**
   * Renders every one of [variants] alone, centred on the theme background, in each of [states]: at
   * rest, then with focus requested on it, in English and in Estonian, each from a fresh
   * composition. Each shot gets the checks [render] gives it. Writes into `build/outputs/explore/`,
   * per variant: `<file>.png`, a row per state with a cell per shot, at rest and focused, English
   * then Estonian, each the part with a 16 dp margin at full size; `<file>/<nn>-<state>.png`, that
   * row alone; and `<file>.json`, as [render] does. A variant's Estonian cells are left out when
   * each of its shots looks the same in both languages. All cells on the page share one size.
   * Throws like [render], and when a variant has nothing that takes focus.
   */
  internal fun <S> exploreComponents(
      title: String,
      states: Map<String, S>,
      vararg variants: Variant<S>,
  ) = composeTestRule.exploreComponents(title, states, variants.toList())
}

/** Marks the explored part, which the rows crop to and the checks look inside. */
internal fun Modifier.exploredPart(): Modifier = semantics { this[ExploredPart] = Unit }

/** Marks a control or group that a walk reaches with [ExploreSteps.focusOn]`(`[id]`)`. */
internal fun Modifier.exploreTarget(id: String): Modifier = semantics { this[ExploreTarget] = id }

/** Text for strings that are not in strings.xml yet, in the locale the explore run is rendering. */
@Composable
internal fun localized(en: String, et: String): String =
    if (stringResource(R.string.language_tag) == ESTONIAN.language) et else en

internal class ExploreSteps
internal constructor(
    private val rule: ComposeContentTestRule,
    private val locale: Locale,
    private val file: String,
    private val stateName: String?,
) {
  internal val frames = mutableListOf<Frame>()

  fun press(key: Key) = rule.pressRemote(key)

  /**
   * Throws [AssertionError] naming [label], the language and the failing frame's PNG when a check
   * on the part fails.
   */
  fun shot(label: String) {
    val shown = stateName?.let { "$it: $label" } ?: label
    if (rule.onAllNodes(isDialog()).fetchSemanticsNodes().isNotEmpty()) rule.focusDialogWindow()
    val pixels = rule.windowsPixels()
    try {
      rule.checkPart()
    } catch (error: AssertionError) {
      val failed =
          ContactSheet(columns = 1)
              .apply { add(shown, pixels) }
              .writeTo(File(OUT, "$file.failed-${locale.language}-${shown.slug()}.png"))
      val language = locale.getDisplayLanguage(Locale.ENGLISH)
      throw AssertionError(
          "\"$shown\" in $language: ${error.message}; frame: ${failed.absolutePath}",
          error,
      )
    }
    val focused = rule.topFocusedNode()
    frames += Frame(shown, pixels, rule.partBounds(), focused?.path(), focused?.name() ?: "nothing")
  }

  /**
   * Presses D-pad keys toward the node marked [exploreTarget]`(`[id]`)` until it or a node inside
   * it has focus. Throws [AssertionError] when no node or several carry [id], when no key moves
   * focus toward it, or when 20 moves do not reach it.
   */
  fun focusOn(id: String) {
    val target = SemanticsMatcher.expectValue(ExploreTarget, id)
    repeat(MAX_PRESSES) {
      if (hasFocusIn(target)) return
      pressToward(target, id)
    }
    throw AssertionError(
        "focusOn(\"$id\"): not reached in $MAX_PRESSES moves, focus is on ${rule.topFocusedName()}",
    )
  }

  private fun hasFocusIn(target: SemanticsMatcher): Boolean =
      rule
          .onAllNodes(isFocused() and (target or hasAnyAncestor(target)))
          .fetchSemanticsNodes()
          .isNotEmpty()

  private fun pressToward(target: SemanticsMatcher, id: String) {
    val focused = rule.topFocusedNode()
    val marked = rule.onAllNodes(target).fetchSemanticsNodes()
    val problem =
        when {
          focused == null -> "nothing has focus"
          marked.size != 1 ->
              "${marked.size} nodes are marked with Modifier.exploreTarget(\"$id\"); mark one"
          keysToward(focused.boundsInRoot, marked.single().boundsInRoot).none { key ->
            press(key)
            rule.topFocusedId() != focused.id
          } -> "no D-pad key moves focus from ${focused.name()}"
          else -> return
        }
    throw AssertionError("focusOn(\"$id\"): $problem")
  }

  /**
   * Shoots the start, then presses Right and shoots each newly focused control until focus stops.
   */
  fun walkRight() = walk(Key.DirectionRight)

  /**
   * Shoots the start, then presses Down and shoots each newly focused control until focus stops.
   */
  fun walkDown() = walk(Key.DirectionDown)

  private fun walk(key: Key) {
    shot("Start: ${rule.topFocusedName()}")
    repeat(MAX_PRESSES) {
      val before = rule.topFocusedId()
      press(key)
      if (rule.topFocusedId() == before) return
      shot("${rule.topFocusedName()} focused")
    }
  }
}

internal class Frame(
    val label: String,
    val pixels: Bitmap,
    val part: Rect,
    val focusPath: List<Int>?,
    val focusName: String,
)

private data class Showing<S>(val variant: Variant<S>, val state: String, val locale: Locale)

private fun <S> ComposeContentTestRule.explore(
    page: ExplorePage<S>,
    variants: List<Variant<S>>,
    write: (Variant<S>, List<Pair<Frame, Frame>>) -> Unit,
) {
  require(variants.map { it.file }.toSet().size == variants.size) {
    "two variants share a file name: ${variants.map { it.file }}"
  }
  var showing by mutableStateOf<Showing<S>?>(null)
  setContent {
    val shown = showing ?: return@setContent
    AppTheme {
      InLocale(shown.locale) {
        key(shown) { page.host { shown.variant.content(page.states.getValue(shown.state)) } }
      }
    }
  }
  val failed = variants.mapNotNull { variant ->
    try {
      val rows =
          page.states.flatMap { (state, fixture) ->
            val (english, estonian) =
                listOf(Locale.ENGLISH, ESTONIAN).map { language ->
                  showing = Showing(variant, state, language)
                  waitForIdle()
                  val stateName = state.takeIf { page.states.size > 1 }
                  ExploreSteps(this, language, variant.file, stateName)
                      .apply { page.walk(this, fixture) }
                      .frames
                }
            assertSameFocus(english, estonian)
            english.zip(estonian)
          }
      write(variant, rows)
      null
    } catch (error: AssertionError) {
      AssertionError("${variant.name}: ${error.message}", error)
    }
  }
  when (failed.size) {
    0 -> Unit
    1 -> throw failed.single()
    else -> throw MultipleFailureException(failed)
  }
}

private fun assertSameFocus(english: List<Frame>, estonian: List<Frame>) {
  if (english.size != estonian.size) {
    throw AssertionError(
        "English has ${english.size} shots (${english.map { it.label }}), Estonian " +
            "${estonian.size} (${estonian.map { it.label }}): the sheets pair them row by row",
    )
  }
  val differ = english.zip(estonian).filter { (en, et) -> en.focusPath != et.focusPath }
  if (differ.isNotEmpty()) {
    throw AssertionError(
        "English and Estonian focus different controls: " +
            differ.joinToString("; ") { (en, et) ->
              "\"${en.label}\" on ${en.focusName}, \"${et.label}\" on ${et.focusName}"
            } +
            "; reach the control with focusOn",
    )
  }
}

private fun <S> ComposeContentTestRule.writeOutputs(
    page: ExplorePage<S>,
    variant: Variant<S>,
    pairs: List<Pair<Frame, Frame>>,
) {
  ContactSheet()
      .apply { pairs.flatMap { it.toList() }.forEach { add(it.label, it.pixels) } }
      .writeTo(File(OUT, "${variant.file}.png"))
  val rows = pairs.mapIndexed { index, (en, et) ->
    val crop = cropRect(listOf(en.part, et.part), rowMargin())
    ContactSheet(cellWidth = crop.width(), cellHeight = crop.height())
        .apply {
          add(en.label, en.pixels.crop(crop))
          add(et.label, et.pixels.crop(crop))
        }
        .writeRow(variant, index, en.label)
  }
  writeSidecar(page.title, variant, rows)
}

private class ComponentRow(val state: String, val english: List<Bitmap>, val estonian: List<Bitmap>)

private fun <S> ComposeContentTestRule.exploreComponents(
    title: String,
    states: Map<String, S>,
    variants: List<Variant<S>>,
) {
  val elsewhere = FocusRequester()
  val requester = FocusRequester()
  val page =
      ExplorePage(
          title,
          states,
          host = { part ->
            Box(Modifier.fillMaxSize().background(Blank), contentAlignment = Alignment.Center) {
              Box(Modifier.align(Alignment.TopStart).focusRequester(elsewhere).focusable())
              Box(Modifier.exploredPart().focusRequester(requester)) { part() }
            }
          },
          walk = {
            runOnIdle { elsewhere.requestFocus() }
            shot("Rest")
            runOnIdle { requester.requestFocus() }
            val inPart = isExploredPart or hasAnyAncestor(isExploredPart)
            if (onAllNodes(isFocused() and inPart).fetchSemanticsNodes().isEmpty()) {
              throw AssertionError("nothing in it takes focus")
            }
            shot("Focused")
          },
      )
  val grids = mutableMapOf<Variant<S>, List<ComponentRow>>()
  explore(page, variants) { variant, pairs ->
    grids[variant] =
        pairs.chunked(2).zip(states.keys) { shots, state ->
          val crops = shots.map { (en, et) ->
            val crop = cropRect(listOf(en.part, et.part), rowMargin())
            en.pixels.crop(crop) to et.pixels.crop(crop)
          }
          ComponentRow(state, crops.map { it.first }, crops.map { it.second })
        }
  }
  writeGrids(title, grids)
}

private fun <S> writeGrids(title: String, grids: Map<Variant<S>, List<ComponentRow>>) {
  val labelled = grids.mapValues { (_, rows) -> rows.map(labelledCells(rows)) }
  val cells = labelled.values.flatten().flatten()
  val width = cells.maxOf { (label, shot) -> maxOf(shot.width, ContactSheet.labelWidth(label)) }
  val height = cells.maxOf { (_, shot) -> shot.height }
  labelled.forEach { (variant, rows) ->
    val columns = rows.first().size
    val sheet = ContactSheet(columns, width, height)
    val files = rows.mapIndexed { index, row ->
      val shots = row.map { (label, shot) -> label to shot.centredIn(width, height) }
      shots.forEach { (label, shot) -> sheet.add(label, shot) }
      ContactSheet(columns, width, height)
          .apply { shots.forEach { (label, shot) -> add(label, shot) } }
          .writeRow(variant, index, row.first().first)
    }
    sheet.writeTo(File(OUT, "${variant.file}.png"))
    writeSidecar(title, variant, files)
  }
}

/** Each row's shots under their labels; the Estonian ones only when one of [rows] differs. */
private fun labelledCells(rows: List<ComponentRow>): (ComponentRow) -> List<Pair<String, Bitmap>> {
  val estonian = rows.any { row ->
    row.english.zip(row.estonian).any { (en, et) -> !en.sameAs(et) }
  }
  return { row ->
    listOf(row.state, "Focused", "Estonian", "Estonian, focused")
        .zip(if (estonian) row.english + row.estonian else row.english)
  }
}

private fun ContactSheet.writeRow(variant: Variant<*>, index: Int, label: String): RowFile {
  val file = "${variant.file}/${"%02d".format(index + 1)}-${label.slug()}.png"
  val png = writeTo(File(OUT, file))
  return RowFile(file, MessageDigest.getInstance("SHA-256").digest(png.readBytes()).toHexString())
}

private fun writeSidecar(title: String, variant: Variant<*>, rows: List<RowFile>) {
  File(OUT, "${variant.file}.json")
      .writeText(
          Json.encodeToString(
              Sidecar(title, "${variant.file}.png", variant.name, variant.about, rows),
          ),
      )
}

private fun ComposeContentTestRule.rowMargin(): Int = density.run { 16.dp.roundToPx() }

private fun Bitmap.centredIn(width: Int, height: Int): Bitmap {
  val cell = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
  Canvas(cell).apply {
    drawColor(Blank.toArgb())
    drawBitmap(
        this@centredIn,
        ((width - this@centredIn.width) / 2).toFloat(),
        ((height - this@centredIn.height) / 2).toFloat(),
        null,
    )
  }
  return cell
}

@Serializable
private class Sidecar(
    val page: String,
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

/**
 * Each ancestor's rank among its siblings, from the window down to this node: the same for one
 * control in every language. Ranked by semantics id, which follows composition order, since
 * [SemanticsNode.children] follows z-order, which tv-material's Surface raises on focus.
 */
private fun SemanticsNode.path(): List<Int> =
    generateSequence(this) { it.parent }
        .mapNotNull { node -> node.parent?.children?.map { it.id }?.sorted()?.indexOf(node.id) }
        .toList()
        .asReversed()

/** The keys that lead from [from] toward [to], the longer way first. */
private fun keysToward(from: ComposeRect, to: ComposeRect): List<Key> =
    mapOf(
            Key.DirectionLeft to from.left - to.right,
            Key.DirectionRight to to.left - from.right,
            Key.DirectionUp to from.top - to.bottom,
            Key.DirectionDown to to.top - from.bottom,
        )
        .filterValues { gap -> gap >= 0 }
        .entries
        .sortedByDescending { it.value }
        .map { it.key }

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
private val Blank = Palette.Aubergine
private val ExploredPart = SemanticsPropertyKey<Unit>("ExploredPart")
private val ExploreTarget = SemanticsPropertyKey<String>("ExploreTarget")
private val isExploredPart = SemanticsMatcher.keyIsDefined(ExploredPart)
private const val MAX_PRESSES = 20
private val ESTONIAN = Locale.forLanguageTag("et")
