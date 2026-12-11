package com.rasmuskard.whatwatch.ui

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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.ui.component.AppButton
import com.rasmuskard.whatwatch.ui.component.AppDialog
import com.rasmuskard.whatwatch.ui.component.cutByDesign
import com.rasmuskard.whatwatch.ui.component.focusReach
import com.rasmuskard.whatwatch.ui.screenshot.saveScreenshot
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

class ExploreHarnessTest : ExploreHarness() {
  private val variant = Variant("explore-harness-test", "Harness", "A box to crop to.")
  private val out = File("build/outputs/explore")

  @After
  fun deleteOutputs() {
    out.listFiles { file -> file.name.startsWith("${variant.file}.") }?.forEach { it.delete() }
    File(out, variant.file).deleteRecursively()
  }

  @Test
  fun `fails a shot whose text is cut short`() {
    val error =
        assertThrows(AssertionError::class.java) {
          composeTestRule.explore(variant) {
            Text(
                "Don't suggest again",
                Modifier.width(40.dp).exploredPart(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
          }
        }

    assertTrue(error.message, error.message.orEmpty().startsWith("\"Start: nothing\" in English"))
    assertTrue(error.message, "Don't suggest again" in error.message.orEmpty())
  }

  @Test
  fun `passes text cut short by design`() {
    composeTestRule.explore(variant) {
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
          composeTestRule.saveScreenshot(variant.file)
        }

    assertTrue(error.message, error.message.orEmpty().startsWith("${variant.file}: controls"))
  }

  @Test
  fun `writes the failing frame and names it`() {
    val error =
        assertThrows(AssertionError::class.java) {
          composeTestRule.explore(variant) {
            Text("Don't suggest again", Modifier.width(40.dp).exploredPart(), maxLines = 1)
          }
        }

    val frame = File(out, "${variant.file}.failed-en-start-nothing.png")
    assertTrue(error.message, frame.absolutePath in error.message.orEmpty())
    val pixels = BitmapFactory.decodeFile(frame.path)
    assertEquals(1920 + 2 * 32, pixels.width)
    assertEquals(48 + 1080 + 2 * 32, pixels.height)
  }

  @Test
  fun `fails a shot with a control outside the safe area`() {
    val error =
        assertThrows(AssertionError::class.java) {
          composeTestRule.explore(variant) {
            Box(Modifier.exploredPart()) { Box(Modifier.size(40.dp).focusable()) }
          }
        }

    assertTrue(error.message, "outside the safe area" in error.message.orEmpty())
  }

  @Test
  fun `fails a shot whose focused control shows no ring`() {
    val error =
        assertThrows(AssertionError::class.java) {
          composeTestRule.explore(variant) {
            FocusedPartWithoutRing()
          }
        }

    assertTrue(error.message, error.message.orEmpty().startsWith("\"Start: unnamed\" in English"))
    assertTrue(error.message, "Ice pixels" in error.message.orEmpty())
  }

  @Test
  fun `passes a focused surface that covers its whole window`() {
    composeTestRule.explore(variant) {
      val requester = remember { FocusRequester() }
      Box(Modifier.fillMaxSize().exploredPart().focusRequester(requester).focusable())
      LaunchedEffect(Unit) { requester.requestFocus() }
    }
  }

  @Test
  fun `fails a focused control whose ring reaches past the safe area`() {
    val error =
        assertThrows(AssertionError::class.java) {
          composeTestRule.explore(variant) { Edge(48.dp) }
        }

    assertTrue(error.message, "outside the safe area: [Edge]" in error.message.orEmpty())
  }

  @Test
  fun `passes a focused control whose ring ends at the safe area`() {
    composeTestRule.explore(variant) { Edge(48.dp + focusReach(EDGE_WIDTH)) }
  }

  @Test
  fun `passes a row half scrolled out of its clip`() {
    composeTestRule.explore(variant) {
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
    composeTestRule.explore(variant) {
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
    composeTestRule.explore(variant) {
      FocusedPartWithoutRing()
      AppDialog(onClose = {}, title = "Over") { focus ->
        AppButton("Over", {}, Modifier.focusRequester(focus))
        LaunchedEffect(Unit) { focus.requestFocus() }
      }
    }
  }

  @Test
  fun `shoots a dialog`() {
    composeTestRule.explore(variant) {
      AppDialog(onClose = {}, title = "Dialog") { focus ->
        Column(Modifier.exploredPart()) {
          AppButton("Shown", {}, Modifier.focusRequester(focus))
          Box(Modifier.size(40.dp).background(Color.Red))
        }
        LaunchedEffect(Unit) { focus.requestFocus() }
      }
    }

    val row = BitmapFactory.decodeFile(File(out, "${variant.file}/01-start-shown.png").path)
    val pixels = IntArray(row.width * row.height)
    row.getPixels(pixels, 0, row.width, 0, 0, row.width, row.height)
    assertTrue(android.graphics.Color.RED in pixels)
  }

  @Test
  fun `keys and shoots a dialog over a dialog`() {
    val clicked = mutableListOf<String>()
    composeTestRule.explore(variant, extra = { press(Key.DirectionCenter) }) {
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
          composeTestRule.explore(variant) { Box(Modifier.size(40.dp)) }
        }

    assertTrue(error.message, "0 nodes are marked" in error.message.orEmpty())
  }

  @Test
  fun `writes the sheet, a file per row around the part and the sidecar`() {
    composeTestRule.explore(variant, extra = { shot("Second state") }) {
      Box(Modifier.fillMaxSize()) {
        Box(Modifier.offset(100.dp, 100.dp).size(200.dp, 50.dp).exploredPart())
      }
    }

    val sheet = BitmapFactory.decodeFile(File(out, "${variant.file}.png").path)
    assertEquals(2 * 1920 + 3 * 32, sheet.width)
    assertEquals(2 * (48 + 1080) + 3 * 32, sheet.height)
    val rows = listOf("${variant.file}/01-start-nothing.png", "${variant.file}/02-second-state.png")
    for (row in rows) {
      val png = BitmapFactory.decodeFile(File(out, row).path)
      assertEquals(2 * (400 + 2 * 32) + 3 * 32, png.width)
      assertEquals(48 + (100 + 2 * 32) + 2 * 32, png.height)
    }
    val sidecar = Json.parseToJsonElement(File(out, "${variant.file}.json").readText()).jsonObject
    assertEquals(
        mapOf(
            "sheet" to "explore-harness-test.png",
            "name" to "Harness",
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
    composeTestRule.explore(
        variant,
        extra = {
          shown +=
              composeTestRule
                  .onNodeWithTag("label")
                  .fetchSemanticsNode()
                  .config[SemanticsProperties.Text]
                  .joinToString()
        },
        content = content,
    )
    return shown
  }
}

private val EDGE_WIDTH = 120.dp

private fun sha256(file: File): String =
    MessageDigest.getInstance("SHA-256").digest(file.readBytes()).toHexString()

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
