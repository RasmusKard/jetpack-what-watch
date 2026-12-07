package com.rasmuskard.whatwatch.ui.filters

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rasmuskard.whatwatch.data.FilterPreset
import com.rasmuskard.whatwatch.data.FilterPresetStore
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.LastFiltersStore
import com.rasmuskard.whatwatch.data.TitleRepository
import com.rasmuskard.whatwatch.data.getOrNull
import com.rasmuskard.whatwatch.update.AppUpdater
import com.rasmuskard.whatwatch.update.AvailableUpdate
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FiltersUiState(
    val filters: Filters = Filters.Default,
    val presets: List<FilterPreset> = emptyList(),
    /** How many titles match [filters]; null until known, and when it could not be fetched. */
    val matchCount: Int? = null,
    /** A release newer than this build; null when there is none, or it is not known yet. */
    val update: AvailableUpdate? = null,
) {
  val canSavePreset: Boolean
    get() = filters != Filters.Default && presets.none { it.filters == filters }

  val canReset: Boolean
    get() = filters != Filters.Default
}

@HiltViewModel
class FiltersViewModel
@Inject
constructor(
    private val presetStore: FilterPresetStore,
    private val titles: TitleRepository,
    private val lastFiltersStore: LastFiltersStore,
    private val updater: AppUpdater,
) : ViewModel() {
  private val restored = lastFiltersStore.filters() ?: Filters.Default
  private val state =
      MutableStateFlow(FiltersUiState(filters = restored, presets = presetStore.presets()))
  val uiState: StateFlow<FiltersUiState> = state.asStateFlow()
  private var unsaved: Filters? = null

  init {
    viewModelScope.launch {
      updater.state.collect { update -> state.update { it.copy(update = update) } }
    }
    viewModelScope.launch {
      state
          .map { it.filters }
          .distinctUntilChanged()
          .collectLatest { filters ->
            delay(FILTERS_DEBOUNCE_MILLIS)
            val count = titles.matchCount(filters).getOrNull()
            state.update { if (it.filters == filters) it.copy(matchCount = count) else it }
          }
    }
    viewModelScope.launch {
      state
          .map { it.filters }
          .distinctUntilChanged()
          .dropWhile { it == restored }
          .collectLatest { filters ->
            unsaved = filters
            delay(FILTERS_DEBOUNCE_MILLIS)
            lastFiltersStore.save(filters)
            unsaved = null
          }
    }
  }

  fun update(filters: Filters) = update { filters }

  /** Applies [change] to the current filters; the count becomes unknown if they change. */
  fun update(change: (Filters) -> Filters) {
    state.update {
      val filters = change(it.filters)
      if (it.filters == filters) it else it.copy(filters = filters, matchCount = null)
    }
  }

  fun savePreset() {
    if (!state.value.canSavePreset) return
    val updated = presetStore.add(state.value.filters)
    state.update { it.copy(presets = updated) }
  }

  fun installUpdate() = updater.install()

  fun loadPreset(preset: FilterPreset) = update(preset.filters)

  fun deletePreset(preset: FilterPreset) {
    val updated = presetStore.delete(preset.id)
    state.update { it.copy(presets = updated) }
  }

  override fun onCleared() {
    unsaved?.let(lastFiltersStore::save)
  }
}

private const val FILTERS_DEBOUNCE_MILLIS = 300L
