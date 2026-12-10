package com.rasmuskard.whatwatch.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import java.io.File
import kotlinx.serialization.json.Json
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
    listOf("png", "part.png", "json").forEach { File(out, "${variant.file}.$it").delete() }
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
        }

    assertTrue(error.message, error.message.orEmpty().startsWith("\"Start: unnamed\" in English"))
    assertTrue(error.message, "Ice pixels" in error.message.orEmpty())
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
  fun `writes the sheet, the strip around the part and the sidecar`() {
    composeTestRule.explore(variant) {
      Box(Modifier.fillMaxSize()) {
        Box(Modifier.offset(100.dp, 100.dp).size(200.dp, 50.dp).exploredPart())
      }
    }

    val sheet = BitmapFactory.decodeFile(File(out, "${variant.file}.png").path)
    assertEquals(2 * 1920 + 3 * 32, sheet.width)
    assertEquals(48 + 1080 + 2 * 32, sheet.height)
    val strip = BitmapFactory.decodeFile(File(out, "${variant.file}.part.png").path)
    assertEquals(2 * (400 + 2 * 32) + 3 * 32, strip.width)
    assertEquals(48 + (100 + 2 * 32) + 2 * 32, strip.height)
    val sidecar = Json.parseToJsonElement(File(out, "${variant.file}.json").readText()).jsonObject
    assertEquals(
        mapOf(
            "sheet" to "explore-harness-test.png",
            "strip" to "explore-harness-test.part.png",
            "name" to "Harness",
            "about" to "A box to crop to.",
        ),
        sidecar.mapValues { it.value.jsonPrimitive.content },
    )
  }

  @Test
  fun `renders English then Estonian`() {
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
    ) {
      Box(Modifier.fillMaxSize()) {
        Text(
            "${stringResource(R.string.result_roll_again)} / ${localized("Hello", "Tere")}",
            Modifier.offset(100.dp, 100.dp).testTag("label").exploredPart(),
        )
      }
    }

    assertEquals(listOf("Roll again / Hello", "Soovita uuesti / Tere"), shown)
  }
}
