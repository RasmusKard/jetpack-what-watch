package com.rasmuskard.whatwatch.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rasmuskard.whatwatch.data.CatalogItem
import com.rasmuskard.whatwatch.data.CatalogRepository
import com.rasmuskard.whatwatch.ui.WhileUiSubscribed
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface HomeUiState {
  data object Loading : HomeUiState

  data class Success(val items: List<CatalogItem>) : HomeUiState
}

@HiltViewModel
class HomeViewModel @Inject constructor(repository: CatalogRepository) : ViewModel() {
  val uiState: StateFlow<HomeUiState> =
      repository
          .items()
          .map(HomeUiState::Success)
          .stateIn(viewModelScope, WhileUiSubscribed, HomeUiState.Loading)
}
