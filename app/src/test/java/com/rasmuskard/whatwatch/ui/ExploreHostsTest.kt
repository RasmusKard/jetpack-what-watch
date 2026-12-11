package com.rasmuskard.whatwatch.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.sampleTitles
import com.rasmuskard.whatwatch.ui.component.AppButton
import com.rasmuskard.whatwatch.ui.component.RoundIconButton
import java.io.File
import org.junit.After
import org.junit.Test

class ExploreHostsTest : ExploreHarness() {
  @After
  fun deleteOutputs() {
    File("build/outputs/explore")
        .listFiles { file -> file.name.startsWith(FILE) }
        ?.forEach {
          it.deleteRecursively()
        }
  }

  @Test
  fun `renders a variant in the title page with the sample title`() {
    ExplorePage(
            "Hosts",
            mapOf("Only" to Unit),
            walk = {
              composeTestRule
                  .onNodeWithText(checkNotNull(sampleTitles.first().plot))
                  .assertIsDisplayed()
              walkRight()
            },
        )
        .render(
            Variant("$FILE title page", "") {
              TitlePageHost {
                val requester = remember { FocusRequester() }
                RoundIconButton(
                    R.drawable.ic_bookmark_add,
                    "Watchlist",
                    {},
                    Modifier.exploredPart().focusRequester(requester),
                )
                LaunchedEffect(Unit) { requester.requestFocus() }
              }
            },
        )
  }

  @Test
  fun `renders a variant as the settings list beside the real rail and details`() {
    ExplorePage(
            "Hosts",
            mapOf("Only" to Unit),
            walk = {
              press(Key.DirectionDown)
              focusOn("first")
              composeTestRule.onAllNodes(hasText(sampleTitles.first().name)).assertCountEquals(2)
              shot("Row focused")
            },
        )
        .render(
            Variant("$FILE settings", "") {
              SettingsHost { state ->
                Column(Modifier.exploredPart()) {
                  state.lists.of(state.shownTab).forEachIndexed { index, title ->
                    val target = if (index == 0) Modifier.exploreTarget("first") else Modifier
                    AppButton(
                        title.name,
                        {},
                        target.fillMaxWidth().onFocusChanged {
                          if (it.isFocused) state.focused = title
                        },
                    )
                  }
                }
              }
            },
        )
  }
}

private const val FILE = "explore-hosts-test"
