package com.rasmuskard.whatwatch.ui.result

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rasmuskard.whatwatch.data.ApiError
import com.rasmuskard.whatwatch.data.ApiResult
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.Title
import com.rasmuskard.whatwatch.data.TitleRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface PlexLink {
  data object LookingUp : PlexLink

  data object None : PlexLink

  data class Url(val url: String) : PlexLink
}

sealed interface ResultUiState {
  data object Loading : ResultUiState

  data class Showing(val title: Title, val plex: PlexLink) : ResultUiState

  data object NoMatch : ResultUiState

  data class Failed(val error: ApiError) : ResultUiState
}

@HiltViewModel(assistedFactory = ResultViewModel.Factory::class)
class ResultViewModel
@AssistedInject
constructor(
    @Assisted private val filters: Filters,
    private val repository: TitleRepository,
) : ViewModel() {
  private val state = MutableStateFlow<ResultUiState>(ResultUiState.Loading)
  val uiState: StateFlow<ResultUiState> = state.asStateFlow()

  private var unshown = emptyList<Title>()
  private var roll: Job? = null

  init {
    rollAgain()
  }

  fun rollAgain() {
    roll?.cancel()
    roll = viewModelScope.launch {
      if (unshown.isEmpty()) {
        state.value = ResultUiState.Loading
        when (val result = repository.randomTitles(filters)) {
          is ApiResult.Failure -> {
            state.value = ResultUiState.Failed(result.error)
            return@launch
          }
          is ApiResult.Success -> unshown = result.value
        }
      }
      val title = unshown.firstOrNull()
      if (title == null) {
        state.value = ResultUiState.NoMatch
        return@launch
      }
      unshown = unshown.drop(1)
      show(title)
    }
  }

  private suspend fun show(title: Title) {
    val stored = title.plexUrl
    if (stored != null) {
      state.value = ResultUiState.Showing(title, PlexLink.Url(stored))
      return
    }
    state.value = ResultUiState.Showing(title, PlexLink.LookingUp)
    val found = (repository.plexUrl(title.id) as? ApiResult.Success)?.value
    state.value = ResultUiState.Showing(title, found?.let(PlexLink::Url) ?: PlexLink.None)
  }

  @AssistedFactory
  interface Factory {
    fun create(filters: Filters): ResultViewModel
  }
}
