package com.rasmuskard.whatwatch.ui.filters

import android.graphics.Bitmap
import android.os.Looper
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.rasmuskard.whatwatch.data.ApiResult
import com.rasmuskard.whatwatch.data.DataModule
import com.rasmuskard.whatwatch.data.FakeTitleRepository
import com.rasmuskard.whatwatch.data.FilterPresetStore
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.InMemoryLastFiltersStore
import com.rasmuskard.whatwatch.data.clearedPreferences
import com.rasmuskard.whatwatch.ui.pressRemote
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import com.rasmuskard.whatwatch.update.testAppUpdater
import java.time.Duration
import org.junit.Rule
import org.robolectric.Shadows.shadowOf

abstract class FiltersScreenHarness {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  protected val store =
      FilterPresetStore(clearedPreferences("filter_presets_vm"), DataModule.json())
  protected val lastFilters = InMemoryLastFiltersStore()
  protected val titles = FakeTitleRepository()
  protected val viewModel = FiltersViewModel(store, titles, lastFilters, testAppUpdater())
  protected val rolled = mutableListOf<Filters>()

  protected fun showScreen(fontScale: Float = 1f) {
    composeTestRule.setContent {
      DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
        AppTheme {
          FiltersRoute(
              onRoll = { rolled += it },
              onOpenSettings = {},
              viewModel = viewModel,
          )
        }
      }
    }
  }

  /** Saves each of [presets] as a preset, then sets the filters back to [Filters.Default]. */
  protected fun savePresets(vararg presets: Filters) {
    presets.forEach {
      viewModel.update(it)
      viewModel.savePreset()
    }
    viewModel.update(Filters.Default)
  }

  protected fun press(keys: List<Key>) = keys.forEach { composeTestRule.pressRemote(it) }

  /** The fill colour just inside the left edge of the button that shows [text]. */
  protected fun fillOf(text: String, pixels: Bitmap): Int =
      fillOf(composeTestRule.onNodeWithText(text), pixels)

  /** The fill colour just inside the left edge of [node]. */
  protected fun fillOf(node: SemanticsNodeInteraction, pixels: Bitmap): Int {
    val bounds = node.getUnclippedBoundsInRoot()
    return pixels.getPixel(
        ((bounds.left + 6.dp).value * 2).toInt(),
        ((bounds.top + bounds.bottom).value).toInt(),
    )
  }

  protected fun answerCount(result: ApiResult<Int>) {
    titles.respondCount(result)
    shadowOf(Looper.getMainLooper()).idleFor(MATCH_COUNT_DEBOUNCE)
    composeTestRule.waitForIdle()
  }
}

private val MATCH_COUNT_DEBOUNCE = Duration.ofMillis(300)
