package com.rasmuskard.whatwatch.ui.filters

import androidx.lifecycle.ViewModel
import com.rasmuskard.whatwatch.data.Filters
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@HiltViewModel
class FiltersViewModel @Inject constructor() : ViewModel() {
  private val editedFilters = MutableStateFlow(Filters.Default)
  val filters: StateFlow<Filters> = editedFilters.asStateFlow()

  fun update(filters: Filters) {
    editedFilters.value = filters
  }

  fun reset() {
    editedFilters.value = Filters.Default
  }
}
