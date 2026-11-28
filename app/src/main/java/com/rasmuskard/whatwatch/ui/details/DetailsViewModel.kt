package com.rasmuskard.whatwatch.ui.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rasmuskard.whatwatch.data.CatalogItem
import com.rasmuskard.whatwatch.data.CatalogRepository
import com.rasmuskard.whatwatch.navigation.Route
import com.rasmuskard.whatwatch.ui.WhileUiSubscribed
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

sealed interface DetailsUiState {
  data object Loading : DetailsUiState

  data object NotFound : DetailsUiState

  data class Success(val item: CatalogItem) : DetailsUiState
}

@HiltViewModel(assistedFactory = DetailsViewModel.Factory::class)
class DetailsViewModel
@AssistedInject
constructor(@Assisted route: Route.Details, repository: CatalogRepository) : ViewModel() {
  val uiState: StateFlow<DetailsUiState> = flow {
    val item = repository.item(route.id)
    emit(if (item == null) DetailsUiState.NotFound else DetailsUiState.Success(item))
  }
      .stateIn(viewModelScope, WhileUiSubscribed, DetailsUiState.Loading)

  @AssistedFactory
  interface Factory {
    fun create(route: Route.Details): DetailsViewModel
  }
}
