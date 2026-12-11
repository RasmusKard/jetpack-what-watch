package com.rasmuskard.whatwatch.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.ui.ContactSheet.Companion.GAP
import com.rasmuskard.whatwatch.ui.ContactSheet.Companion.LABEL
import com.rasmuskard.whatwatch.ui.component.AppButton
import com.rasmuskard.whatwatch.ui.component.AppDialog
import com.rasmuskard.whatwatch.ui.component.RoundIconButton
import com.rasmuskard.whatwatch.ui.component.cutByDesign
import com.rasmuskard.whatwatch.ui.component.focusReach
import com.rasmuskard.whatwatch.ui.screenshot.saveScreenshot
import com.rasmuskard.whatwatch.ui.theme.Palette
import java.io.File
import java.security.MessageDigest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runners.model.MultipleFailureException

class ExploreHarnessTest : ExploreHarness() {
  private val out = File("build/outputs/explore")

  @After
  fun deleteOutputs() {
    out.listFiles { file -> file.name.startsWith(FILE) }?.forEach { it.deleteRecursively() }
  }

  @Test
  fun `fails a shot whose text is cut short`() {
    val error =
        assertThrows(AssertionError::class.java) {
          explore {
            Text(
                "Don't suggest again",
                Modifier.width(40.dp).exploredPart(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
          }
        }

    assertTrue(
        error.message,
        error.message.orEmpty().startsWith("$NAME: \"Start: nothing\" in English"),
    )
    assertTrue(error.message, "Don't suggest again" in error.message.orEmpty())
  }

  @Test
  fun `passes text cut short by design`() {
    explore {
      Text(
          "Don't suggest again",
          Modifier.width(40.dp).cutByDesign().exploredPart(),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
      )
    }
  }

  @Test
  fun `saveScreenshot fails a shot with a control outside the safe area`() {
    composeTestRule.setContent { Box(Modifier.size(40.dp).focusable()) }

    val error =
        assertThrows(AssertionError::class.java) {
          composeTestRule.saveScreenshot(FILE)
        }

    assertTrue(error.message, error.message.orEmpty().startsWith("$FILE: controls"))
  }

  @Test
  fun `writes the failing frame and names it`() {
    val error =
        assertThrows(AssertionError::class.java) {
          explore {
            Text("Don't suggest again", Modifier.width(40.dp).exploredPart(), maxLines = 1)
          }
        }

    val frame = File(out, "$FILE.failed-en-start-nothing.png")
    assertTrue(error.message, frame.absolutePath in error.message.orEmpty())
    val pixels = BitmapFactory.decodeFile(frame.path)
    assertEquals(1920 + 2 * GAP, pixels.width)
    assertEquals(LABEL + 1080 + 2 * GAP, pixels.height)
  }

  @Test
  fun `fails a shot with a control outside the safe area`() {
    val error =
        assertThrows(AssertionError::class.java) {
          explore {
            Box(Modifier.exploredPart()) { Box(Modifier.size(40.dp).focusable()) }
          }
        }

    assertTrue(error.message, "outside the safe area" in error.message.orEmpty())
  }

  @Test
  fun `fails a shot whose focused control shows no ring`() {
    val error =
        assertThrows(AssertionError::class.java) {
          explore {
            FocusedPartWithoutRing()
          }
        }

    assertTrue(
        error.message,
        error.message.orEmpty().startsWith("$NAME: \"Start: unnamed\" in English"),
    )
    assertTrue(error.message, "Ice pixels" in error.message.orEmpty())
  }

  @Test
  fun `passes a focused surface that covers its whole window`() {
    explore {
      val requester = remember { FocusRequester() }
      Box(Modifier.fillMaxSize().exploredPart().focusRequester(requester).focusable())
      LaunchedEffect(Unit) { requester.requestFocus() }
    }
  }

  @Test
  fun `fails a focused control whose ring reaches past the safe area`() {
    val error =
        assertThrows(AssertionError::class.java) {
          explore { Edge(48.dp) }
        }

    assertTrue(error.message, "outside the safe area: [Edge]" in error.message.orEmpty())
  }

  @Test
  fun `passes a focused control whose ring ends at the safe area`() {
    explore { Edge(48.dp + focusReach(EDGE_WIDTH)) }
  }

  @Test
  fun `passes a row half scrolled out of its clip`() {
    explore {
      Column(
          Modifier.fillMaxSize()
              .padding(horizontal = 48.dp, vertical = 27.dp)
              .verticalScroll(rememberScrollState())
              .padding(16.dp)
              .exploredPart(),
          verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        repeat(3) { AppButton("Row $it", {}, Modifier.height(200.dp)) }
      }
    }
  }

  @Test
  fun `passes a control a rounding pixel past the safe area`() {
    explore {
      val inside = remember { FocusRequester() }
      Box(Modifier.fillMaxSize().exploredPart()) {
        AppButton("Edge", {}, Modifier.offset(47.5.dp, 100.dp))
        AppButton("Inside", {}, Modifier.offset(400.dp, 100.dp).focusRequester(inside))
      }
      LaunchedEffect(Unit) { inside.requestFocus() }
    }
  }

  @Test
  fun `checks the ring only in the top window`() {
    explore {
      FocusedPartWithoutRing()
      AppDialog(onClose = {}, title = "Over") { focus ->
        AppButton("Over", {}, Modifier.focusRequester(focus))
        LaunchedEffect(Unit) { focus.requestFocus() }
      }
    }
  }

  @Test
  fun `shoots a dialog`() {
    explore {
      AppDialog(onClose = {}, title = "Dialog") { focus ->
        Column(Modifier.exploredPart()) {
          AppButton("Shown", {}, Modifier.focusRequester(focus))
          Box(Modifier.size(40.dp).background(Color.Red))
        }
        LaunchedEffect(Unit) { focus.requestFocus() }
      }
    }

    val row = BitmapFactory.decodeFile(File(out, "$FILE/01-start-shown.png").path)
    val pixels = IntArray(row.width * row.height)
    row.getPixels(pixels, 0, row.width, 0, 0, row.width, row.height)
    assertTrue(android.graphics.Color.RED in pixels)
  }

  @Test
  fun `keys and shoots a dialog over a dialog`() {
    val clicked = mutableListOf<String>()
    explore(
        walk = {
          walkRight()
          press(Key.DirectionCenter)
        },
    ) {
      AppDialog(onClose = {}, title = "Under") { focus ->
        AppButton("Under", { clicked += "Under" }, Modifier.focusRequester(focus))
        LaunchedEffect(Unit) { focus.requestFocus() }
      }
      AppDialog(onClose = {}, title = "Over") { focus ->
        Row(Modifier.exploredPart()) {
          AppButton("One", { clicked += "One" }, Modifier.focusRequester(focus))
          AppButton("Two", { clicked += "Two" })
        }
        LaunchedEffect(Unit) { focus.requestFocus() }
      }
    }

    assertEquals(listOf("Two", "Two"), clicked)
  }

  @Test
  fun `fails when nothing is marked as the explored part`() {
    val error =
        assertThrows(AssertionError::class.java) {
          explore { Box(Modifier.size(40.dp)) }
        }

    assertTrue(error.message, "0 nodes are marked" in error.message.orEmpty())
  }

  @Test
  fun `writes the sheet, a file per row around the part and the sidecar`() {
    explore(
        walk = {
          walkRight()
          shot("Second state")
        },
    ) {
      Box(Modifier.fillMaxSize()) {
        Box(Modifier.offset(100.dp, 100.dp).size(200.dp, 50.dp).exploredPart())
      }
    }

    val sheet = BitmapFactory.decodeFile(File(out, "$FILE.png").path)
    assertEquals(2 * 1920 + 3 * GAP, sheet.width)
    assertEquals(2 * (LABEL + 1080) + 3 * GAP, sheet.height)
    val rows = listOf("$FILE/01-start-nothing.png", "$FILE/02-second-state.png")
    for (row in rows) {
      val png = BitmapFactory.decodeFile(File(out, row).path)
      assertEquals(2 * (400 + 2 * 32) + 3 * GAP, png.width)
      assertEquals(LABEL + (100 + 2 * 32) + 2 * GAP, png.height)
    }
    val sidecar = Json.parseToJsonElement(File(out, "$FILE.json").readText()).jsonObject
    assertEquals(
        mapOf(
            "page" to "Harness",
            "sheet" to "explore-harness-test.png",
            "name" to "Explore harness test",
            "about" to "A box to crop to.",
        ),
        (sidecar - "rows").mapValues { it.value.jsonPrimitive.content },
    )
    assertEquals(
        rows.map { mapOf("file" to it, "hash" to sha256(File(out, it))) },
        sidecar.getValue("rows").jsonArray.map { row ->
          row.jsonObject.mapValues { it.value.jsonPrimitive.content }
        },
    )
  }

  @Test
  fun `renders every variant in every state and language, walking each`() {
    val walked = mutableListOf<String>()
    val page =
        ExplorePage(
            "Harness",
            mapOf("Off" to false, "On" to true),
            host = { part -> Box(Modifier.fillMaxSize().padding(100.dp)) { part() } },
            walk = { on ->
              walked += "$on ${labelShown()}"
              shot("Shown")
            },
        )
    val variant = { name: String ->
      Variant<Boolean>(name, "") { on ->
        Text("$name ${if (on) "on" else "off"}", Modifier.testTag("label").exploredPart())
      }
    }

    page.render(variant("Explore harness test A"), variant("Explore harness test B"))

    assertEquals(
        listOf("A", "B").flatMap { name ->
          listOf("false", "false", "true", "true").zip(listOf("off", "off", "on", "on")) { on, text
            ->
            "$on Explore harness test $name $text"
          }
        },
        walked,
    )
    assertEquals(
        listOf("explore-harness-test-a.json", "explore-harness-test-b.json"),
        out.list { _, name -> name.startsWith(FILE) && name.endsWith(".json") }?.sorted(),
    )
  }

  @Test
  fun `labels shots with their state and names the files after the variant`() {
    ExplorePage("Harness", mapOf("Off" to false, "On" to true), walk = { shot("Shown") })
        .render(Variant("Explore harness test", "") { Box(Modifier.size(40.dp).exploredPart()) })

    assertEquals(
        listOf("01-off-shown.png", "02-on-shown.png"),
        File(out, FILE).list()?.sorted(),
    )
  }

  @Test
  fun `reports every variant that fails`() {
    val cut = { name: String ->
      Variant<Unit>(name, "") {
        Text("Don't suggest again", Modifier.width(40.dp).exploredPart(), maxLines = 1)
      }
    }

    val error =
        assertThrows(MultipleFailureException::class.java) {
          ExplorePage("Harness", mapOf("Only" to Unit))
              .render(cut("Explore harness test A"), cut("Explore harness test B"))
        }

    assertEquals(
        listOf("Explore harness test A", "Explore harness test B"),
        error.failures.map { it.message.orEmpty().substringBefore(":") },
    )
  }

  @Test
  fun `fails when the languages focus different controls`() {
    val error =
        assertThrows(AssertionError::class.java) {
          explore(walk = { shot("Start") }) { Buttons(start = localized("One", "Two")) }
        }

    assertTrue(
        error.message,
        "English and Estonian focus different controls: \"Start\" on One, \"Start\" on Two" in
            error.message.orEmpty(),
    )
  }

  @Test
  fun `focusOn reaches the marked control from any start`() {
    val focused = mutableListOf<String>()
    explore(
        walk = {
          focusOn("goal")
          focused += composeTestRule.onNode(isFocused()).fetchSemanticsNode().name()
          shot("Goal")
        },
    ) {
      Buttons(start = localized("One", "Four"))
    }

    assertEquals(listOf("Three", "Three"), focused)
  }

  @Test
  fun `focusOn fails when no key moves focus toward the target`() {
    val error =
        assertThrows(AssertionError::class.java) {
          explore(walk = { focusOn("goal") }) {
            Row(Modifier.padding(200.dp).exploredPart()) {
              val requester = remember { FocusRequester() }
              AppButton("One", {}, Modifier.focusRequester(requester))
              Box(Modifier.padding(start = 200.dp).size(40.dp).exploreTarget("goal"))
              LaunchedEffect(Unit) { requester.requestFocus() }
            }
          }
        }

    assertTrue(
        error.message,
        "focusOn(\"goal\"): no D-pad key moves focus from One" in error.message.orEmpty(),
    )
  }

  @Test
  fun `focusOn fails when nothing carries the target`() {
    val error =
        assertThrows(AssertionError::class.java) {
          explore(walk = { focusOn("missing") }) { Buttons(start = "One") }
        }

    assertTrue(error.message, "0 nodes are marked with" in error.message.orEmpty())
  }

  @Test
  fun `walkDown shoots each control down a column`() {
    explore(walk = { walkDown() }) {
      Column(Modifier.padding(200.dp).exploredPart()) {
        val requester = remember { FocusRequester() }
        AppButton("One", {}, Modifier.focusRequester(requester))
        AppButton("Two", {})
        LaunchedEffect(Unit) { requester.requestFocus() }
      }
    }

    assertEquals(
        listOf("01-start-one.png", "02-two-focused.png"),
        File(out, FILE).list()?.sorted(),
    )
  }

  @Test
  fun `renders drawables alone at rest and focused, in English only when nothing differs`() {
    exploreComponents(
        "Harness",
        mapOf("Watchlist" to R.drawable.ic_bookmark_add, "Saved" to R.drawable.ic_bookmark_added),
        Variant(NAME, "Round buttons.") { icon -> RoundIconButton(icon, "Watchlist", {}) },
    )

    val cell = maxOf(48 * 2 + 2 * 32, ContactSheet.labelWidth("Watchlist"))
    val rows =
        listOf("$FILE/01-watchlist.png", "$FILE/02-saved.png").map { row ->
          BitmapFactory.decodeFile(File(out, row).path).also {
            assertEquals(2 * cell + 3 * GAP, it.width)
            assertEquals(LABEL + 160 + 2 * GAP, it.height)
          }
        }
    val (rest, focused) =
        rows.first().let { row -> listOf(GAP, 2 * GAP + cell).map { row.shotPixels(it, cell) } }
    assertTrue(Palette.Ice.toArgb() !in rest)
    assertTrue(Palette.Ice.toArgb() in focused)
    assertTrue(!rest.contentEquals(rows.last().shotPixels(GAP, cell)))
    val sheet = BitmapFactory.decodeFile(File(out, "$FILE.png").path)
    assertEquals(2 * cell + 3 * GAP, sheet.width)
    assertEquals(2 * (LABEL + 160) + 3 * GAP, sheet.height)
  }

  @Test
  fun `renders Estonian cells only for a variant whose shots differ by language`() {
    exploreComponents(
        "Harness",
        mapOf("Only" to Unit),
        Variant("$NAME text", "") {
          AppButton(localized("Hi", "Tere"), {}, Modifier.width(120.dp))
        },
        Variant("$NAME icon", "") {
          RoundIconButton(R.drawable.ic_bookmark_add, localized("Hi", "Tere"), {})
        },
    )

    val cell = maxOf(120 * 2 + 2 * 32, ContactSheet.labelWidth("Estonian, focused"))
    val text = BitmapFactory.decodeFile(File(out, "$FILE-text/01-only.png").path)
    assertEquals(4 * cell + 5 * GAP, text.width)
    assertTrue(
        !text.shotPixels(GAP, cell).contentEquals(text.shotPixels(GAP + 2 * (cell + GAP), cell)),
    )
    val icon = BitmapFactory.decodeFile(File(out, "$FILE-icon/01-only.png").path)
    assertEquals(2 * cell + 3 * GAP, icon.width)
    assertEquals(text.height, icon.height)
  }

  @Test
  fun `fails a component with nothing that takes focus`() {
    val error =
        assertThrows(AssertionError::class.java) {
          exploreComponents("Harness", mapOf("Only" to Unit), Variant(NAME, "") { Text("Hi") })
        }

    assertTrue(
        error.message,
        error.message.orEmpty().startsWith("$NAME: nothing in it takes focus"),
    )
  }

  @Test
  fun `renders Estonian inside a dialog`() {
    val shown = labelsShown {
      AppDialog(onClose = {}, title = "Dialog") {
        Text(localized("Hello", "Tere"), Modifier.testTag("label").exploredPart())
      }
    }

    assertEquals(listOf("Hello", "Tere"), shown)
  }

  @Test
  fun `renders English then Estonian`() {
    val shown = labelsShown {
      Box(Modifier.fillMaxSize()) {
        Text(
            "${stringResource(R.string.result_roll_again)} / ${localized("Hello", "Tere")}",
            Modifier.offset(100.dp, 100.dp).testTag("label").exploredPart(),
        )
      }
    }

    assertEquals(listOf("Roll again / Hello", "Soovita uuesti / Tere"), shown)
  }

  private fun labelsShown(content: @Composable () -> Unit): List<String> {
    val shown = mutableListOf<String>()
    explore(
        walk = {
          walkRight()
          shown += labelShown()
        },
        content = content,
    )
    return shown
  }

  private fun labelShown(): String =
      composeTestRule
          .onNodeWithTag("label")
          .fetchSemanticsNode()
          .config[SemanticsProperties.Text]
          .joinToString()

  private fun explore(
      walk: ExploreSteps.(Unit) -> Unit = { walkRight() },
      content: @Composable () -> Unit,
  ) =
      ExplorePage("Harness", mapOf("Only" to Unit), walk = walk)
          .render(Variant(NAME, "A box to crop to.") { content() })
}

private const val NAME = "Explore harness test"
private const val FILE = "explore-harness-test"
private val EDGE_WIDTH = 120.dp

private fun Bitmap.shotPixels(left: Int, width: Int): IntArray {
  val shotHeight = height - LABEL - 2 * GAP
  return IntArray(width * shotHeight).also {
    getPixels(it, 0, width, left, GAP + LABEL, width, shotHeight)
  }
}

private fun sha256(file: File): String =
    MessageDigest.getInstance("SHA-256").digest(file.readBytes()).toHexString()

@Composable
private fun Buttons(start: String) {
  val requesters = remember { List(4) { FocusRequester() } }
  val names = listOf("One", "Two", "Three", "Four")
  Column(Modifier.padding(200.dp).exploredPart()) {
    names.chunked(2).forEachIndexed { row, pair ->
      Row {
        pair.forEachIndexed { column, name ->
          val index = row * 2 + column
          val target = if (name == "Three") Modifier.exploreTarget("goal") else Modifier
          AppButton(name, {}, target.focusRequester(requesters[index]))
        }
      }
    }
  }
  LaunchedEffect(start) { requesters[names.indexOf(start)].requestFocus() }
}

@Composable
private fun Edge(left: Dp) {
  val requester = remember { FocusRequester() }
  Box(Modifier.fillMaxSize()) {
    AppButton(
        "Edge",
        {},
        Modifier.offset(left, 200.dp).width(EDGE_WIDTH).exploredPart().focusRequester(requester),
    )
  }
  LaunchedEffect(Unit) { requester.requestFocus() }
}

@Composable
private fun FocusedPartWithoutRing() {
  val requester = remember { FocusRequester() }
  Box(Modifier.fillMaxSize()) {
    Box(
        Modifier.offset(100.dp, 100.dp)
            .size(40.dp)
            .exploredPart()
            .focusRequester(requester)
            .focusable(),
    )
  }
  LaunchedEffect(Unit) { requester.requestFocus() }
}
