package com.rasmuskard.whatwatch.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rasmuskard.whatwatch.data.ApiError
import com.rasmuskard.whatwatch.data.ApiResult
import com.rasmuskard.whatwatch.data.Title
import com.rasmuskard.whatwatch.data.TitleRepository
import com.rasmuskard.whatwatch.ui.WhileUiSubscribed
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

sealed interface HomeUiState {
  data object Loading : HomeUiState

  data class Titles(val titles: List<Title>) : HomeUiState

  data class Error(val error: ApiError) : HomeUiState
}

@HiltViewModel
class HomeViewModel @Inject constructor(repository: TitleRepository) : ViewModel() {
  val uiState: StateFlow<HomeUiState> = flow {
    emit(
        when (val result = repository.randomTitles()) {
          is ApiResult.Success -> HomeUiState.Titles(result.value)
          is ApiResult.Failure -> HomeUiState.Error(result.error)
        },
    )
  }
      .stateIn(viewModelScope, WhileUiSubscribed, HomeUiState.Loading)
}
