package com.rasmuskard.whatwatch.ui.filters

import android.os.Looper
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.rasmuskard.whatwatch.FakeImageLoaderRule
import com.rasmuskard.whatwatch.data.ApiResult
import com.rasmuskard.whatwatch.data.FakeTitleRepository
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.InMemoryFilterPresetStore
import com.rasmuskard.whatwatch.data.InMemoryLastFiltersStore
import com.rasmuskard.whatwatch.ui.pressRemote
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import java.time.Duration
import org.junit.Rule
import org.robolectric.Shadows.shadowOf

/** The filters screen driven by remote keys, with in-memory stores and no poster wall images. */
abstract class FiltersScreenHarness {
  @get:Rule
  val composeTestRule = createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))

  @get:Rule val noWallFromApi = FakeImageLoaderRule(fails = { true })

  protected val store = InMemoryFilterPresetStore()
  protected val lastFilters = InMemoryLastFiltersStore()
  protected val titles = FakeTitleRepository()
  protected val viewModel = FiltersViewModel(store, titles, lastFilters)
  protected val rolled = mutableListOf<Filters>()

  protected fun showScreen() {
    composeTestRule.setContent {
      AppTheme { FiltersRoute(onRoll = { rolled += it }, viewModel = viewModel) }
    }
  }

  protected fun press(keys: List<Key>) = keys.forEach { composeTestRule.pressRemote(it) }

  protected fun answerCount(result: ApiResult<Int>) {
    titles.respondCount(result)
    shadowOf(Looper.getMainLooper()).idleFor(MATCH_COUNT_DEBOUNCE)
    composeTestRule.waitForIdle()
  }
}

private val MATCH_COUNT_DEBOUNCE = Duration.ofMillis(300)
