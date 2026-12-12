package com.rasmuskard.whatwatch.ui

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.ui.component.AppButton
import com.rasmuskard.whatwatch.ui.component.AppDialog
import com.rasmuskard.whatwatch.ui.component.cutByDesign
import com.rasmuskard.whatwatch.ui.component.focusReach
import com.rasmuskard.whatwatch.ui.screenshot.PosterScreenshotTest
import com.rasmuskard.whatwatch.ui.screenshot.saveScreenshot
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ShotChecksTest : PosterScreenshotTest() {

  @Test
  fun `fails a shot whose text is cut short`() {
    show {
      Text(
          "Don't suggest again",
          Modifier.width(40.dp),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
      )
    }

    val error = assertThrows(AssertionError::class.java) { checkTopWindow() }

    assertTrue(error.message, "text cut short" in error.message.orEmpty())
    assertTrue(error.message, "Don't suggest again" in error.message.orEmpty())
  }

  @Test
  fun `passes text cut short by design`() {
    show {
      Text(
          "Don't suggest again",
          Modifier.width(40.dp).cutByDesign(),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
      )
    }

    checkTopWindow()
  }

  @Test
  fun `saveScreenshot fails a shot with a control outside the safe area`() {
    show { Box(Modifier.size(40.dp).focusable()) }

    val error = assertThrows(AssertionError::class.java) { composeTestRule.saveScreenshot(SHOT) }

    assertTrue(
        error.message,
        error.message.orEmpty().startsWith("$SHOT: controls outside the safe area"),
    )
  }

  @Test
  fun `fails a shot whose focused control shows no ring`() {
    show { FocusedWithoutRing() }

    val error = assertThrows(AssertionError::class.java) { checkTopWindow() }

    assertTrue(error.message, "Ice pixels" in error.message.orEmpty())
  }

  @Test
  fun `passes a focused surface that covers its whole window`() {
    show {
      val requester = remember { FocusRequester() }
      Box(Modifier.fillMaxSize().focusRequester(requester).focusable())
      LaunchedEffect(Unit) { requester.requestFocus() }
    }

    checkTopWindow()
  }

  @Test
  fun `fails a focused control whose ring reaches past the safe area`() {
    show { Edge(48.dp) }

    val error = assertThrows(AssertionError::class.java) { checkTopWindow() }

    assertTrue(error.message, "outside the safe area: [Edge]" in error.message.orEmpty())
  }

  @Test
  fun `passes a focused control whose ring ends at the safe area`() {
    show { Edge(48.dp + focusReach(EDGE_WIDTH)) }

    checkTopWindow()
  }

  @Test
  fun `passes a row half scrolled out of its clip`() {
    show {
      Column(
          Modifier.fillMaxSize()
              .padding(horizontal = 48.dp, vertical = 27.dp)
              .verticalScroll(rememberScrollState())
              .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        repeat(3) { AppButton("Row $it", {}, Modifier.height(200.dp)) }
      }
    }

    checkTopWindow()
  }

  @Test
  fun `passes a control a rounding pixel past the safe area`() {
    show {
      val inside = remember { FocusRequester() }
      Box(Modifier.fillMaxSize()) {
        AppButton("Edge", {}, Modifier.offset(47.5.dp, 100.dp))
        AppButton("Inside", {}, Modifier.offset(400.dp, 100.dp).focusRequester(inside))
      }
      LaunchedEffect(Unit) { inside.requestFocus() }
    }

    checkTopWindow()
  }

  @Test
  fun `checks the ring only in the top window`() {
    show {
      FocusedWithoutRing()
      AppDialog(onClose = {}, title = "Over") { focus ->
        AppButton("Over", {}, Modifier.focusRequester(focus))
        LaunchedEffect(Unit) { focus.requestFocus() }
      }
    }
    composeTestRule.focusDialogWindow()

    composeTestRule.assertShotChecks(SemanticsMatcher("any node") { true }, "every window")
  }

  private fun show(content: @Composable () -> Unit) {
    composeTestRule.setContent { AppTheme { content() } }
    composeTestRule.waitForIdle()
  }

  private fun checkTopWindow() =
      composeTestRule.assertShotChecks(composeTestRule.inTopWindow(), "the top window")
}

private const val SHOT = "shot-checks-test"
private val EDGE_WIDTH = 120.dp

@Composable
private fun Edge(left: Dp) {
  val requester = remember { FocusRequester() }
  Box(Modifier.fillMaxSize()) {
    AppButton("Edge", {}, Modifier.offset(left, 200.dp).width(EDGE_WIDTH).focusRequester(requester))
  }
  LaunchedEffect(Unit) { requester.requestFocus() }
}

@Composable
private fun FocusedWithoutRing() {
  val requester = remember { FocusRequester() }
  Box(Modifier.fillMaxSize()) {
    Box(Modifier.offset(100.dp, 100.dp).size(40.dp).focusRequester(requester).focusable())
  }
  LaunchedEffect(Unit) { requester.requestFocus() }
}
