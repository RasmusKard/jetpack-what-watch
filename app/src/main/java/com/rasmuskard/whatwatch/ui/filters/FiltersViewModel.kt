package com.rasmuskard.whatwatch.ui.filters

import androidx.lifecycle.ViewModel
import com.rasmuskard.whatwatch.data.FilterPreset
import com.rasmuskard.whatwatch.data.FilterPresetStore
import com.rasmuskard.whatwatch.data.Filters
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class FiltersUiState(
    val filters: Filters = Filters.Default,
    val presets: List<FilterPreset> = emptyList(),
)

@HiltViewModel
class FiltersViewModel @Inject constructor(private val presetStore: FilterPresetStore) :
    ViewModel() {
  private val state = MutableStateFlow(FiltersUiState(presets = presetStore.presets()))
  val uiState: StateFlow<FiltersUiState> = state.asStateFlow()

  fun update(filters: Filters) {
    state.update { it.copy(filters = filters) }
  }

  fun savePreset() {
    val updated = presetStore.add(state.value.filters)
    state.update { it.copy(presets = updated) }
  }

  fun loadPreset(preset: FilterPreset) {
    state.update { it.copy(filters = preset.filters) }
  }
}
