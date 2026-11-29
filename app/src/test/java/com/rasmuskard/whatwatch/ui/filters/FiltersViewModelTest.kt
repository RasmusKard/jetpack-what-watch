package com.rasmuskard.whatwatch.ui.filters

import com.rasmuskard.whatwatch.data.Bounds
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.InMemoryFilterPresetStore
import com.rasmuskard.whatwatch.data.TitleKinds
import org.junit.Assert.assertEquals
import org.junit.Test

class FiltersViewModelTest {
  private val store = InMemoryFilterPresetStore()
  private val viewModel = FiltersViewModel(store)

  @Test
  fun `starts at both kinds, rating 5_0 and up, 1965 and later, 5 000 votes and up, no presets`() {
    assertEquals(
        FiltersUiState(
            filters =
                Filters(
                    kinds = TitleKinds.Both,
                    ratingTenths = Bounds(min = 50, max = null),
                    years = Bounds(min = 1965, max = null),
                    minVotes = 5_000,
                    genres = emptyMap(),
                ),
            presets = emptyList(),
        ),
        viewModel.uiState.value,
    )
  }

  @Test
  fun `saves the current filters as presets numbered in order and writes them to the store`() {
    viewModel.update(Filters.Default.copy(minVotes = 10_000))
    viewModel.savePreset()
    viewModel.update(Filters.Default.copy(minVotes = 50_000))
    viewModel.savePreset()

    val presets = viewModel.uiState.value.presets
    assertEquals(listOf(1, 2), presets.map { it.id })
    assertEquals(listOf(10_000, 50_000), presets.map { it.filters.minVotes })
    assertEquals(presets, store.presets())
  }

  @Test
  fun `loads a preset's filters and keeps every preset`() {
    viewModel.savePreset()
    val preset = viewModel.uiState.value.presets.single()
    viewModel.update(Filters.Default.copy(kinds = TitleKinds.Shows))

    viewModel.loadPreset(preset)

    assertEquals(Filters.Default, viewModel.uiState.value.filters)
    assertEquals(listOf(preset), viewModel.uiState.value.presets)
  }
}
