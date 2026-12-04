package com.rasmuskard.whatwatch.ui.filters

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rasmuskard.whatwatch.data.FilterPreset
import com.rasmuskard.whatwatch.data.FilterPresetStore
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.LastFiltersStore
import com.rasmuskard.whatwatch.data.Release
import com.rasmuskard.whatwatch.data.ReleaseRepository
import com.rasmuskard.whatwatch.data.TitleRepository
import com.rasmuskard.whatwatch.data.getOrNull
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FiltersUiState(
    val filters: Filters = Filters.Default,
    val presets: List<FilterPreset> = emptyList(),
    /** How many titles match [filters]; null until known, and when it could not be fetched. */
    val matchCount: Int? = null,
    /** The latest release when it is newer than this build; null when not, or not known. */
    val newerRelease: Release? = null,
) {
  val canSavePreset: Boolean
    get() = filters != Filters.Default && presets.none { it.filters == filters }
}

@HiltViewModel
class FiltersViewModel
@Inject
constructor(
    private val presetStore: FilterPresetStore,
    private val titles: TitleRepository,
    private val lastFiltersStore: LastFiltersStore,
    private val releases: ReleaseRepository,
) : ViewModel() {
  private val state =
      MutableStateFlow(
          FiltersUiState(
              filters = lastFiltersStore.filters() ?: Filters.Default,
              presets = presetStore.presets(),
          ),
      )
  val uiState: StateFlow<FiltersUiState> = state.asStateFlow()

  init {
    viewModelScope.launch {
      val release = releases.newerRelease().getOrNull()
      state.update { it.copy(newerRelease = release) }
    }
    viewModelScope.launch {
      state
          .map { it.filters }
          .distinctUntilChanged()
          .collectLatest { filters ->
            delay(MATCH_COUNT_DEBOUNCE_MILLIS)
            val count = titles.matchCount(filters).getOrNull()
            state.update { if (it.filters == filters) it.copy(matchCount = count) else it }
          }
    }
  }

  fun update(filters: Filters) {
    lastFiltersStore.save(filters)
    state.update {
      if (it.filters == filters) it else it.copy(filters = filters, matchCount = null)
    }
  }

  fun savePreset() {
    if (!state.value.canSavePreset) return
    val updated = presetStore.add(state.value.filters)
    state.update { it.copy(presets = updated) }
  }

  fun loadPreset(preset: FilterPreset) = update(preset.filters)

  fun deletePreset(preset: FilterPreset) {
    val updated = presetStore.delete(preset.id)
    state.update { it.copy(presets = updated) }
  }
}

private const val MATCH_COUNT_DEBOUNCE_MILLIS = 300L
